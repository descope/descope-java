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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.IDPResponse;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.client.Client;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignInOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.magiclink.response.MaskedEmailRes;
import com.descope.model.magiclink.response.MaskedPhoneRes;
import com.descope.model.user.User;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.MagicLinkTestUserResponse;
import com.descope.model.user.response.UserFamily;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class MagicLinkServiceImplTest {

  private static final byte[] PKCE = "challenge".getBytes(StandardCharsets.UTF_8);
  private static final String PKCE_BASE64 = Base64.getEncoder().encodeToString(PKCE);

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
  void testIMDeliveryMethodIsRejected() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      User user = User.builder().phone(MOCK_PHONE).build();
      assertEquals("The DeliveryMethod argument is invalid", assertThrows(ServerCommonException.class,
          () -> magicLinkService.signIn(DeliveryMethod.IM, MOCK_PHONE, MOCK_URL, null, null)).getMessage());
      assertEquals("The DeliveryMethod argument is invalid", assertThrows(ServerCommonException.class,
          () -> magicLinkService.signUp(DeliveryMethod.IM, MOCK_PHONE, MOCK_URL, user)).getMessage());
      assertEquals("The DeliveryMethod argument is invalid", assertThrows(ServerCommonException.class,
          () -> magicLinkService.signUpOrIn(DeliveryMethod.IM, MOCK_PHONE, MOCK_URL)).getMessage());
      assertEquals("The Method argument is invalid", assertThrows(ServerCommonException.class,
          () -> magicLinkService.updateUserPhone(DeliveryMethod.IM, MOCK_PHONE, MOCK_PHONE, MOCK_URL,
              MOCK_REFRESH_TOKEN, null)).getMessage());
    }
    verify(apiProxy, never()).post(any(), any(), any());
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

  @Test
  void signInSendsSignInOptions() throws Exception {
    LoginOptions loginOptions = LoginOptions.builder()
        .tenantId("tenant1").ssoAppId("app1").pkceChallenge(PKCE).build();
    SignInOptions signInOptions = new SignInOptions("provider1", "app2", true);
    SentRequest sent = send(new MaskedEmailRes(MOCK_MASKED_EMAIL), mls -> assertThat(
        mls.signIn(DeliveryMethod.EMAIL, MOCK_EMAIL, null, null, loginOptions, signInOptions))
        .isEqualTo(MOCK_MASKED_EMAIL));

    assertThat(sent.path).isEqualTo("/v1/auth/magiclink/signin/email");
    assertThat(sent.header).isEqualTo("Bearer " + PROJECT_ID);
    Map<String, Object> body = sent.json();
    assertThat(body).containsEntry("loginId", MOCK_EMAIL).containsEntry("providerId", "provider1")
        .containsEntry("ssoAppId", "app2").containsEntry("useRecovery", true);
    assertThat((Map<String, Object>) body.get("loginOptions")).containsEntry("tenantId", "tenant1")
        .containsEntry("ssoAppId", "app1").containsEntry("pkceChallenge", PKCE_BASE64);
  }

  @Test
  void signInWithSignInOptionsRequiresLoginId() {
    assertThrows(ServerCommonException.class, () -> magicLinkService.signIn(
        DeliveryMethod.EMAIL, "", MOCK_URL, null, null, new SignInOptions()));
  }

  @Test
  void signUpOrInSendsLoginAndSignInOptions() throws Exception {
    LoginOptions loginOptions = LoginOptions.builder()
        .tenantId("tenant1").ssoAppId("app1").pkceChallenge(PKCE).build();
    SignInOptions signInOptions = new SignInOptions("provider1", "app2", false);
    SentRequest sent = send(new MaskedPhoneRes(MOCK_MASKED_PHONE), mls -> assertThat(
        mls.signUpOrIn(DeliveryMethod.SMS, MOCK_PHONE, null, null, loginOptions, signInOptions))
        .isEqualTo(MOCK_MASKED_PHONE));

    assertThat(sent.path).isEqualTo("/v1/auth/magiclink/signup-in/sms");
    assertThat(sent.header).isEqualTo("Bearer " + PROJECT_ID);
    Map<String, Object> body = sent.json();
    assertThat(body).containsEntry("loginId", MOCK_PHONE).containsEntry("providerId", "provider1")
        .containsEntry("ssoAppId", "app2").containsEntry("useRecovery", false);
    assertThat((Map<String, Object>) body.get("loginOptions")).containsEntry("tenantId", "tenant1")
        .containsEntry("ssoAppId", "app1").containsEntry("pkceChallenge", PKCE_BASE64);
  }

  @Test
  void signUpOrInStepupSendsRefreshToken() throws Exception {
    LoginOptions loginOptions = LoginOptions.builder().stepup(true).build();
    SentRequest sent = send(new MaskedEmailRes(MOCK_MASKED_EMAIL), mls -> mls.signUpOrIn(
        DeliveryMethod.EMAIL, MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, loginOptions, null));

    assertThat(sent.header).isEqualTo("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN);
  }

  @Test
  void signUpOrInWithOptionsChecksArguments() {
    assertThrows(ServerCommonException.class, () -> magicLinkService.signUpOrIn(
        DeliveryMethod.EMAIL, "", MOCK_URL, null, null, null));
    LoginOptions stepup = LoginOptions.builder().stepup(true).build();
    assertThrows(ServerCommonException.class, () -> magicLinkService.signUpOrIn(
        DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_URL, null, stepup, null));
  }

  @Test
  void signUpSendsProviderTemplateAndOptions() throws Exception {
    User user = User.builder().email(MOCK_EMAIL).recoveryEmail("recovery@descope.com")
        .recoveryPhone("+15555555555").build();
    SignUpOptions signUpOptions = SignUpOptions.builder().locale("en").templateId("template1")
        .tenantId("tenant1").pkceChallenge(PKCE).build();
    SentRequest sent = send(new MaskedEmailRes(MOCK_MASKED_EMAIL), mls -> assertThat(mls.signUp(
        DeliveryMethod.EMAIL, MOCK_EMAIL, null, user, signUpOptions, "provider1", "template2"))
        .isEqualTo(MOCK_MASKED_EMAIL));

    assertThat(sent.path).isEqualTo("/v1/auth/magiclink/signup/email");
    assertThat(sent.header).isEqualTo("Bearer " + PROJECT_ID);
    Map<String, Object> body = sent.json();
    assertThat(body).containsEntry("providerId", "provider1").containsEntry("templateId", "template2");
    assertThat((Map<String, Object>) body.get("user")).containsEntry("recoveryEmail", "recovery@descope.com")
        .containsEntry("recoveryPhone", "+15555555555");
    assertThat((Map<String, Object>) body.get("loginOptions")).containsEntry("locale", "en")
        .containsEntry("templateId", "template1").containsEntry("tenantId", "tenant1")
        .containsEntry("pkceChallenge", PKCE_BASE64);
  }

  @Test
  void signUpWithProviderChecksDeliveryMethod() {
    assertThrows(ServerCommonException.class, () -> magicLinkService.signUp(
        DeliveryMethod.SMS, MOCK_PHONE, MOCK_URL, new User(), null, "provider1", null));
  }

  @Test
  void updateUserEmailSendsUpdateOptions() throws Exception {
    UpdateOptions updateOptions = UpdateOptions.builder().providerId("provider1").templateId("template1")
        .locale("en").failOnConflict(true).build();
    SentRequest sent = send(new MaskedEmailRes(MOCK_MASKED_EMAIL), mls -> assertThat(mls.updateUserEmail(
        MOCK_EMAIL, UPDATE_MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, updateOptions))
        .isEqualTo(MOCK_MASKED_EMAIL));

    assertThat(sent.path).isEqualTo("/v1/auth/magiclink/update/email");
    assertThat(sent.header).isEqualTo("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN);
    assertThat(sent.json()).containsEntry("email", UPDATE_MOCK_EMAIL).containsEntry("providerId", "provider1")
        .containsEntry("templateId", "template1").containsEntry("locale", "en")
        .containsEntry("failOnConflict", true);
  }

  @Test
  void updateUserPhoneSendsUpdateOptions() throws Exception {
    UpdateOptions updateOptions = UpdateOptions.builder().providerId("provider1").templateId("template1")
        .locale("en").failOnConflict(false).build();
    SentRequest sent = send(new MaskedPhoneRes(MOCK_MASKED_PHONE), mls -> assertThat(mls.updateUserPhone(
        DeliveryMethod.WHATSAPP, MOCK_PHONE, MOCK_PHONE, null, MOCK_REFRESH_TOKEN, updateOptions))
        .isEqualTo(MOCK_MASKED_PHONE));

    assertThat(sent.path).isEqualTo("/v1/auth/magiclink/update/phone/whatsapp");
    assertThat(sent.header).isEqualTo("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN);
    assertThat(sent.json()).containsEntry("phone", MOCK_PHONE).containsEntry("providerId", "provider1")
        .containsEntry("templateId", "template1").containsEntry("locale", "en")
        .containsEntry("failOnConflict", false);
  }

  @Test
  void updateWithoutNewOptionsOmitsThem() throws Exception {
    SentRequest sent = send(new MaskedEmailRes(MOCK_MASKED_EMAIL), mls -> mls.updateUserEmail(
        MOCK_EMAIL, UPDATE_MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, null));

    assertThat(sent.json()).doesNotContainKeys("providerId", "templateId", "locale", "failOnConflict");
  }

  @SneakyThrows
  @Test
  void verifyReturnsAllResponseFields() {
    String json = "{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"sessionExpiration\":10,"
        + "\"externalToken\":\"ext\",\"claims\":{\"a\":\"b\"},\"tenantSSOID\":\"sso1\","
        + "\"trustedDeviceJwt\":\"tdj\",\"nextRefreshSeconds\":20,\"cookieName\":\"cn\","
        + "\"sessionCookieName\":\"scn\",\"sessionCookieDomain\":\"scd\",\"knownDeviceJwt\":\"kdj\","
        + "\"externalPasskey\":true,\"unknownField\":1,"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"},"
        + "\"user\":{\"userId\":\"u1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,"
        + "\"SCIM\":true,\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":30,"
        + "\"recoveryEmail\":\"re\",\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"rp\","
        + "\"verifiedRecoveryPhone\":true,\"modifiedTime\":40,\"roleIds\":[\"r1\"],\"recoveryCodes\":true,"
        + "\"dependent\":true,\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"rn\"],"
        + "\"permissions\":[\"fp\"],\"familyScopedAttributes\":{\"k\":\"v\"}}],\"scimTenantId\":\"st\","
        + "\"samlTenantId\":\"sat\",\"oidcTenantId\":\"ot\",\"consentTenantId\":\"ct\",\"lastLoginTime\":50}}";
    JWTResponse jwtResponse = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false).readValue(json, JWTResponse.class);

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        info = magicLinkService.verify("SomeToken");
      }
    }

    assertThat(info.getSessionExpiration()).isEqualTo(10);
    assertThat(info.getExternalToken()).isEqualTo("ext");
    assertThat(info.getClaims()).containsEntry("a", "b");
    assertThat(info.getTenantSSOID()).isEqualTo("sso1");
    assertThat(info.getTrustedDeviceJwt()).isEqualTo("tdj");
    assertThat(info.getNextRefreshSeconds()).isEqualTo(20);
    assertThat(info.getCookieName()).isEqualTo("cn");
    assertThat(info.getSessionCookieName()).isEqualTo("scn");
    assertThat(info.getSessionCookieDomain()).isEqualTo("scd");
    assertThat(info.getKnownDeviceJwt()).isEqualTo("kdj");
    assertThat(info.getExternalPasskey()).isTrue();
    IDPResponse idp = info.getIdpResponse();
    assertThat(idp.getSamlResponse()).isEqualTo("sr");
    assertThat(idp.getSamlGeneratedUser()).isEqualTo("sgu");
    assertThat(idp.getSamlGeneratedRoles()).isEqualTo("sgr");
    assertThat(idp.getOidcResponse()).isEqualTo("or");
    assertThat(idp.getOidcGeneratedUser()).isEqualTo("ogu");
    assertThat(idp.getOidcGeneratedRoles()).isEqualTo("ogr");
    UserResponse user = info.getUser();
    assertThat(user.getExternalIds()).containsExactly("e1");
    assertThat(user.getWebauthn()).isTrue();
    assertThat(user.getPassword()).isTrue();
    assertThat(user.getSCIM()).isTrue();
    assertThat(user.getPush()).isTrue();
    assertThat(user.getPermissions()).containsExactly("p1");
    assertThat(user.getOIDC()).isTrue();
    assertThat(user.getConsentExpiration()).isEqualTo(30L);
    assertThat(user.getRecoveryEmail()).isEqualTo("re");
    assertThat(user.getVerifiedRecoveryEmail()).isTrue();
    assertThat(user.getRecoveryPhone()).isEqualTo("rp");
    assertThat(user.getVerifiedRecoveryPhone()).isTrue();
    assertThat(user.getModifiedTime()).isEqualTo(40L);
    assertThat(user.getRoleIds()).containsExactly("r1");
    assertThat(user.getRecoveryCodes()).isTrue();
    assertThat(user.getDependent()).isTrue();
    UserFamily family = user.getUserFamilies().get(0);
    assertThat(family.getFamilyId()).isEqualTo("f1");
    assertThat(family.getRoleNames()).containsExactly("rn");
    assertThat(family.getPermissions()).containsExactly("fp");
    assertThat(family.getFamilyScopedAttributes()).containsEntry("k", "v");
    assertThat(user.getScimTenantId()).isEqualTo("st");
    assertThat(user.getSamlTenantId()).isEqualTo("sat");
    assertThat(user.getOidcTenantId()).isEqualTo("ot");
    assertThat(user.getConsentTenantId()).isEqualTo("ct");
    assertThat(user.getLastLoginTime()).isEqualTo(50L);
  }

  private static class SentRequest {
    private String path;
    private Object body;
    private String header;

    @SuppressWarnings("unchecked")
    Map<String, Object> json() throws Exception {
      ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
      return mapper.readValue(mapper.writeValueAsString(body), Map.class);
    }
  }

  // Runs the call against a mocked proxy and captures the request it sent
  @SuppressWarnings("unchecked")
  private SentRequest send(Object response, Consumer<MagicLinkService> call) {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      call.accept(magicLinkService);
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy, times(1)).post(uriCaptor.capture(), bodyCaptor.capture(), any());
    SentRequest sent = new SentRequest();
    sent.path = uriCaptor.getValue().getPath();
    sent.body = bodyCaptor.getValue();
    sent.header = header.get();
    return sent;
  }
}
