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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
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

  private static final String BASE_URL = "https://api.descope.com";
  private static final String AUTH_MANAGEMENT_KEY = "someAuthManagementKey";

  /** Captures one POST: its path, JSON body and Authorization header. */
  private static class Captured {
    String header;
    URI uri;
    Map<String, Object> body;
    Object result;
  }

  @SneakyThrows
  @SuppressWarnings("unchecked")
  private static Captured call(String authManagementKey, Object response, Function<MagicLinkService, Object> fn) {
    MagicLinkService service = service(authManagementKey);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
        .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    AtomicReference<String> header = new AtomicReference<>();
    Captured captured = new Captured();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      mockedJwtUtils.when(() -> JwtUtils.isJWTRequired(any())).thenCallRealMethod();
      captured.result = fn.apply(service);
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(response.getClass()));
    ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
    captured.uri = uri.getValue();
    captured.body = mapper.readValue(mapper.writeValueAsString(body.getValue()), Map.class);
    captured.header = header.get();
    return captured;
  }

  private static MagicLinkService service(String authManagementKey) {
    Client client = Client.builder()
        .uri(BASE_URL)
        .projectId(PROJECT_ID)
        .authManagementKey(authManagementKey)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return AuthenticationServiceBuilder.buildServices(client).getMagicLinkService();
  }

  private static Map<String, Object> map(Object... kv) {
    Map<String, Object> m = new HashMap<>();
    for (int i = 0; i < kv.length; i += 2) {
      m.put((String) kv[i], kv[i + 1]);
    }
    return m;
  }

  @Test
  void testSignUpWithProviderIdSendsSmsPhone() {
    User user = User.builder().name("someName").build();
    SignUpOptions signUpOptions = SignUpOptions.builder()
        .customClaims(Collections.singletonMap("k1", "v1"))
        .templateOptions(Collections.singletonMap("t1", "v1"))
        .build();
    Captured c = call(AUTH_MANAGEMENT_KEY, new MaskedPhoneRes(MOCK_MASKED_PHONE),
        s -> s.signUp(DeliveryMethod.SMS, MOCK_PHONE, MOCK_DOMAIN, user, signUpOptions, "someProvider"));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/signup/sms");
    assertThat(c.header).isEqualTo("Bearer " + PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY);
    assertThat(c.body).isEqualTo(map(
        "loginId", MOCK_PHONE,
        "URI", MOCK_DOMAIN,
        "phone", MOCK_PHONE,
        "providerId", "someProvider",
        "user", map("name", "someName"),
        "loginOptions", map("customClaims", map("k1", "v1"), "templateOptions", map("t1", "v1"))));
    assertThat(c.result).isEqualTo(MOCK_MASKED_PHONE);
  }

  @Test
  void testSignUpWithProviderIdKeepsUserPhone() {
    User user = User.builder().phone("+972555555555").build();
    Captured c = call(null, new MaskedPhoneRes(MOCK_MASKED_PHONE),
        s -> s.signUp(DeliveryMethod.SMS, "someLoginId", null, user, null, null));
    assertThat(c.header).isEqualTo("Bearer " + PROJECT_ID);
    assertThat(c.body).isEqualTo(map(
        "loginId", "someLoginId", "phone", "+972555555555", "user", map("phone", "+972555555555")));
  }

  @Test
  void testSignUpOlderOverloadSendsNoSmsPhone() {
    Captured c = call(null, new MaskedPhoneRes(MOCK_MASKED_PHONE),
        s -> s.signUp(DeliveryMethod.SMS, MOCK_PHONE, null, null, null));
    assertThat(c.body).isEqualTo(map("loginId", MOCK_PHONE, "user", map()));
  }

  @Test
  void testSignUpEmailWithProviderId() {
    Captured c = call(null, new MaskedEmailRes(MOCK_MASKED_EMAIL),
        s -> s.signUp(DeliveryMethod.EMAIL, MOCK_EMAIL, null, null, null, "someProvider"));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/signup/email");
    assertThat(c.body).isEqualTo(map(
        "loginId", MOCK_EMAIL, "email", MOCK_EMAIL, "providerId", "someProvider", "user", map("email", MOCK_EMAIL)));
    assertThat(c.result).isEqualTo(MOCK_MASKED_EMAIL);
  }

  @Test
  void testSignUpWithProviderIdInvalidArguments() {
    MagicLinkService s = service(null);
    assertThatThrownBy(() -> s.signUp(DeliveryMethod.SMS, "", null, null, null, "p"))
        .isInstanceOf(ServerCommonException.class).hasMessage("The Login ID argument is invalid");
    assertThatThrownBy(() -> s.signUp(DeliveryMethod.SMS, "notAPhone", null, null, null, "p"))
        .isInstanceOf(ServerCommonException.class).hasMessage("The user.phone argument is invalid");
  }

  @Test
  void testSignInWithProviderIdSsoAppIdAndRecovery() {
    LoginOptions loginOptions = LoginOptions.builder()
        .customClaims(Collections.singletonMap("k1", "v1"))
        .locale("en")
        .build();
    Captured c = call(null, new MaskedEmailRes(MOCK_MASKED_EMAIL),
        s -> s.signIn(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN, null, loginOptions, "someProvider",
            "someSsoApp", true));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/signin/email");
    assertThat(c.header).isEqualTo("Bearer " + PROJECT_ID);
    assertThat(c.body).isEqualTo(map(
        "loginId", MOCK_EMAIL,
        "URI", MOCK_DOMAIN,
        "providerId", "someProvider",
        "ssoAppId", "someSsoApp",
        "useRecovery", true,
        "loginOptions", map("stepup", false, "mfa", false, "revokeOtherSessions", false, "jwtrequired", false,
            "customClaims", map("k1", "v1"), "locale", "en")));
    assertThat(c.result).isEqualTo(MOCK_MASKED_EMAIL);
  }

  @Test
  void testSignInWithProviderIdStepUpSendsRefreshToken() {
    LoginOptions loginOptions = LoginOptions.builder().stepup(true).build();
    Captured c = call(AUTH_MANAGEMENT_KEY, new MaskedPhoneRes(MOCK_MASKED_PHONE),
        s -> s.signIn(DeliveryMethod.SMS, MOCK_PHONE, null, MOCK_REFRESH_TOKEN, loginOptions, "someProvider",
            null, null));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/signin/sms");
    assertThat(c.header).isEqualTo("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN + ":" + AUTH_MANAGEMENT_KEY);
    assertThat(c.body).isEqualTo(map(
        "loginId", MOCK_PHONE, "providerId", "someProvider",
        "loginOptions", map("stepup", true, "mfa", false, "revokeOtherSessions", false, "jwtrequired", true)));
    assertThat(c.result).isEqualTo(MOCK_MASKED_PHONE);
  }

  @Test
  void testSignInWithProviderIdInvalidArguments() {
    MagicLinkService s = service(null);
    assertThatThrownBy(() -> s.signIn(DeliveryMethod.EMAIL, "", null, null, null, "p", null, null))
        .isInstanceOf(ServerCommonException.class).hasMessage("The Login ID argument is invalid");
    LoginOptions mfa = LoginOptions.builder().mfa(true).build();
    assertThatThrownBy(() -> s.signIn(DeliveryMethod.EMAIL, MOCK_EMAIL, null, "", mfa, "p", null, null))
        .isInstanceOf(ServerCommonException.class).hasMessage("The token argument is invalid");
  }

  @Test
  void testSignUpOrInWithOptions() {
    SignUpOptions signUpOptions = SignUpOptions.builder()
        .customClaims(Collections.singletonMap("k1", "v1"))
        .templateOptions(Collections.singletonMap("t1", "v1"))
        .build();
    Captured c = call(AUTH_MANAGEMENT_KEY, new MaskedPhoneRes(MOCK_MASKED_PHONE),
        s -> s.signUpOrIn(DeliveryMethod.SMS, MOCK_PHONE, MOCK_DOMAIN, signUpOptions, "someProvider", "someSsoApp"));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/signup-in/sms");
    assertThat(c.header).isEqualTo("Bearer " + PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY);
    assertThat(c.body).isEqualTo(map(
        "loginId", MOCK_PHONE,
        "URI", MOCK_DOMAIN,
        "providerId", "someProvider",
        "ssoAppId", "someSsoApp",
        "loginOptions", map("customClaims", map("k1", "v1"), "templateOptions", map("t1", "v1"))));
    assertThat(c.result).isEqualTo(MOCK_MASKED_PHONE);
  }

  @Test
  void testSignUpOrInWithOptionsUnset() {
    Captured c = call(null, new MaskedEmailRes(MOCK_MASKED_EMAIL),
        s -> s.signUpOrIn(DeliveryMethod.EMAIL, MOCK_EMAIL, null, null, null, null));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/signup-in/email");
    assertThat(c.body).isEqualTo(map("loginId", MOCK_EMAIL));
  }

  @Test
  void testSignUpOrInWithOptionsEmptyLoginId() {
    assertThatThrownBy(() -> service(null).signUpOrIn(DeliveryMethod.EMAIL, "", null, null, "p", null))
        .isInstanceOf(ServerCommonException.class).hasMessage("The Login ID argument is invalid");
  }

  @Test
  void testUpdateUserEmailWithProviderIdLocaleAndConflict() {
    UpdateOptions updateOptions = UpdateOptions.builder().addToLoginIds(true).build();
    Captured c = call(AUTH_MANAGEMENT_KEY, new MaskedEmailRes(MOCK_MASKED_EMAIL),
        s -> s.updateUserEmail(MOCK_EMAIL, UPDATE_MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, updateOptions,
            Collections.singletonMap("t1", "v1"), "someProvider", "en", true));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/update/email");
    assertThat(c.header).isEqualTo("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN + ":" + AUTH_MANAGEMENT_KEY);
    assertThat(c.body).isEqualTo(map(
        "loginId", MOCK_EMAIL,
        "email", UPDATE_MOCK_EMAIL,
        "URI", MOCK_DOMAIN,
        "crossDevice", false,
        "addToLoginIDs", true,
        "onMergeUseExisting", false,
        "templateOptions", map("t1", "v1"),
        "providerId", "someProvider",
        "locale", "en",
        "failOnConflict", true));
    assertThat(c.result).isEqualTo(MOCK_MASKED_EMAIL);
  }

  @Test
  void testUpdateUserEmailWithProviderIdInvalidArguments() {
    MagicLinkService s = service(null);
    assertThatThrownBy(() -> s.updateUserEmail("", MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, null, null, "p", null, null))
        .isInstanceOf(ServerCommonException.class).hasMessage("The Login ID argument is invalid");
    assertThatThrownBy(() -> s.updateUserEmail(MOCK_EMAIL, "bad", null, MOCK_REFRESH_TOKEN, null, null, "p", null,
        null)).isInstanceOf(ServerCommonException.class).hasMessage("The Email argument is invalid");
    assertThatThrownBy(() -> s.updateUserEmail(MOCK_EMAIL, MOCK_EMAIL, null, "", null, null, "p", null, null))
        .isInstanceOf(ServerCommonException.class).hasMessage("The Refresh Token argument is invalid");
  }

  @Test
  void testUpdateUserPhoneWithProviderIdLocaleAndConflict() {
    Captured c = call(null, new MaskedPhoneRes(MOCK_MASKED_PHONE),
        s -> s.updateUserPhone(DeliveryMethod.SMS, MOCK_EMAIL, MOCK_PHONE, null, MOCK_REFRESH_TOKEN, null, null,
            "someProvider", "fr", false));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/update/phone/sms");
    assertThat(c.header).isEqualTo("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN);
    assertThat(c.body).isEqualTo(map(
        "loginId", MOCK_EMAIL,
        "phone", MOCK_PHONE,
        "crossDevice", false,
        "addToLoginIDs", false,
        "onMergeUseExisting", false,
        "providerId", "someProvider",
        "locale", "fr",
        "failOnConflict", false));
    assertThat(c.result).isEqualTo(MOCK_MASKED_PHONE);
  }

  @Test
  void testUpdateUserPhoneWithProviderIdInvalidArguments() {
    MagicLinkService s = service(null);
    assertThatThrownBy(() -> s.updateUserPhone(DeliveryMethod.SMS, "", MOCK_PHONE, null, MOCK_REFRESH_TOKEN, null,
        null, "p", null, null)).isInstanceOf(ServerCommonException.class)
        .hasMessage("The Login ID argument is invalid");
    assertThatThrownBy(() -> s.updateUserPhone(DeliveryMethod.SMS, MOCK_EMAIL, "bad", null, MOCK_REFRESH_TOKEN, null,
        null, "p", null, null)).isInstanceOf(ServerCommonException.class).hasMessage("The Phone argument is invalid");
    assertThatThrownBy(() -> s.updateUserPhone(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_PHONE, null,
        MOCK_REFRESH_TOKEN, null, null, "p", null, null)).isInstanceOf(ServerCommonException.class)
        .hasMessage("The Method argument is invalid");
    assertThatThrownBy(() -> s.updateUserPhone(DeliveryMethod.SMS, MOCK_EMAIL, MOCK_PHONE, null, "", null, null,
        "p", null, null)).isInstanceOf(ServerCommonException.class)
        .hasMessage("The Refresh Token argument is invalid");
  }

  @SneakyThrows
  @Test
  void testVerifyReturnsCookieAndSessionDetails() {
    JWTResponse response = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .readValue("{\"sessionJwt\":\"someSessionJwt\","
        + "\"refreshJwt\":\"someRefreshJwt\",\"cookieDomain\":\"domain.com\",\"cookiePath\":\"/\","
        + "\"cookieMaxAge\":100,\"cookieExpiration\":200,\"sessionExpiration\":300,"
        + "\"externalToken\":\"someExternalToken\",\"claims\":{\"c1\":\"v1\"},\"tenantSSOID\":\"someTenant\","
        + "\"trustedDeviceJwt\":\"someTrustedJwt\",\"nextRefreshSeconds\":400,\"cookieName\":\"DSR\","
        + "\"sessionCookieName\":\"DS\",\"sessionCookieDomain\":\"session.domain.com\","
        + "\"knownDeviceJwt\":\"someKnownJwt\",\"externalPasskey\":true,\"unknownField\":1}", JWTResponse.class);
    Captured c = call(null, response, s -> s.verify("someToken"));
    assertThat(c.uri.toString()).isEqualTo(BASE_URL + "/v1/auth/magiclink/verify");
    assertThat(c.header).isEqualTo("Bearer " + PROJECT_ID);
    assertThat(c.body).isEqualTo(map("token", "someToken"));
    AuthenticationInfo info = (AuthenticationInfo) c.result;
    assertThat(info.getToken()).isEqualTo(MOCK_TOKEN);
    assertThat(info.getRefreshToken()).isEqualTo(MOCK_TOKEN);
    assertThat(info.getCookieDomain()).isEqualTo("domain.com");
    assertThat(info.getCookiePath()).isEqualTo("/");
    assertThat(info.getCookieMaxAge()).isEqualTo(100);
    assertThat(info.getCookieExpiration()).isEqualTo(200);
    assertThat(info.getSessionExpiration()).isEqualTo(300);
    assertThat(info.getExternalToken()).isEqualTo("someExternalToken");
    assertThat(info.getClaims()).isEqualTo(map("c1", "v1"));
    assertThat(info.getTenantSsoId()).isEqualTo("someTenant");
    assertThat(info.getTrustedDeviceJwt()).isEqualTo("someTrustedJwt");
    assertThat(info.getNextRefreshSeconds()).isEqualTo(400);
    assertThat(info.getCookieName()).isEqualTo("DSR");
    assertThat(info.getSessionCookieName()).isEqualTo("DS");
    assertThat(info.getSessionCookieDomain()).isEqualTo("session.domain.com");
    assertThat(info.getKnownDeviceJwt()).isEqualTo("someKnownJwt");
    assertThat(info.getExternalPasskey()).isTrue();
  }

  @SneakyThrows
  @Test
  void testVerifyWithNullFields() {
    JWTResponse response = new ObjectMapper().readValue(
        "{\"sessionJwt\":\"someSessionJwt\",\"claims\":null,\"cookieMaxAge\":null}", JWTResponse.class);
    AuthenticationInfo info = (AuthenticationInfo) call(null, response, s -> s.verify("someToken")).result;
    assertThat(info.getClaims()).isNull();
    assertThat(info.getCookieMaxAge()).isNull();
    assertThat(info.getExternalPasskey()).isNull();
  }
}
