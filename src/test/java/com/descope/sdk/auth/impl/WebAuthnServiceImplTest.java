package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_JWT_RESPONSE;
import static com.descope.sdk.TestUtils.MOCK_NAME;
import static com.descope.sdk.TestUtils.MOCK_PHONE;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_USER_RESPONSE;
import static com.descope.sdk.TestUtils.PROJECT_ID;
import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import com.descope.enums.PasskeyAttestation;
import com.descope.enums.PasskeyAuthenticatorAttachment;
import com.descope.enums.PasskeyRequireResidentKey;
import com.descope.enums.PasskeyResidentKey;
import com.descope.enums.PasskeyUserVerification;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.user.User;
import com.descope.model.user.response.UserResponse;
import com.descope.model.webauthn.PasskeyAuthenticatorSelection;
import com.descope.model.webauthn.PasskeyOptions;
import com.descope.model.webauthn.WebAuthnFinishRequest;
import com.descope.model.webauthn.WebAuthnTransactionResponse;
import com.descope.model.webauthn.WebAuthnUpdateFinishResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.WebAuthnService;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

public class WebAuthnServiceImplTest {

  private WebAuthnService webAuthnService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.webAuthnService =
        AuthenticationServiceBuilder.buildServices(client).getWebAuthnService();
  }

  @Test
  void testSignUpStartForSuccess() {
    User user = new User(MOCK_NAME, MOCK_EMAIL, MOCK_PHONE);
    ApiProxy apiProxy = mock(ApiProxy.class);
    WebAuthnTransactionResponse response = new WebAuthnTransactionResponse("t1", "o", false);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      WebAuthnTransactionResponse signUp = webAuthnService.signUpStart(MOCK_EMAIL, user, "kuku");
      assertThat(signUp).isNotNull();
      assertEquals("t1", signUp.getTransactionId());
    }
  }

  @Test
  void testSignUpStartEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signUpStart(null, null, null));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpStartEmptyOrigin() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signUpStart("x", null, null));
    assertNotNull(thrown);
    assertEquals("The Origin argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpFinishForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(MOCK_JWT_RESPONSE).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
      .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        AuthenticationInfo authenticationInfo = webAuthnService.signUpFinish(new WebAuthnFinishRequest("t1", "r"));
        assertThat(authenticationInfo).isNotNull();
        Token sessionToken = authenticationInfo.getToken();
        assertThat(sessionToken).isNotNull();
        assertThat(sessionToken.getJwt()).isNotBlank();
        assertThat(sessionToken.getClaims()).isNotEmpty();
        assertThat(sessionToken.getProjectId()).isEqualTo(PROJECT_ID);
        Token refreshToken = authenticationInfo.getRefreshToken();
        assertThat(refreshToken).isNotNull();
        assertThat(refreshToken.getJwt()).isNotBlank();
        assertThat(refreshToken.getClaims()).isNotEmpty();
        assertThat(refreshToken.getProjectId()).isEqualTo(PROJECT_ID);
        UserResponse user = authenticationInfo.getUser();
        assertThat(user).isNotNull();
        assertThat(user.getUserId()).isNotBlank();
        assertThat(user.getLoginIds()).isNotEmpty();
      }
    }
  }

  @Test
  void testSignUpFinishEmptyRequest() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signUpFinish(null));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signUpFinish(new WebAuthnFinishRequest(null, null)));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signUpFinish(new WebAuthnFinishRequest("kuku", null)));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInStartForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    WebAuthnTransactionResponse response = new WebAuthnTransactionResponse("t1", "o", false);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      WebAuthnTransactionResponse signUp = webAuthnService.signInStart(MOCK_EMAIL, "kuku", null, null);
      assertThat(signUp).isNotNull();
      assertEquals("t1", signUp.getTransactionId());
    }
  }

  @Test
  void testSignInStartEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signInStart(null, null, null, null));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInStartEmptyOrigin() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signInStart("x", null, null, null));
    assertNotNull(thrown);
    assertEquals("The Origin argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInStartEmptyToken() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
            () -> webAuthnService.signInStart("x", "x", null, new LoginOptions(true, false, null, null)));
    assertNotNull(thrown);
    assertEquals("The Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInFinishForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(MOCK_JWT_RESPONSE).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
      .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        AuthenticationInfo authenticationInfo = webAuthnService.signInFinish(new WebAuthnFinishRequest("t1", "r"));
        assertThat(authenticationInfo).isNotNull();
        Token sessionToken = authenticationInfo.getToken();
        assertThat(sessionToken).isNotNull();
        assertThat(sessionToken.getJwt()).isNotBlank();
        assertThat(sessionToken.getClaims()).isNotEmpty();
        assertThat(sessionToken.getProjectId()).isEqualTo(PROJECT_ID);
        Token refreshToken = authenticationInfo.getRefreshToken();
        assertThat(refreshToken).isNotNull();
        assertThat(refreshToken.getJwt()).isNotBlank();
        assertThat(refreshToken.getClaims()).isNotEmpty();
        assertThat(refreshToken.getProjectId()).isEqualTo(PROJECT_ID);
        UserResponse user = authenticationInfo.getUser();
        assertThat(user).isNotNull();
        assertThat(user.getUserId()).isNotBlank();
        assertThat(user.getLoginIds()).isNotEmpty();
      }
    }
  }

  @Test
  void testSignInFinishEmptyRequest() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signInFinish(null));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signInFinish(new WebAuthnFinishRequest(null, null)));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signInFinish(new WebAuthnFinishRequest("kuku", null)));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpOrInStartForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    WebAuthnTransactionResponse response = new WebAuthnTransactionResponse("t1", "o", false);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      WebAuthnTransactionResponse signUp = webAuthnService.signUpOrInStart(MOCK_EMAIL, "kuku");
      assertThat(signUp).isNotNull();
      assertEquals("t1", signUp.getTransactionId());
    }
  }

  @Test
  void testSignUpOrInStartEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signUpOrInStart(null, null));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpOrInStartEmptyOrigin() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.signUpOrInStart("x", null));
    assertNotNull(thrown);
    assertEquals("The Origin argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserDeviceStartForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    WebAuthnTransactionResponse response = new WebAuthnTransactionResponse("t1", "o", false);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
      .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        WebAuthnTransactionResponse signUp = webAuthnService.updateUserDeviceStart(MOCK_EMAIL, "kuku", "kiki");
        assertThat(signUp).isNotNull();
        assertEquals("t1", signUp.getTransactionId());
      }
    }
  }

  @Test
  void testUpdateUserDeviceStartEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.updateUserDeviceStart(null, null, null));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserDeviceStartEmptyOrigin() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.updateUserDeviceStart("x", null, null));
    assertNotNull(thrown);
    assertEquals("The Origin argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserDeviceStartEmptyToken() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.updateUserDeviceStart("x", "x", null));
    assertNotNull(thrown);
    assertEquals("The Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserDeviceFinishForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(MOCK_JWT_RESPONSE).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
      .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      webAuthnService.updateUserDeviceFinish(new WebAuthnFinishRequest("t1", "r"));
    }
  }

  @Test
  void testUpdateUserDeviceFinishEmptyRequest() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.updateUserDeviceFinish(null));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.updateUserDeviceFinish(new WebAuthnFinishRequest(null, null)));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(ServerCommonException.class,
          () -> webAuthnService.updateUserDeviceFinish(new WebAuthnFinishRequest("kuku", null)));
    assertNotNull(thrown);
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpStartWithOptions() {
    WebAuthnService service = serviceWithAuthManagementKey();
    Captured captured = new Captured();
    WebAuthnTransactionResponse res = runCaptured(new WebAuthnTransactionResponse("t1", "o", true), captured,
        () -> service.signUpStart("u1", new User(MOCK_NAME, MOCK_EMAIL, MOCK_PHONE), "https://example.com",
            SignUpOptions.builder().customClaims(mapOf("k", "v")).templateOptions(mapOf("a", "b")).build(),
            passkeyOptions(), "My key"));
    assertEquals("t1", res.getTransactionId());
    assertEquals("o", res.getOptions());
    assertEquals(true, res.isCreate());
    assertEquals("/v1/auth/webauthn/signup/start", captured.uri.getPath());
    assertEquals("Bearer " + AUTH_PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY, captured.header);
    assertEquals("u1", captured.body.get("loginId"));
    assertEquals("https://example.com", captured.body.get("origin"));
    assertEquals(MOCK_EMAIL, ((Map<?, ?>) captured.body.get("user")).get("email"));
    assertEquals(mapOf("k", "v"), ((Map<?, ?>) captured.body.get("loginOptions")).get("customClaims"));
    assertEquals(mapOf("a", "b"), ((Map<?, ?>) captured.body.get("loginOptions")).get("templateOptions"));
    assertEquals("My key", captured.body.get("displayName"));
    assertPasskeyOptions(captured.body.get("passkeyOptions"));
  }

  @Test
  void testSignUpStartWithoutOptionsOmitsThem() {
    Captured captured = new Captured();
    runCaptured(new WebAuthnTransactionResponse("t1", "o", true), captured,
        () -> webAuthnService.signUpStart("u1", null, "https://example.com"));
    assertThat(captured.body).containsOnlyKeys("loginId", "user", "origin");
  }

  @Test
  void testSignUpStartWithOptionsEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.signUpStart("", null, "o", null, passkeyOptions(), "n"));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.signUpStart("u1", null, "", null, passkeyOptions(), "n"));
    assertEquals("The Origin argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInStartWithPasskeyOptions() {
    WebAuthnService service = serviceWithAuthManagementKey();
    Captured captured = new Captured();
    WebAuthnTransactionResponse res = runCaptured(new WebAuthnTransactionResponse("t1", "o", false), captured,
        () -> service.signInStart("u1", "https://example.com", "refresh", LoginOptions.builder().mfa(true).build(),
            passkeyOptions()));
    assertEquals("t1", res.getTransactionId());
    assertEquals("/v1/auth/webauthn/signin/start", captured.uri.getPath());
    assertEquals("Bearer " + AUTH_PROJECT_ID + ":refresh:" + AUTH_MANAGEMENT_KEY, captured.header);
    assertEquals("u1", captured.body.get("loginId"));
    assertEquals(true, ((Map<?, ?>) captured.body.get("loginOptions")).get("mfa"));
    assertPasskeyOptions(captured.body.get("passkeyOptions"));
  }

  @Test
  void testSignInStartWithPasskeyOptionsEmptyToken() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.signInStart("u1", "o", null, LoginOptions.builder().stepup(true).build(),
            passkeyOptions()));
    assertEquals("The Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpOrInStartWithOptions() {
    WebAuthnService service = serviceWithAuthManagementKey();
    Captured captured = new Captured();
    WebAuthnTransactionResponse res = runCaptured(new WebAuthnTransactionResponse("t1", "o", true), captured,
        () -> service.signUpOrInStart("u1", "https://example.com", null,
            LoginOptions.builder().templateId("tid").build(), "app1", passkeyOptions(), "My key"));
    assertEquals("t1", res.getTransactionId());
    assertEquals(true, res.isCreate());
    assertEquals("/v1/auth/webauthn/signup-in/start", captured.uri.getPath());
    assertEquals("Bearer " + AUTH_PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY, captured.header);
    assertEquals("u1", captured.body.get("loginId"));
    assertEquals("https://example.com", captured.body.get("origin"));
    assertEquals("tid", ((Map<?, ?>) captured.body.get("loginOptions")).get("templateId"));
    assertEquals("app1", captured.body.get("ssoAppId"));
    assertEquals("My key", captured.body.get("displayName"));
    assertPasskeyOptions(captured.body.get("passkeyOptions"));
  }

  @Test
  void testSignUpOrInStartWithStepupSendsToken() {
    WebAuthnService service = serviceWithAuthManagementKey();
    Captured captured = new Captured();
    runCaptured(new WebAuthnTransactionResponse("t1", "o", false), captured,
        () -> service.signUpOrInStart("u1", "https://example.com", "refresh",
            LoginOptions.builder().stepup(true).build(), null, null, null));
    assertEquals("Bearer " + AUTH_PROJECT_ID + ":refresh:" + AUTH_MANAGEMENT_KEY, captured.header);
    assertThat(captured.body).containsOnlyKeys("loginId", "origin", "loginOptions");
  }

  @Test
  void testSignUpOrInStartWithOptionsInvalidArguments() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.signUpOrInStart("", "o", null, null, null, null, null));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.signUpOrInStart("u1", "", null, null, null, null, null));
    assertEquals("The Origin argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.signUpOrInStart("u1", "o", null, LoginOptions.builder().mfa(true).build(), null,
            null, null));
    assertEquals("The Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserDeviceStartWithOptions() {
    WebAuthnService service = serviceWithAuthManagementKey();
    Captured captured = new Captured();
    WebAuthnTransactionResponse res = runCaptured(new WebAuthnTransactionResponse("t1", "o", true), captured,
        () -> service.updateUserDeviceStart("u1", "https://example.com", "refresh", passkeyOptions(), true,
            "My key"));
    assertEquals("t1", res.getTransactionId());
    assertEquals("/v1/auth/webauthn/update/start", captured.uri.getPath());
    assertEquals("Bearer " + AUTH_PROJECT_ID + ":refresh:" + AUTH_MANAGEMENT_KEY, captured.header);
    assertEquals("u1", captured.body.get("loginId"));
    assertEquals(true, captured.body.get("mfa"));
    assertEquals("My key", captured.body.get("displayName"));
    assertPasskeyOptions(captured.body.get("passkeyOptions"));
  }

  @Test
  void testUpdateUserDeviceStartWithoutMfaOmitsIt() {
    Captured captured = new Captured();
    runCaptured(new WebAuthnTransactionResponse("t1", "o", true), captured,
        () -> webAuthnService.updateUserDeviceStart("u1", "https://example.com", "refresh"));
    assertThat(captured.body).containsOnlyKeys("loginId", "origin");
  }

  @Test
  void testUpdateUserDeviceStartWithOptionsInvalidArguments() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.updateUserDeviceStart("", "o", "t", null, true, null));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.updateUserDeviceStart("u1", "", "t", null, true, null));
    assertEquals("The Origin argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.updateUserDeviceStart("u1", "o", "", null, true, null));
    assertEquals("The Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInFinishReturnsAllResponseFields() {
    WebAuthnService service = serviceWithAuthManagementKey();
    Captured captured = new Captured();
    final AuthenticationInfo info = runCaptured(fullJwtResponse(), captured,
        () -> service.signInFinish(new WebAuthnFinishRequest("t1", "r")));
    assertEquals("/v1/auth/webauthn/signin/finish", captured.uri.getPath());
    assertEquals("Bearer " + AUTH_PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY, captured.header);
    assertEquals("t1", captured.body.get("transactionId"));
    assertEquals("r", captured.body.get("response"));
    assertFullAuthenticationInfo(info);
  }

  @Test
  void testSignUpFinishReturnsAllResponseFields() {
    Captured captured = new Captured();
    AuthenticationInfo info = runCaptured(fullJwtResponse(), captured,
        () -> webAuthnService.signUpFinish(new WebAuthnFinishRequest("t1", "r")));
    assertEquals("/v1/auth/webauthn/signup/finish", captured.uri.getPath());
    assertFullAuthenticationInfo(info);
  }

  @Test
  void testUpdateUserDeviceFinishWithSession() {
    WebAuthnService service = serviceWithAuthManagementKey();
    Captured captured = new Captured();
    final AuthenticationInfo info = runCaptured(new WebAuthnUpdateFinishResponse(fullJwtResponse()), captured,
        () -> service.updateUserDeviceFinishWithSession(new WebAuthnFinishRequest("t1", "r")));
    assertEquals("/v1/auth/webauthn/update/finish", captured.uri.getPath());
    assertEquals("Bearer " + AUTH_PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY, captured.header);
    assertEquals("t1", captured.body.get("transactionId"));
    assertEquals("r", captured.body.get("response"));
    assertFullAuthenticationInfo(info);
  }

  @Test
  void testUpdateUserDeviceFinishWithSessionNoSession() {
    assertThat(runCaptured(new WebAuthnUpdateFinishResponse(), new Captured(),
        () -> webAuthnService.updateUserDeviceFinishWithSession(new WebAuthnFinishRequest("t1", "r")))).isNull();
    assertThat(runCaptured(null, new Captured(),
        () -> webAuthnService.updateUserDeviceFinishWithSession(new WebAuthnFinishRequest("t1", "r")))).isNull();
    assertThat(runCaptured(new WebAuthnUpdateFinishResponse(new JWTResponse()), new Captured(),
        () -> webAuthnService.updateUserDeviceFinishWithSession(new WebAuthnFinishRequest("t1", "r")))).isNull();
  }

  @Test
  void testUpdateUserDeviceFinishWithSessionEmptyRequest() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.updateUserDeviceFinishWithSession(null));
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.updateUserDeviceFinishWithSession(new WebAuthnFinishRequest("t1", null)));
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.updateUserDeviceFinishWithSession(new WebAuthnFinishRequest(null, "r")));
    assertEquals("The Finish Request argument is invalid", thrown.getMessage());
  }

  private static final String AUTH_PROJECT_ID = "P123456789012345678901234567";
  private static final String AUTH_MANAGEMENT_KEY = "some-auth-management-key";

  private static WebAuthnService serviceWithAuthManagementKey() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(AUTH_PROJECT_ID)
        .authManagementKey(AUTH_MANAGEMENT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return AuthenticationServiceBuilder.buildServices(client).getWebAuthnService();
  }

  private static PasskeyOptions passkeyOptions() {
    return PasskeyOptions.builder()
        .authenticatorSelection(PasskeyAuthenticatorSelection.builder()
            .authenticatorAttachment(PasskeyAuthenticatorAttachment.CROSS_PLATFORM)
            .requireResidentKey(PasskeyRequireResidentKey.TRUE)
            .residentKey(PasskeyResidentKey.REQUIRED)
            .userVerification(PasskeyUserVerification.DISCOURAGED)
            .extensionsJSON("{\"a\":1}")
            .build())
        .attestation(PasskeyAttestation.DIRECT)
        .userVerification(PasskeyUserVerification.REQUIRED)
        .extensionsJSON("{\"b\":2}")
        .build();
  }

  private static void assertPasskeyOptions(Object value) {
    Map<?, ?> options = (Map<?, ?>) value;
    assertEquals("direct", options.get("attestation"));
    assertEquals("required", options.get("userVerification"));
    assertEquals("{\"b\":2}", options.get("extensionsJSON"));
    Map<?, ?> selection = (Map<?, ?>) options.get("authenticatorSelection");
    assertEquals("crossplatform", selection.get("authenticatorAttachment"));
    assertEquals("true", selection.get("requireResidentKey"));
    assertEquals("required", selection.get("residentKey"));
    assertEquals("discouraged", selection.get("userVerification"));
    assertEquals("{\"a\":1}", selection.get("extensionsJSON"));
  }

  private static JWTResponse fullJwtResponse() {
    JWTResponse res = new JWTResponse("someSessionJwt", "someRefreshJwt", "example.com", "/", 60, 1700000000,
        MOCK_USER_RESPONSE, true);
    res.setExternalToken("ext");
    res.setTenantSSOID("sso1");
    res.setTrustedDeviceJwt("tdj");
    res.setNextRefreshSeconds(30);
    res.setCookieName("DSR");
    res.setSessionCookieName("DS");
    res.setSessionCookieDomain("s.example.com");
    res.setUnsavedSSO(true);
    res.setKnownDeviceJwt("kdj");
    res.setUserCreationDeferred(true);
    res.setExternalPasskey(true);
    return res;
  }

  private static void assertFullAuthenticationInfo(AuthenticationInfo info) {
    assertNotNull(info);
    assertNotNull(info.getToken());
    assertNotNull(info.getRefreshToken());
    assertEquals(MOCK_USER_RESPONSE, info.getUser());
    assertEquals(true, info.getFirstSeen());
    assertEquals("example.com", info.getCookieDomain());
    assertEquals("/", info.getCookiePath());
    assertEquals(60, info.getCookieMaxAge());
    assertEquals(1700000000, info.getCookieExpiration());
    assertEquals("ext", info.getExternalToken());
    assertEquals("sso1", info.getTenantSSOID());
    assertEquals("tdj", info.getTrustedDeviceJwt());
    assertEquals(30, info.getNextRefreshSeconds());
    assertEquals("DSR", info.getCookieName());
    assertEquals("DS", info.getSessionCookieName());
    assertEquals("s.example.com", info.getSessionCookieDomain());
    assertEquals(true, info.getUnsavedSSO());
    assertEquals("kdj", info.getKnownDeviceJwt());
    assertEquals(true, info.getUserCreationDeferred());
    assertEquals(true, info.getExternalPasskey());
  }

  private static final class Captured {
    private String header;
    private URI uri;
    private Map<String, Object> body;
  }

  // Runs the call against a mocked proxy and records the POST it sent
  @SuppressWarnings("unchecked")
  private static <T> T runCaptured(Object response, Captured captured, Supplier<T> call) {
    ApiProxy apiProxy = mock(ApiProxy.class);
    AtomicReference<String> lastHeader = new AtomicReference<>();
    doAnswer(inv -> {
      captured.header = lastHeader.get();
      captured.uri = inv.getArgument(0);
      captured.body = new ObjectMapper().setSerializationInclusion(Include.NON_NULL)
          .convertValue(inv.getArgument(1), Map.class);
      return response;
    }).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
        .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class, CALLS_REAL_METHODS)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        lastHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      return call.get();
    }
  }
}
