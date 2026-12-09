package com.descope.sdk.auth.impl;

import static com.descope.literals.AppConstants.OAUTH_PROVIDER_GOOGLE;
import static com.descope.sdk.TestUtils.MOCK_JWT_RESPONSE;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_URL;
import static com.descope.sdk.TestUtils.PROJECT_ID;
import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.descope.enums.OAuthPrompt;
import com.descope.exception.ClientFunctionalException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.IDPResponse;
import com.descope.model.auth.OAuthResponse;
import com.descope.model.auth.OAuthStartOptions;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.OAuthService;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLDecoder;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class OAuthServiceImplTest {

  private OAuthService oauthService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.oauthService = AuthenticationServiceBuilder.buildServices(client).getOauthService();
  }

  @Test
  void testStart() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new OAuthResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String start = oauthService.start("provider", "returnurl", new LoginOptions());
      Assertions.assertThat(start).isNotBlank().contains(MOCK_URL);
    }
  }

  @Test
  void testStartWithAuthParams() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new OAuthResponse(MOCK_URL + "?q=t%40")).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      Map<String, String> params = mapOf("aa", "val1@kiki");
      params.put("bb", "val2%xxx");

      String start = oauthService.start("provider", "returnurl", new LoginOptions(), params);
      Assertions.assertThat(start).isNotBlank().contains(MOCK_URL + "?q=t%40");
      Assertions.assertThat(start).isNotBlank().contains("val1%40kiki");
      Assertions.assertThat(start).isNotBlank().contains("val2%25xxx");
      Assertions.assertThat(start).isNotBlank().contains("aa=");
      Assertions.assertThat(start).isNotBlank().contains("bb=");
    }
  }

  @Test
  void testStartStepUpAndMfaSendRefreshJwtAsBearer() {
    String refreshJwt = "some-refresh-jwt";
    for (LoginOptions options : Arrays.asList(LoginOptions.builder().stepup(true).jwt(refreshJwt).build(),
        LoginOptions.builder().mfa(true).jwt(refreshJwt).build())) {
      String expected = "Bearer " + PROJECT_ID + ":" + refreshJwt;
      Assertions.assertThat(startAuthHeader(null, s -> s.start("google", null, options))).isEqualTo(expected);
      Assertions.assertThat(startAuthHeader(null, s -> s.start("google", null, options, null))).isEqualTo(expected);
      Assertions.assertThat(startAuthHeader(null, s -> s.startSignIn("google", null, options))).isEqualTo(expected);
      Assertions.assertThat(startAuthHeader(null, s -> s.startSignIn("google", null, options, null)))
          .isEqualTo(expected);
      Assertions.assertThat(startAuthHeader(null, s -> s.startSignUp("google", null, options))).isEqualTo(expected);
      Assertions.assertThat(startAuthHeader(null, s -> s.startSignUp("google", null, options, null)))
          .isEqualTo(expected);
      Assertions.assertThat(startAuthHeader("some-auth-management-key", s -> s.start("google", null, options)))
          .isEqualTo(expected + ":some-auth-management-key");
    }
  }

  @Test
  void testStartWithoutStepUpOrMfaSendsProjectIdOnly() {
    LoginOptions options = LoginOptions.builder().jwt("some-refresh-jwt").build();
    Assertions.assertThat(startAuthHeader(null, s -> s.start("google", null, options)))
        .isEqualTo("Bearer " + PROJECT_ID);
    Assertions.assertThat(startAuthHeader(null, s -> s.start("google", null, null)))
        .isEqualTo("Bearer " + PROJECT_ID);
  }

  @Test
  void testStartStepUpWithoutRefreshJwtFails() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new OAuthResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertThatThrownBy(() -> oauthService.start("google", null, LoginOptions.builder().stepup(true).build()))
          .isInstanceOf(ServerCommonException.class).hasMessageContaining("refreshToken");
      assertThatThrownBy(() -> oauthService.startSignIn("google", null, LoginOptions.builder().mfa(true).build()))
          .isInstanceOf(ServerCommonException.class).hasMessageContaining("refreshToken");
      assertThatThrownBy(() -> oauthService.startSignUp("google", null, LoginOptions.builder().stepup(true).build()))
          .isInstanceOf(ServerCommonException.class).hasMessageContaining("refreshToken");
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  /** Runs the given start call and returns the Authorization header it was sent with. */
  @SuppressWarnings("unchecked")
  private static String startAuthHeader(String authManagementKey, Function<OAuthService, String> call) {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .authManagementKey(authManagementKey)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    OAuthService service = AuthenticationServiceBuilder.buildServices(client).getOauthService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new OAuthResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> captured = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        captured.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      Assertions.assertThat(call.apply(service)).contains(MOCK_URL);
    }
    return captured.get();
  }

  @Test
  void testStartWithStartOptions() throws Exception {
    OAuthStartOptions startOptions = OAuthStartOptions.builder()
        .prompt(Arrays.asList(OAuthPrompt.LOGIN, OAuthPrompt.SELECT_ACCOUNT))
        .loginHint("hint@example.com")
        .initiatedEmail("someone@example.com")
        .build();
    LoginOptions loginOptions = LoginOptions.builder()
        .tenantId("T1").ssoAppId("app1").build();
    Map<String, Function<OAuthService, String>> calls = new LinkedHashMap<>();
    calls.put("/v1/auth/oauth/authorize",
        s -> s.start("google", "https://my-app.com/cb", loginOptions, null, startOptions));
    calls.put("/v1/auth/oauth/authorize/signin",
        s -> s.startSignIn("google", "https://my-app.com/cb", loginOptions, null, startOptions));
    calls.put("/v1/auth/oauth/authorize/signup",
        s -> s.startSignUp("google", "https://my-app.com/cb", loginOptions, null, startOptions));
    for (Map.Entry<String, Function<OAuthService, String>> call : calls.entrySet()) {
      CapturedRequest req = captureStart(call.getValue());
      Assertions.assertThat(req.url).isEqualTo(MOCK_URL);
      Assertions.assertThat(req.authorization).isEqualTo("Bearer " + PROJECT_ID);
      Assertions.assertThat(req.uri.getPath()).isEqualTo(call.getKey());
      Assertions.assertThat(req.uri.getRawQuery().split("&")).containsExactlyInAnyOrder("provider=google",
          "redirectURL=https%3A%2F%2Fmy-app.com%2Fcb", "loginHint=hint%40example.com",
          "initiatedEmail=someone%40example.com", "prompt=login", "prompt=select_account");
      Assertions.assertThat(req.body).contains("\"ssoAppId\":\"app1\"", "\"tenantId\":\"T1\"");
    }
  }

  @Test
  void testStartWithEmptyStartOptionsSendsOnlyProvider() {
    CapturedRequest req = captureStart(s -> s.start("google", null, null, null, new OAuthStartOptions()));
    Assertions.assertThat(req.uri.getRawQuery()).isEqualTo("provider=google");
  }

  @Test
  void testUpdateUser() throws Exception {
    OAuthStartOptions startOptions = OAuthStartOptions.builder()
        .prompt(Arrays.asList(OAuthPrompt.CONSENT))
        .loginHint("hint@example.com")
        .initiatedEmail("someone@example.com")
        .build();
    LoginOptions loginOptions = LoginOptions.builder().tenantId("T1").build();
    CapturedRequest req = captureStart(
        s -> s.updateUser("google", "https://my-app.com/cb", "some-refresh-jwt", loginOptions, true, startOptions));
    Assertions.assertThat(req.url).isEqualTo(MOCK_URL);
    Assertions.assertThat(req.authorization).isEqualTo("Bearer " + PROJECT_ID + ":some-refresh-jwt");
    Assertions.assertThat(req.uri.getPath()).isEqualTo("/v1/auth/oauth/authorize/update");
    Assertions.assertThat(req.uri.getRawQuery().split("&")).containsExactlyInAnyOrder("provider=google",
        "redirectUrl=https%3A%2F%2Fmy-app.com%2Fcb", "allowAllMerge=true", "loginHint=hint%40example.com",
        "initiatedEmail=someone%40example.com", "prompt=consent");
    Assertions.assertThat(req.body).contains("\"tenantId\":\"T1\"");
  }

  @Test
  void testUpdateUserDefaults() throws Exception {
    CapturedRequest req = captureStart(s -> s.updateUser("google", null, "some-refresh-jwt", null, false, null));
    Assertions.assertThat(req.uri.getRawQuery()).isEqualTo("provider=google");
    // The spec requires a body, so missing login options send an empty one
    Assertions.assertThat(req.body).startsWith("{\"stepup\":false,\"mfa\":false,\"revokeOtherSessions\":false");
  }

  @Test
  void testUpdateUserWithoutRefreshTokenFails() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertThatThrownBy(() -> oauthService.updateUser("google", null, "", null, false, null))
          .isInstanceOf(ServerCommonException.class).hasMessageContaining("refreshToken");
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  private static class CapturedRequest {
    String url;
    String authorization;
    URI uri;
    String body;
  }

  /** Runs the given call and captures the request it sent. */
  @SuppressWarnings("unchecked")
  private static CapturedRequest captureStart(Function<OAuthService, String> call) {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    OAuthService service = AuthenticationServiceBuilder.buildServices(client).getOauthService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new OAuthResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    CapturedRequest req = new CapturedRequest();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        req.authorization = ((Supplier<String>) inv.getArgument(0)).get();
        return apiProxy;
      });
      req.url = call.apply(service);
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(OAuthResponse.class));
    req.uri = uriCaptor.getValue();
    try {
      // Serialized the way the API proxy does it
      req.body = new ObjectMapper().setSerializationInclusion(Include.NON_NULL)
          .writeValueAsString(bodyCaptor.getValue());
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
    return req;
  }

  @Test
  void testExchangeTokenReturnsResponseFields() throws Exception {
    JWTResponse jwtResponse = parseJWTResponse("{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\","
        + "\"cookieDomain\":\"example.com\",\"cookiePath\":\"/\",\"cookieMaxAge\":100,"
        + "\"cookieExpiration\":1700000000,\"sessionExpiration\":1700000100,\"externalToken\":\"ext\","
        + "\"claims\":{\"k\":\"v\"},\"tenantSSOID\":\"sso1\",\"trustedDeviceJwt\":\"tdj\","
        + "\"nextRefreshSeconds\":60,\"cookieName\":\"DSR\",\"sessionCookieName\":\"DS\","
        + "\"sessionCookieDomain\":\"app.example.com\",\"knownDeviceJwt\":\"kdj\",\"externalPasskey\":true}");

    AuthenticationInfo info = exchangeTokenReturning(jwtResponse);

    Assertions.assertThat(info.getCookieDomain()).isEqualTo("example.com");
    Assertions.assertThat(info.getCookiePath()).isEqualTo("/");
    Assertions.assertThat(info.getCookieMaxAge()).isEqualTo(100);
    Assertions.assertThat(info.getCookieExpiration()).isEqualTo(1700000000);
    Assertions.assertThat(info.getSessionExpiration()).isEqualTo(1700000100);
    Assertions.assertThat(info.getExternalToken()).isEqualTo("ext");
    Assertions.assertThat(info.getClaims()).containsEntry("k", "v");
    Assertions.assertThat(info.getTenantSSOID()).isEqualTo("sso1");
    Assertions.assertThat(info.getTrustedDeviceJwt()).isEqualTo("tdj");
    Assertions.assertThat(info.getNextRefreshSeconds()).isEqualTo(60);
    Assertions.assertThat(info.getCookieName()).isEqualTo("DSR");
    Assertions.assertThat(info.getSessionCookieName()).isEqualTo("DS");
    Assertions.assertThat(info.getSessionCookieDomain()).isEqualTo("app.example.com");
    Assertions.assertThat(info.getKnownDeviceJwt()).isEqualTo("kdj");
    Assertions.assertThat(info.getExternalPasskey()).isTrue();
  }

  @Test
  void testExchangeToken() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(MOCK_JWT_RESPONSE).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY))).when(apiProxy).get(any(),
        eq(SigningKeysResponse.class));

    AuthenticationInfo authenticationInfo;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        authenticationInfo = oauthService.exchangeToken("somecode");
      }
    }

    Assertions.assertThat(authenticationInfo).isNotNull();

    Token sessionToken = authenticationInfo.getToken();
    Assertions.assertThat(sessionToken).isNotNull();
    Assertions.assertThat(sessionToken.getJwt()).isNotBlank();
    Assertions.assertThat(sessionToken.getClaims()).isNotEmpty();
    Assertions.assertThat(sessionToken.getProjectId()).isEqualTo(PROJECT_ID);

    Token refreshToken = authenticationInfo.getRefreshToken();
    Assertions.assertThat(refreshToken).isNotNull();
    Assertions.assertThat(refreshToken.getJwt()).isNotBlank();
    Assertions.assertThat(refreshToken.getClaims()).isNotEmpty();
    Assertions.assertThat(refreshToken.getProjectId()).isEqualTo(PROJECT_ID);

    UserResponse user = authenticationInfo.getUser();
    Assertions.assertThat(user).isNotNull();
    Assertions.assertThat(user.getUserId()).isNotBlank();
    Assertions.assertThat(user.getLoginIds()).isNotEmpty();
  }

  @Test
  void testExchangeTokenWithoutIDPResponse() {
    JWTResponse jwtResponseNoIdp = new JWTResponse(
        "someSessionJwt", "someRefreshJwt", "", "/", 1234567, 1234567890,
        MOCK_JWT_RESPONSE.getUser(), true);

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponseNoIdp).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY))).when(apiProxy).get(any(),
        eq(SigningKeysResponse.class));

    AuthenticationInfo authenticationInfo;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        authenticationInfo = oauthService.exchangeToken("somecode");
      }
    }

    Assertions.assertThat(authenticationInfo).isNotNull();
    Assertions.assertThat(authenticationInfo.getUser()).isNotNull();
    Assertions.assertThat(authenticationInfo.getIdpResponse()).isNull();
  }

  @Test
  void testExchangeTokenWithIDPResponse() {
    IDPResponse idpResponse = new IDPResponse(
        Arrays.asList("users"),
        null,
        mapOf("email_verified", true, "locale", "en-US"));
    JWTResponse jwtResponseWithIdp = new JWTResponse(
        "someSessionJwt", "someRefreshJwt", "", "/", 1234567, 1234567890,
        MOCK_JWT_RESPONSE.getUser(), true, idpResponse);

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponseWithIdp).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY))).when(apiProxy).get(any(),
        eq(SigningKeysResponse.class));

    AuthenticationInfo authenticationInfo;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        authenticationInfo = oauthService.exchangeToken("somecode");
      }
    }

    Assertions.assertThat(authenticationInfo).isNotNull();
    Assertions.assertThat(authenticationInfo.getIdpResponse()).isNotNull();
    Assertions.assertThat(authenticationInfo.getIdpResponse().getIdpGroups())
        .isEqualTo(Arrays.asList("users"));
    Assertions.assertThat(authenticationInfo.getIdpResponse().getIdpSAMLAttributes()).isNull();
    Assertions.assertThat(authenticationInfo.getIdpResponse().getIdpOIDCClaims())
        .containsEntry("email_verified", true)
        .containsEntry("locale", "en-US");
  }

  // An authentication-only login: the exchange returns the user without a session instead of throwing
  @Test
  void testExchangeTokenAuthenticationOnlyWithoutSession() throws Exception {
    // The backend's JSON for such a login: empty JWTs, the user, and ssoAuthenticationOnly
    JWTResponse jwtResponse = parseJWTResponse("{\"sessionJwt\":\"\",\"refreshJwt\":\"\","
        + "\"user\":{\"userId\":\"U-auth-only\",\"loginIds\":[\"someone@example.com\"]},"
        + "\"firstSeen\":false,\"ssoAuthenticationOnly\":true}");

    AuthenticationInfo authenticationInfo = exchangeTokenReturning(jwtResponse);

    // No tokens, but the user and the flag reach the caller
    Assertions.assertThat(authenticationInfo).isNotNull();
    Assertions.assertThat(authenticationInfo.getToken()).isNull();
    Assertions.assertThat(authenticationInfo.getRefreshToken()).isNull();
    Assertions.assertThat(authenticationInfo.getUser().getUserId()).isEqualTo("U-auth-only");
    Assertions.assertThat(authenticationInfo.getSsoAuthenticationOnly()).isTrue();
  }

  // Without the authentication-only flag, a missing session is still an error, as before
  @Test
  void testExchangeTokenWithoutSessionThrows() throws Exception {
    JWTResponse jwtResponse = parseJWTResponse("{\"sessionJwt\":\"\",\"refreshJwt\":\"\"}");

    assertThrows(ClientFunctionalException.class, () -> exchangeTokenReturning(jwtResponse));
  }

  private AuthenticationInfo exchangeTokenReturning(JWTResponse jwtResponse) {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        return oauthService.exchangeToken("somecode");
      }
    }
  }

  // Deserialized the way the API proxy does it
  private static JWTResponse parseJWTResponse(String json) throws Exception {
    return new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .readValue(json, JWTResponse.class);
  }

  void testExampleRequireBrowser() throws Exception {
    System.out.println(oauthService.start(OAUTH_PROVIDER_GOOGLE, "https://localhost/kuku", null));
    String encodedCode = "";
    String code = URLDecoder.decode(encodedCode, "UTF-8");
    AuthenticationInfo authInfo = oauthService.exchangeToken(code);
    UserResponse user = authInfo.getUser();
    assertNotNull(user);
  }

}
