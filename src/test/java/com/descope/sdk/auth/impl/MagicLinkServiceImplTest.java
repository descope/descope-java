package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_DOMAIN;
import static com.descope.sdk.TestUtils.MOCK_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_JWT_RESPONSE;
import static com.descope.sdk.TestUtils.MOCK_MASKED_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_MASKED_PHONE;
import static com.descope.sdk.TestUtils.MOCK_PHONE;
import static com.descope.sdk.TestUtils.MOCK_REFRESH_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_URL;
import static com.descope.sdk.TestUtils.PROJECT_ID;
import static com.descope.sdk.TestUtils.UPDATE_MOCK_EMAIL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AssociatedTenant;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.client.Client;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.magiclink.response.MaskedEmailRes;
import com.descope.model.magiclink.response.MaskedPhoneRes;
import com.descope.model.user.User;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.MagicLinkTestUserResponse;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.MagicLinkService;
import com.descope.sdk.mgmt.UserService;
import com.descope.sdk.mgmt.impl.ManagementServiceBuilder;
import com.descope.utils.JwtUtils;
import com.descope.utils.UriUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class MagicLinkServiceImplTest {

  private MagicLinkService magicLinkService;
  private UserService userService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.magicLinkService =
        AuthenticationServiceBuilder.buildServices(client).getMagicLinkService();
    this.userService = ManagementServiceBuilder.buildServices(client).getUserService();
  }

  @Test
  void signUp() {
    User user = new User("someUserName", MOCK_EMAIL, "+910000000000");

    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedEmailRes maskedEmailRes = new MaskedEmailRes(MOCK_MASKED_EMAIL);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String signUp = magicLinkService.signUp(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN, user);
      assertThat(signUp).isNotBlank().contains("*");
    }
  }

  @SneakyThrows
  @Test
  void testVerify() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(MOCK_JWT_RESPONSE).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
      .when(apiProxy).get(any(), eq(SigningKeysResponse.class));

    AuthenticationInfo authenticationInfo;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        authenticationInfo = magicLinkService.verify("SomeToken");
      }
    }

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

  @Test
  void signIn() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedEmailRes maskedEmailRes = new MaskedEmailRes(MOCK_MASKED_EMAIL);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String signIn =
          magicLinkService.signIn(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN, null, null);
      assertThat(signIn).isNotBlank().contains("*");
    }
  }

  @Test
  void testSignUpOrInForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedEmailRes maskedEmailRes = new MaskedEmailRes(MOCK_MASKED_EMAIL);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String signUpOrIn =
          magicLinkService.signUpOrIn(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN);
      assertThat(signUpOrIn).isNotBlank().contains("*");
    }
  }

  @Test
  void testSignUpOrInForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.signUpOrIn(DeliveryMethod.EMAIL, "", MOCK_DOMAIN));

    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyLoginId() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.updateUserEmail("", MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));

    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyEmail() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.updateUserEmail(MOCK_EMAIL, "", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));

    assertNotNull(thrown);
    assertEquals("The Email argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForInvalidEmail() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.updateUserEmail(MOCK_EMAIL, "abc", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));

    assertNotNull(thrown);
    assertEquals("The Email argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyRefreshToken() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.updateUserEmail(MOCK_EMAIL, MOCK_EMAIL, MOCK_DOMAIN, "", null));

    assertNotNull(thrown);
    assertEquals("The Refresh Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedEmailRes maskedEmailRes = new MaskedEmailRes(MOCK_MASKED_EMAIL);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String updateUserEmail =
          magicLinkService.updateUserEmail(MOCK_EMAIL, UPDATE_MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null);
      assertThat(updateUserEmail).isNotBlank().contains("*");
    }
  }

  @Test
  void testUpdateUserPhoneForLoginID() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                magicLinkService.updateUserPhone(
                    DeliveryMethod.SMS, "", MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPhoneForEmptyPhone() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                magicLinkService.updateUserPhone(
                    DeliveryMethod.SMS, MOCK_EMAIL, "", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertNotNull(thrown);
    assertEquals("The Phone argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPhoneForInvalidPhone() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                magicLinkService.updateUserPhone(
                    DeliveryMethod.SMS, MOCK_EMAIL, "1234E", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertNotNull(thrown);
    assertEquals("The Phone argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPhoneForInvalidMethod() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                magicLinkService.updateUserPhone(
                    DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertNotNull(thrown);
    assertEquals("The Method argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPhoneForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedPhoneRes maskedEmailRes = new MaskedPhoneRes(MOCK_MASKED_PHONE);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String updateUserPhone =
          magicLinkService.updateUserPhone(
            DeliveryMethod.SMS, MOCK_EMAIL, MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null);
      assertThat(updateUserPhone).isNotBlank().contains("X");
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() {
    String loginId = TestUtils.getRandomName("u-");
    userService.createTestUser(
        loginId, UserRequest.builder().email(loginId + "@descope.com").build());
    MagicLinkTestUserResponse response =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.EMAIL);
    assertThat(response.getLink()).isNotBlank();
    Map<String, List<String>> params = UriUtils.splitQuery("https://kuku.com" + response.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    AuthenticationInfo authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalUpdateEmail() {
    String loginId = TestUtils.getRandomName("u-");
    userService.createTestUser(
        loginId, UserRequest.builder().email(loginId + "@descope.com").build());
    MagicLinkTestUserResponse response =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.EMAIL);
    assertThat(response.getLink()).isNotBlank();
    Map<String, List<String>> params = UriUtils.splitQuery("https://kuku.com" + response.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    AuthenticationInfo authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    MagicLinkTestUserResponse response2 =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.EMAIL);
    assertThat(response2.getLink()).isNotBlank();
    magicLinkService.updateUserEmail(
        loginId, loginId + "1@descope.com", MOCK_URL, authInfo.getRefreshToken().getJwt(), null);
    params = UriUtils.splitQuery("https://kuku.com" + response2.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalUpdatePhone() {
    String loginId = TestUtils.getRandomName("u-");
    userService.createTestUser(
        loginId, UserRequest.builder().phone(MOCK_PHONE).verifiedPhone(true).build());
    MagicLinkTestUserResponse response =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.SMS);
    assertThat(response.getLink()).isNotBlank();
    Map<String, List<String>> params = UriUtils.splitQuery("https://kuku.com" + response.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    AuthenticationInfo authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    MagicLinkTestUserResponse response2 =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.SMS);
    assertThat(response2.getLink()).isNotBlank();
    magicLinkService.updateUserPhone(
        DeliveryMethod.SMS, loginId, "+1-555-555-5556", MOCK_URL, authInfo.getRefreshToken().getJwt(), null);
    params = UriUtils.splitQuery("https://kuku.com" + response2.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    userService.delete(loginId);
  }

  // Wire format as the SDK's proxy serializes it
  private static final ObjectMapper WIRE_MAPPER = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);

  private static class Captured {
    final AtomicReference<String> authHeader = new AtomicReference<>();
    URI uri;
    JsonNode body;
  }

  @SuppressWarnings("unchecked")
  private static MockedStatic<ApiProxyBuilder> mockProxy(ApiProxy apiProxy, Captured captured) {
    MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class);
    mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
      captured.authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
      return apiProxy;
    });
    return mocked;
  }

  private static void captureRequest(ApiProxy apiProxy, Captured captured) {
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), any());
    captured.uri = uri.getValue();
    captured.body = WIRE_MAPPER.valueToTree(body.getValue());
  }

  @Test
  void testSignUpWithProviderAndOptions() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedPhoneRes(MOCK_MASKED_PHONE)).when(apiProxy).post(any(), any(), any());
    User user = User.builder().name("someUserName").loginId("someLoginId")
        .recoveryEmail("recovery@descope.com").recoveryPhone("+15555555556").build();
    SignUpOptions options = SignUpOptions.builder().locale("en-US").tenantId("someTenant").build();
    Captured captured = new Captured();
    String masked;
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      masked = magicLinkService.signUp(DeliveryMethod.SMS, MOCK_PHONE, MOCK_DOMAIN, user, options, "someProvider");
    }
    captureRequest(apiProxy, captured);
    assertEquals(MOCK_MASKED_PHONE, masked);
    assertEquals("/v1/auth/magiclink/signup/sms", captured.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID, captured.authHeader.get());
    // No user phone set, so the login ID is the phone
    assertEquals(MOCK_PHONE, captured.body.get("phone").asText());
    assertEquals(MOCK_PHONE, captured.body.get("loginId").asText());
    assertEquals("someProvider", captured.body.get("providerId").asText());
    assertEquals("someLoginId", captured.body.at("/user/loginId").asText());
    assertEquals("recovery@descope.com", captured.body.at("/user/recoveryEmail").asText());
    assertEquals("+15555555556", captured.body.at("/user/recoveryPhone").asText());
    assertEquals("en-US", captured.body.at("/loginOptions/locale").asText());
    assertEquals("someTenant", captured.body.at("/loginOptions/tenantId").asText());
  }

  @Test
  void testSignUpEmailOmitsUnsetFields() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedEmailRes(MOCK_MASKED_EMAIL)).when(apiProxy).post(any(), any(), any());
    Captured captured = new Captured();
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      magicLinkService.signUp(DeliveryMethod.EMAIL, MOCK_EMAIL, null, null, null, null);
    }
    captureRequest(apiProxy, captured);
    assertEquals("/v1/auth/magiclink/signup/email", captured.uri.getPath());
    assertThat(captured.body.has("phone")).isFalse();
    assertThat(captured.body.has("providerId")).isFalse();
    assertThat(captured.body.has("loginOptions")).isFalse();
  }

  @Test
  void testSignUpSmsWithoutProviderOmitsPhone() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedPhoneRes(MOCK_MASKED_PHONE)).when(apiProxy).post(any(), any(), any());
    Captured captured = new Captured();
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      magicLinkService.signUp(DeliveryMethod.SMS, MOCK_PHONE, MOCK_DOMAIN, null, null);
    }
    captureRequest(apiProxy, captured);
    assertEquals("/v1/auth/magiclink/signup/sms", captured.uri.getPath());
    // Existing overloads keep their pre-providerId body
    assertThat(captured.body.has("phone")).isFalse();
    assertThat(captured.body.has("providerId")).isFalse();
  }

  @Test
  void testSignUpWithProviderForInvalidPhone() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> magicLinkService.signUp(DeliveryMethod.SMS, "notAPhone", MOCK_DOMAIN, null, null, "someProvider"));
    assertNotNull(thrown);
    assertEquals("The user.phone argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInWithProviderAndRecovery() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedEmailRes(MOCK_MASKED_EMAIL)).when(apiProxy).post(any(), any(), any());
    LoginOptions options = LoginOptions.builder().ssoAppId("someLoginApp").tenantId("someTenant").build();
    Captured captured = new Captured();
    String masked;
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      masked = magicLinkService.signIn(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN, null, options,
          "someProvider", "someApp", true);
    }
    captureRequest(apiProxy, captured);
    assertEquals(MOCK_MASKED_EMAIL, masked);
    assertEquals("/v1/auth/magiclink/signin/email", captured.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID, captured.authHeader.get());
    assertEquals(MOCK_EMAIL, captured.body.get("loginId").asText());
    assertEquals("someProvider", captured.body.get("providerId").asText());
    assertEquals("someApp", captured.body.get("ssoAppId").asText());
    assertThat(captured.body.get("useRecovery").asBoolean()).isTrue();
    assertEquals("someLoginApp", captured.body.at("/loginOptions/ssoAppId").asText());
    assertEquals("someTenant", captured.body.at("/loginOptions/tenantId").asText());
  }

  @Test
  void testSignInWithProviderForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> magicLinkService.signIn(DeliveryMethod.EMAIL, "", MOCK_DOMAIN, null, null, "p", "a", true));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpOrInWithOptions() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedPhoneRes(MOCK_MASKED_PHONE)).when(apiProxy).post(any(), any(), any());
    LoginOptions options = LoginOptions.builder().locale("en-US").tenantId("someTenant").build();
    Captured captured = new Captured();
    String masked;
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      masked = magicLinkService.signUpOrIn(DeliveryMethod.SMS, MOCK_PHONE, MOCK_DOMAIN, null, options,
          "someProvider", "someApp");
    }
    captureRequest(apiProxy, captured);
    assertEquals(MOCK_MASKED_PHONE, masked);
    assertEquals("/v1/auth/magiclink/signup-in/sms", captured.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID, captured.authHeader.get());
    assertEquals(MOCK_PHONE, captured.body.get("loginId").asText());
    assertEquals("someProvider", captured.body.get("providerId").asText());
    assertEquals("someApp", captured.body.get("ssoAppId").asText());
    assertEquals("en-US", captured.body.at("/loginOptions/locale").asText());
    assertEquals("someTenant", captured.body.at("/loginOptions/tenantId").asText());
    assertThat(captured.body.has("useRecovery")).isFalse();
  }

  @Test
  void testSignUpOrInWithStepupSendsRefreshToken() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedEmailRes(MOCK_MASKED_EMAIL)).when(apiProxy).post(any(), any(), any());
    LoginOptions options = LoginOptions.builder().stepup(true).build();
    Captured captured = new Captured();
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      magicLinkService.signUpOrIn(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, options,
          null, null);
    }
    captureRequest(apiProxy, captured);
    assertEquals("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN, captured.authHeader.get());
    assertThat(captured.body.at("/loginOptions/stepup").asBoolean()).isTrue();
  }

  @Test
  void testSignUpOrInWithStepupForEmptyToken() {
    LoginOptions options = LoginOptions.builder().stepup(true).build();
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> magicLinkService.signUpOrIn(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN, null, options, null, null));
    assertEquals("The token argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpOrInWithOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> magicLinkService.signUpOrIn(DeliveryMethod.EMAIL, "", MOCK_DOMAIN, null, null, "p", "a"));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailWithProviderLocaleAndConflict() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedEmailRes(MOCK_MASKED_EMAIL)).when(apiProxy).post(any(), any(), any());
    UpdateOptions options = UpdateOptions.builder().providerId("someProvider").locale("en-US")
        .failOnConflict(true).build();
    Captured captured = new Captured();
    String masked;
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      masked = magicLinkService.updateUserEmail(MOCK_EMAIL, UPDATE_MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN,
          options);
    }
    captureRequest(apiProxy, captured);
    assertEquals(MOCK_MASKED_EMAIL, masked);
    assertEquals("/v1/auth/magiclink/update/email", captured.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN, captured.authHeader.get());
    assertEquals(UPDATE_MOCK_EMAIL, captured.body.get("email").asText());
    assertEquals("someProvider", captured.body.get("providerId").asText());
    assertEquals("en-US", captured.body.get("locale").asText());
    assertThat(captured.body.get("failOnConflict").asBoolean()).isTrue();
  }

  @Test
  void testUpdateUserEmailOmitsUnsetOptions() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedEmailRes(MOCK_MASKED_EMAIL)).when(apiProxy).post(any(), any(), any());
    Captured captured = new Captured();
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      magicLinkService.updateUserEmail(MOCK_EMAIL, UPDATE_MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null);
    }
    captureRequest(apiProxy, captured);
    assertThat(captured.body.has("providerId")).isFalse();
    assertThat(captured.body.has("locale")).isFalse();
    assertThat(captured.body.has("failOnConflict")).isFalse();
  }

  @Test
  void testUpdateUserPhoneWithProviderLocaleAndConflict() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedPhoneRes(MOCK_MASKED_PHONE)).when(apiProxy).post(any(), any(), any());
    UpdateOptions options = UpdateOptions.builder().providerId("someProvider").locale("en-US")
        .failOnConflict(false).build();
    Captured captured = new Captured();
    String masked;
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      masked = magicLinkService.updateUserPhone(DeliveryMethod.SMS, MOCK_EMAIL, MOCK_PHONE, MOCK_DOMAIN,
          MOCK_REFRESH_TOKEN, options);
    }
    captureRequest(apiProxy, captured);
    assertEquals(MOCK_MASKED_PHONE, masked);
    assertEquals("/v1/auth/magiclink/update/phone/sms", captured.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN, captured.authHeader.get());
    assertEquals(MOCK_PHONE, captured.body.get("phone").asText());
    assertEquals("someProvider", captured.body.get("providerId").asText());
    assertEquals("en-US", captured.body.get("locale").asText());
    // Explicit false is sent, unlike unset
    assertThat(captured.body.get("failOnConflict").asBoolean(true)).isFalse();
  }

  @SneakyThrows
  @Test
  void testVerifyReadsAllResponseFields() {
    String json = "{\"sessionJwt\":\"someSessionJwt\",\"refreshJwt\":\"someRefreshJwt\","
        + "\"cookieDomain\":\"domain.com\",\"cookiePath\":\"/path\",\"cookieMaxAge\":60,"
        + "\"cookieExpiration\":1700000000,"
        + "\"externalToken\":\"ext\",\"tenantSSOID\":\"ssoId\",\"trustedDeviceJwt\":\"tdj\",\"nextRefreshSeconds\":30,"
        + "\"cookieName\":\"DSR\",\"sessionCookieName\":\"DS\",\"sessionCookieDomain\":\"s.domain.com\","
        + "\"knownDeviceJwt\":\"kdj\",\"externalPasskey\":true,"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"su\",\"samlGeneratedRoles\":\"srl\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ou\",\"oidcGeneratedRoles\":\"orl\"},"
        + "\"user\":{\"userId\":\"u1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,\"SCIM\":true,"
        + "\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":1,\"recoveryEmail\":\"r@d.com\","
        + "\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"+1555\",\"verifiedRecoveryPhone\":true,"
        + "\"modifiedTime\":2,\"roleIds\":[\"r1\"],\"recoveryCodes\":true,\"dependent\":true,"
        + "\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"fr\"],\"permissions\":[\"fp\"],"
        + "\"familyScopedAttributes\":{\"a\":\"b\"}}],\"scimTenantId\":\"t1\",\"samlTenantId\":\"t2\","
        + "\"oidcTenantId\":\"t3\",\"consentTenantId\":\"t4\",\"lastLoginTime\":3,"
        + "\"userTenants\":[{\"tenantId\":\"t1\",\"permissions\":[\"tp\"],\"roleIds\":[\"tr\"]}],"
        + "\"unknownField\":null}}";
    JWTResponse jwtResponse = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .readValue(json, JWTResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());
    Captured captured = new Captured();
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy(apiProxy, captured)) {
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        info = magicLinkService.verify("someToken");
      }
    }
    captureRequest(apiProxy, captured);
    assertEquals("/v1/auth/magiclink/verify", captured.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID, captured.authHeader.get());
    assertEquals("someToken", captured.body.get("token").asText());

    assertEquals("domain.com", info.getCookieDomain());
    assertEquals("/path", info.getCookiePath());
    assertEquals(60, info.getCookieMaxAge());
    assertEquals(1700000000, info.getCookieExpiration());
    assertEquals("ext", info.getExternalToken());
    assertEquals("ssoId", info.getTenantSSOID());
    assertEquals("tdj", info.getTrustedDeviceJwt());
    assertEquals(30, info.getNextRefreshSeconds());
    assertEquals("DSR", info.getCookieName());
    assertEquals("DS", info.getSessionCookieName());
    assertEquals("s.domain.com", info.getSessionCookieDomain());
    assertEquals("kdj", info.getKnownDeviceJwt());
    assertThat(info.getExternalPasskey()).isTrue();

    assertEquals("sr", info.getIdpResponse().getSamlResponse());
    assertEquals("su", info.getIdpResponse().getSamlGeneratedUser());
    assertEquals("srl", info.getIdpResponse().getSamlGeneratedRoles());
    assertEquals("or", info.getIdpResponse().getOidcResponse());
    assertEquals("ou", info.getIdpResponse().getOidcGeneratedUser());
    assertEquals("orl", info.getIdpResponse().getOidcGeneratedRoles());

    UserResponse user = info.getUser();
    assertEquals(Arrays.asList("e1"), user.getExternalIds());
    assertThat(user.getWebauthn()).isTrue();
    assertThat(user.getPassword()).isTrue();
    assertThat(user.getSCIM()).isTrue();
    assertThat(user.getPush()).isTrue();
    assertEquals(Arrays.asList("p1"), user.getPermissions());
    assertThat(user.getOIDC()).isTrue();
    assertEquals(1L, user.getConsentExpiration());
    assertEquals("r@d.com", user.getRecoveryEmail());
    assertThat(user.getVerifiedRecoveryEmail()).isTrue();
    assertEquals("+1555", user.getRecoveryPhone());
    assertThat(user.getVerifiedRecoveryPhone()).isTrue();
    assertEquals(2L, user.getModifiedTime());
    assertEquals(Arrays.asList("r1"), user.getRoleIds());
    assertThat(user.getRecoveryCodes()).isTrue();
    assertThat(user.getDependent()).isTrue();
    assertEquals("f1", user.getUserFamilies().get(0).getFamilyId());
    assertEquals(Arrays.asList("fr"), user.getUserFamilies().get(0).getRoleNames());
    assertEquals(Arrays.asList("fp"), user.getUserFamilies().get(0).getPermissions());
    assertEquals("b", user.getUserFamilies().get(0).getFamilyScopedAttributes().get("a"));
    assertEquals("t1", user.getScimTenantId());
    assertEquals("t2", user.getSamlTenantId());
    assertEquals("t3", user.getOidcTenantId());
    assertEquals("t4", user.getConsentTenantId());
    assertEquals(3L, user.getLastLoginTime());
    assertEquals(Arrays.asList("tp"), user.getUserTenants().get(0).getPermissions());
    assertEquals(Arrays.asList("tr"), user.getUserTenants().get(0).getRoleIds());
  }

  @Test
  void testAssociatedTenantResponseFieldsNotSent() {
    AssociatedTenant tenant = new AssociatedTenant("t1", null, Arrays.asList("r"), Arrays.asList("p"),
        Arrays.asList("id"));
    JsonNode node = WIRE_MAPPER.valueToTree(tenant);
    assertEquals("t1", node.get("tenantId").asText());
    assertThat(node.has("permissions")).isFalse();
    assertThat(node.has("roleIds")).isFalse();
  }
}
