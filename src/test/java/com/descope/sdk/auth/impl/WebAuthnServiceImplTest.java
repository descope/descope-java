package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_JWT_RESPONSE;
import static com.descope.sdk.TestUtils.MOCK_NAME;
import static com.descope.sdk.TestUtils.MOCK_PHONE;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.PROJECT_ID;
import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.enums.PasskeyAttestation;
import com.descope.enums.PasskeyAuthenticatorAttachment;
import com.descope.enums.PasskeyRequireResidentKey;
import com.descope.enums.PasskeyResidentKey;
import com.descope.enums.PasskeyUserVerification;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.IDPResponse;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.user.User;
import com.descope.model.user.response.UserFamily;
import com.descope.model.user.response.UserResponse;
import com.descope.model.webauthn.PasskeyAuthenticatorSelection;
import com.descope.model.webauthn.PasskeyOptions;
import com.descope.model.webauthn.WebAuthnFinishRequest;
import com.descope.model.webauthn.WebAuthnTransactionResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.WebAuthnService;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

  private static final String START_RESPONSE = "{\"transactionId\":\"t1\",\"options\":\"o\",\"create\":true}";

  private static WebAuthnService httpWebAuthnService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return AuthenticationServiceBuilder.buildServices(client).getWebAuthnService();
  }

  // Runs the call against a mocked HTTP client and returns the request it sent.
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ClassicHttpRequest captureRequest(String responseBody, Runnable call) throws IOException {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> {
      ClassicHttpResponse response = mock(ClassicHttpResponse.class);
      when(response.getCode()).thenReturn(200);
      HttpEntity entity = mock(HttpEntity.class);
      when(entity.getContent())
          .thenReturn(new ByteArrayInputStream(responseBody.getBytes(StandardCharsets.UTF_8)));
      when(response.getEntity()).thenReturn(entity);
      return ((HttpClientResponseHandler) inv.getArgument(1)).handleResponse(response);
    }).when(httpClient).execute(captor.capture(), any(HttpClientResponseHandler.class));
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      call.run();
    }
    return captor.getValue();
  }

  private static Map<?, ?> requestBody(ClassicHttpRequest request) throws IOException {
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new ObjectMapper().readValue(bs.toByteArray(), Map.class);
  }

  private static void assertRequest(ClassicHttpRequest request, String path, String bearer) throws Exception {
    assertEquals("POST", request.getMethod());
    assertEquals(path, request.getUri().getPath());
    assertEquals("Bearer " + bearer, request.getFirstHeader("Authorization").getValue());
  }

  private static PasskeyOptions fullPasskeyOptions() {
    return PasskeyOptions.builder()
        .authenticatorSelection(PasskeyAuthenticatorSelection.builder()
            .authenticatorAttachment(PasskeyAuthenticatorAttachment.CROSS_PLATFORM)
            .requireResidentKey(PasskeyRequireResidentKey.TRUE)
            .residentKey(PasskeyResidentKey.REQUIRED)
            .userVerification(PasskeyUserVerification.PREFERRED)
            .extensionsJson("{\"a\":1}")
            .build())
        .attestation(PasskeyAttestation.DIRECT)
        .userVerification(PasskeyUserVerification.REQUIRED)
        .extensionsJson("{\"b\":2}")
        .build();
  }

  private static void assertPasskeyOptions(Object passkeyOptions) {
    Map<?, ?> options = (Map<?, ?>) passkeyOptions;
    assertEquals("direct", options.get("attestation"));
    assertEquals("required", options.get("userVerification"));
    assertEquals("{\"b\":2}", options.get("extensionsJSON"));
    Map<?, ?> selection = (Map<?, ?>) options.get("authenticatorSelection");
    assertEquals("crossplatform", selection.get("authenticatorAttachment"));
    assertEquals("true", selection.get("requireResidentKey"));
    assertEquals("required", selection.get("residentKey"));
    assertEquals("preferred", selection.get("userVerification"));
    assertEquals("{\"a\":1}", selection.get("extensionsJSON"));
  }

  private static Map<String, Object> fullJwtBody() {
    Map<String, Object> user = new HashMap<>();
    user.put("userId", "u1");
    user.put("loginIds", Arrays.asList(MOCK_EMAIL));
    user.put("externalIds", Arrays.asList("e1"));
    user.put("webauthn", true);
    user.put("password", true);
    user.put("SCIM", true);
    user.put("push", true);
    user.put("permissions", Arrays.asList("p1"));
    user.put("OIDC", true);
    user.put("consentExpiration", 11);
    user.put("recoveryEmail", "r@example.com");
    user.put("verifiedRecoveryEmail", true);
    user.put("recoveryPhone", "+15555555555");
    user.put("verifiedRecoveryPhone", true);
    user.put("modifiedTime", 12);
    user.put("roleIds", Arrays.asList("ri1"));
    user.put("recoveryCodes", true);
    user.put("dependent", true);
    user.put("userFamilies", Arrays.asList(mapOf("familyId", "f1", "roleNames", Arrays.asList("fr1"),
        "permissions", Arrays.asList("fp1"), "familyScopedAttributes", mapOf("k", "v"))));
    user.put("scimTenantId", "st1");
    user.put("samlTenantId", "sa1");
    user.put("oidcTenantId", "ot1");
    user.put("consentTenantId", "ct1");
    user.put("lastLoginTime", 13);
    Map<String, Object> idp = new HashMap<>();
    idp.put("samlResponse", "sr");
    idp.put("samlGeneratedUser", "sgu");
    idp.put("samlGeneratedRoles", "sgr");
    idp.put("oidcResponse", "or");
    idp.put("oidcGeneratedUser", "ogu");
    idp.put("oidcGeneratedRoles", "ogr");
    Map<String, Object> body = new HashMap<>();
    body.put("sessionJwt", "someSessionJwt");
    body.put("refreshJwt", "someRefreshJwt");
    body.put("user", user);
    body.put("idpResponse", idp);
    body.put("sessionExpiration", 21);
    body.put("externalToken", "ext");
    body.put("claims", mapOf("c", "v"));
    body.put("tenantSSOID", "tsso");
    body.put("trustedDeviceJwt", "tdj");
    body.put("nextRefreshSeconds", 22);
    body.put("cookieName", "cn");
    body.put("sessionCookieName", "scn");
    body.put("sessionCookieDomain", "scd");
    body.put("knownDeviceJwt", "kdj");
    body.put("externalPasskey", true);
    return body;
  }

  private static void assertFullAuthenticationInfo(AuthenticationInfo info) {
    assertNotNull(info);
    assertEquals(MOCK_TOKEN, info.getToken());
    assertEquals(Integer.valueOf(21), info.getSessionExpiration());
    assertEquals("ext", info.getExternalToken());
    assertEquals("v", info.getClaims().get("c"));
    assertEquals("tsso", info.getTenantSSOID());
    assertEquals("tdj", info.getTrustedDeviceJwt());
    assertEquals(Integer.valueOf(22), info.getNextRefreshSeconds());
    assertEquals("cn", info.getCookieName());
    assertEquals("scn", info.getSessionCookieName());
    assertEquals("scd", info.getSessionCookieDomain());
    assertEquals("kdj", info.getKnownDeviceJwt());
    assertTrue(info.getExternalPasskey());
    UserResponse user = info.getUser();
    assertEquals(Arrays.asList("e1"), user.getExternalIds());
    assertTrue(user.getWebauthn());
    assertTrue(user.getPassword());
    assertTrue(user.getSCIM());
    assertTrue(user.getPush());
    assertEquals(Arrays.asList("p1"), user.getPermissions());
    assertTrue(user.getOIDC());
    assertEquals(Long.valueOf(11), user.getConsentExpiration());
    assertEquals("r@example.com", user.getRecoveryEmail());
    assertTrue(user.getVerifiedRecoveryEmail());
    assertEquals("+15555555555", user.getRecoveryPhone());
    assertTrue(user.getVerifiedRecoveryPhone());
    assertEquals(Long.valueOf(12), user.getModifiedTime());
    assertEquals(Arrays.asList("ri1"), user.getRoleIds());
    assertTrue(user.getRecoveryCodes());
    assertTrue(user.getDependent());
    UserFamily family = user.getUserFamilies().get(0);
    assertEquals("f1", family.getFamilyId());
    assertEquals(Arrays.asList("fr1"), family.getRoleNames());
    assertEquals(Arrays.asList("fp1"), family.getPermissions());
    assertEquals("v", family.getFamilyScopedAttributes().get("k"));
    assertEquals("st1", user.getScimTenantId());
    assertEquals("sa1", user.getSamlTenantId());
    assertEquals("ot1", user.getOidcTenantId());
    assertEquals("ct1", user.getConsentTenantId());
    assertEquals(Long.valueOf(13), user.getLastLoginTime());
    IDPResponse idp = info.getIdpResponse();
    assertEquals("sr", idp.getSamlResponse());
    assertEquals("sgu", idp.getSamlGeneratedUser());
    assertEquals("sgr", idp.getSamlGeneratedRoles());
    assertEquals("or", idp.getOidcResponse());
    assertEquals("ogu", idp.getOidcGeneratedUser());
    assertEquals("ogr", idp.getOidcGeneratedRoles());
  }

  private static AuthenticationInfo callWithMockedTokens(Supplier<AuthenticationInfo> call) {
    try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      return call.get();
    }
  }

  @Test
  void testSignUpStartWithOptions() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    User user = User.builder().name(MOCK_NAME).email(MOCK_EMAIL).phone(MOCK_PHONE)
        .recoveryEmail("r@example.com").recoveryPhone("+15555555555").build();
    SignUpOptions signUpOptions = SignUpOptions.builder()
        .customClaims(mapOf("c", "v"))
        .templateOptions(mapOf("t", "o"))
        .locale("en")
        .pkceChallenge("chal".getBytes(StandardCharsets.UTF_8))
        .templateId("tid")
        .tenantId("tenant1")
        .build();
    AtomicReference<WebAuthnTransactionResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(START_RESPONSE, () -> res.set(
        service.signUpStart(MOCK_EMAIL, user, "https://example.com", signUpOptions, fullPasskeyOptions(), "My key")));
    assertRequest(request, "/v1/auth/webauthn/signup/start", PROJECT_ID);
    Map<?, ?> body = requestBody(request);
    assertEquals(MOCK_EMAIL, body.get("loginId"));
    assertEquals("https://example.com", body.get("origin"));
    assertEquals("My key", body.get("displayName"));
    Map<?, ?> sentUser = (Map<?, ?>) body.get("user");
    assertEquals(MOCK_NAME, sentUser.get("name"));
    assertEquals("r@example.com", sentUser.get("recoveryEmail"));
    assertEquals("+15555555555", sentUser.get("recoveryPhone"));
    Map<?, ?> loginOptions = (Map<?, ?>) body.get("loginOptions");
    assertEquals(mapOf("c", "v"), loginOptions.get("customClaims"));
    assertEquals(mapOf("t", "o"), loginOptions.get("templateOptions"));
    assertEquals("en", loginOptions.get("locale"));
    assertEquals("Y2hhbA==", loginOptions.get("pkceChallenge"));
    assertEquals("tid", loginOptions.get("templateId"));
    assertEquals("tenant1", loginOptions.get("tenantId"));
    assertPasskeyOptions(body.get("passkeyOptions"));
    assertEquals("t1", res.get().getTransactionId());
    assertEquals("o", res.get().getOptions());
    assertTrue(res.get().isCreate());
  }

  @Test
  void testSignUpStartWithoutOptionsKeepsBody() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    ClassicHttpRequest request = captureRequest(START_RESPONSE,
        () -> service.signUpStart(MOCK_EMAIL, null, "https://example.com"));
    Map<?, ?> body = requestBody(request);
    assertEquals(new HashSet<>(Arrays.asList("loginId", "user", "origin")), body.keySet());
  }

  @Test
  void testSignInStartWithOptions() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    LoginOptions loginOptions = LoginOptions.builder()
        .mfa(true)
        .ssoAppId("app1")
        .pkceChallenge("chal".getBytes(StandardCharsets.UTF_8))
        .tenantId("tenant1")
        .build();
    AtomicReference<WebAuthnTransactionResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(START_RESPONSE, () -> res.set(
        service.signInStart(MOCK_EMAIL, "https://example.com", "refresh", loginOptions, fullPasskeyOptions())));
    assertRequest(request, "/v1/auth/webauthn/signin/start", PROJECT_ID + ":refresh");
    Map<?, ?> body = requestBody(request);
    assertEquals(MOCK_EMAIL, body.get("loginId"));
    assertEquals("https://example.com", body.get("origin"));
    Map<?, ?> sentOptions = (Map<?, ?>) body.get("loginOptions");
    assertEquals(true, sentOptions.get("mfa"));
    assertEquals("app1", sentOptions.get("ssoAppId"));
    assertEquals("Y2hhbA==", sentOptions.get("pkceChallenge"));
    assertEquals("tenant1", sentOptions.get("tenantId"));
    assertPasskeyOptions(body.get("passkeyOptions"));
    assertEquals("t1", res.get().getTransactionId());
  }

  @Test
  void testSignUpOrInStartWithOptions() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    LoginOptions loginOptions = LoginOptions.builder().tenantId("tenant1").templateId("tid").build();
    AtomicReference<WebAuthnTransactionResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(START_RESPONSE, () -> res.set(service.signUpOrInStart(
        MOCK_EMAIL, "https://example.com", null, loginOptions, "app1", fullPasskeyOptions(), "My key")));
    assertRequest(request, "/v1/auth/webauthn/signup-in/start", PROJECT_ID);
    Map<?, ?> body = requestBody(request);
    assertEquals(MOCK_EMAIL, body.get("loginId"));
    assertEquals("https://example.com", body.get("origin"));
    assertEquals("app1", body.get("ssoAppId"));
    assertEquals("My key", body.get("displayName"));
    Map<?, ?> sentOptions = (Map<?, ?>) body.get("loginOptions");
    assertEquals("tenant1", sentOptions.get("tenantId"));
    assertEquals("tid", sentOptions.get("templateId"));
    assertPasskeyOptions(body.get("passkeyOptions"));
    assertTrue(res.get().isCreate());
  }

  @Test
  void testSignUpOrInStartStepupSendsToken() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    LoginOptions loginOptions = LoginOptions.builder().stepup(true).build();
    ClassicHttpRequest request = captureRequest(START_RESPONSE, () -> service.signUpOrInStart(
        MOCK_EMAIL, "https://example.com", "refresh", loginOptions, null, null, null));
    assertRequest(request, "/v1/auth/webauthn/signup-in/start", PROJECT_ID + ":refresh");
  }

  @Test
  void testSignUpOrInStartStepupEmptyToken() {
    LoginOptions loginOptions = LoginOptions.builder().stepup(true).build();
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> webAuthnService.signUpOrInStart("x", "x", null, loginOptions, null, null, null));
    assertEquals("The Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpOrInStartWithoutOptionsKeepsBody() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    ClassicHttpRequest request = captureRequest(START_RESPONSE,
        () -> service.signUpOrInStart(MOCK_EMAIL, "https://example.com"));
    assertRequest(request, "/v1/auth/webauthn/signup-in/start", PROJECT_ID);
    assertEquals(new HashSet<>(Arrays.asList("loginId", "origin")), requestBody(request).keySet());
  }

  @Test
  void testUpdateUserDeviceStartWithOptions() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    AtomicReference<WebAuthnTransactionResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(START_RESPONSE, () -> {
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        res.set(service.updateUserDeviceStart(MOCK_EMAIL, "https://example.com", "refresh", fullPasskeyOptions(),
            true, "My key"));
      }
    });
    assertRequest(request, "/v1/auth/webauthn/update/start", PROJECT_ID + ":refresh");
    Map<?, ?> body = requestBody(request);
    assertEquals(MOCK_EMAIL, body.get("loginId"));
    assertEquals("https://example.com", body.get("origin"));
    assertEquals(true, body.get("mfa"));
    assertEquals("My key", body.get("displayName"));
    assertPasskeyOptions(body.get("passkeyOptions"));
    assertEquals("t1", res.get().getTransactionId());
  }

  @Test
  void testUpdateUserDeviceStartWithoutOptionsKeepsBody() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    ClassicHttpRequest request = captureRequest(START_RESPONSE, () -> {
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        service.updateUserDeviceStart(MOCK_EMAIL, "https://example.com", "refresh", null, false, null);
      }
    });
    assertEquals(new HashSet<>(Arrays.asList("loginId", "origin")), requestBody(request).keySet());
  }

  @Test
  void testSignInFinishFullResponse() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    String response = new ObjectMapper().writeValueAsString(fullJwtBody());
    AtomicReference<AuthenticationInfo> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(response, () -> res.set(
        callWithMockedTokens(() -> service.signInFinish(new WebAuthnFinishRequest("t1", "r")))));
    assertRequest(request, "/v1/auth/webauthn/signin/finish", PROJECT_ID);
    assertEquals(mapOf("transactionId", "t1", "response", "r"), requestBody(request));
    assertFullAuthenticationInfo(res.get());
  }

  @Test
  void testSignUpFinishFullResponse() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    String response = new ObjectMapper().writeValueAsString(fullJwtBody());
    AtomicReference<AuthenticationInfo> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(response, () -> res.set(
        callWithMockedTokens(() -> service.signUpFinish(new WebAuthnFinishRequest("t1", "r")))));
    assertRequest(request, "/v1/auth/webauthn/signup/finish", PROJECT_ID);
    assertEquals(mapOf("transactionId", "t1", "response", "r"), requestBody(request));
    assertFullAuthenticationInfo(res.get());
  }

  @Test
  void testUpdateUserDeviceFinishWithSession() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    String response = new ObjectMapper().writeValueAsString(mapOf("jwt", fullJwtBody()));
    AtomicReference<AuthenticationInfo> res = new AtomicReference<>();
    WebAuthnFinishRequest finishRequest = new WebAuthnFinishRequest("t1", "r");
    ClassicHttpRequest request = captureRequest(response, () -> res.set(
        callWithMockedTokens(() -> service.updateUserDeviceFinishWithSession(finishRequest))));
    assertRequest(request, "/v1/auth/webauthn/update/finish", PROJECT_ID);
    assertEquals(mapOf("transactionId", "t1", "response", "r"), requestBody(request));
    assertFullAuthenticationInfo(res.get());
  }

  @Test
  void testUpdateUserDeviceFinishWithSessionNoJwt() throws Exception {
    WebAuthnService service = httpWebAuthnService();
    AtomicReference<AuthenticationInfo> res =
        new AtomicReference<>(new AuthenticationInfo(MOCK_TOKEN, null, null, null));
    WebAuthnFinishRequest finishRequest = new WebAuthnFinishRequest("t1", "r");
    captureRequest("{}", () -> res.set(service.updateUserDeviceFinishWithSession(finishRequest)));
    assertNull(res.get());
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
}
