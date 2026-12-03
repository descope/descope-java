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
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.user.response.UserFamily;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.OAuthService;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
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

  @Test
  void testStartWithPromptLoginHintAndInitiatedEmail() {
    LoginOptions options = LoginOptions.builder().tenantId("t1").ssoAppId("app1").pkceChallenge(
        "abc".getBytes(StandardCharsets.UTF_8)).build();
    List<OAuthPrompt> prompt = Arrays.asList(OAuthPrompt.LOGIN, OAuthPrompt.of(""), OAuthPrompt.CONSENT);
    for (Function<OAuthService, String> call : Arrays.<Function<OAuthService, String>>asList(
        s -> s.start("google", "https://r", options, null, prompt, "a@b.com", "c@d.com"),
        s -> s.startSignIn("google", "https://r", options, null, prompt, "a@b.com", "c@d.com"),
        s -> s.startSignUp("google", "https://r", options, null, prompt, "a@b.com", "c@d.com"))) {
      ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
      ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
      ApiProxy apiProxy = mock(ApiProxy.class);
      doReturn(new OAuthResponse(MOCK_URL)).when(apiProxy).post(uri.capture(), body.capture(), any());
      try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
        mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
        Assertions.assertThat(call.apply(oauthService)).isEqualTo(MOCK_URL);
      }
      Assertions.assertThat(uri.getValue().getPath()).startsWith("/v1/auth/oauth/authorize");
      Assertions.assertThat(uri.getValue().getRawQuery().split("&")).containsExactlyInAnyOrder(
          "provider=google", "redirectURL=https%3A%2F%2Fr", "loginHint=a%40b.com", "initiatedEmail=c%40d.com",
          "prompt=login", "prompt=consent");
      Assertions.assertThat(body.getValue()).isSameAs(options);
    }
  }

  @Test
  void testStartWithoutNewParamsSendsNone() {
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new OAuthResponse(MOCK_URL)).when(apiProxy).post(uri.capture(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      oauthService.start("google", null, new LoginOptions(), null, null, null, null);
    }
    Assertions.assertThat(uri.getValue().getRawQuery()).isEqualTo("provider=google");
  }

  @Test
  void testUpdateUser() {
    String refreshJwt = "some-refresh-jwt";
    LoginOptions options = LoginOptions.builder().tenantId("t1").build();
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new OAuthResponse(MOCK_URL)).when(apiProxy).post(uri.capture(), body.capture(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String url = oauthService.updateUser("google", "https://r", refreshJwt, true, options,
          Arrays.asList(OAuthPrompt.SELECT_ACCOUNT), "a@b.com", "c@d.com");
      Assertions.assertThat(url).isEqualTo(MOCK_URL);
    }
    Assertions.assertThat(uri.getValue().getPath()).isEqualTo("/v1/auth/oauth/authorize/update");
    Assertions.assertThat(uri.getValue().getRawQuery().split("&")).containsExactlyInAnyOrder(
        "provider=google", "redirectUrl=https%3A%2F%2Fr", "allowAllMerge=true", "loginHint=a%40b.com",
        "initiatedEmail=c%40d.com", "prompt=select_account");
    Assertions.assertThat(body.getValue()).isSameAs(options);

    String expected = "Bearer " + PROJECT_ID + ":" + refreshJwt;
    Assertions.assertThat(startAuthHeader(null, s -> s.updateUser("google", null, refreshJwt, false, options)))
        .isEqualTo(expected);
    Assertions.assertThat(startAuthHeader("some-auth-management-key",
        s -> s.updateUser("google", null, refreshJwt, false, options)))
        .isEqualTo(expected + ":some-auth-management-key");
  }

  @Test
  void testUpdateUserWithoutAllowAllMerge() {
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new OAuthResponse(MOCK_URL)).when(apiProxy).post(uri.capture(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      oauthService.updateUser("google", null, "some-refresh-jwt", false, new LoginOptions());
    }
    Assertions.assertThat(uri.getValue().getRawQuery()).isEqualTo("provider=google");
  }

  @Test
  void testUpdateUserWithoutRefreshTokenFails() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertThatThrownBy(() -> oauthService.updateUser("google", null, "", false, new LoginOptions()))
          .isInstanceOf(ServerCommonException.class).hasMessageContaining("refreshToken");
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  @Test
  void testExchangeTokenReadsNewFields() throws Exception {
    JWTResponse jwtResponse = parseJWTResponse("{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\","
        + "\"sessionExpiration\":10,\"externalToken\":\"et\",\"claims\":{\"k\":\"v\"},\"tenantSSOID\":\"sso1\","
        + "\"trustedDeviceJwt\":\"td\",\"nextRefreshSeconds\":20,\"cookieName\":\"cn\","
        + "\"sessionCookieName\":\"scn\",\"sessionCookieDomain\":\"scd\",\"knownDeviceJwt\":\"kd\","
        + "\"externalPasskey\":true,\"unknownField\":1,"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"},"
        + "\"user\":{\"userId\":\"u1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,"
        + "\"SCIM\":true,\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":30,"
        + "\"recoveryEmail\":\"re\",\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"rp\","
        + "\"verifiedRecoveryPhone\":true,\"modifiedTime\":40,\"roleIds\":[\"r1\"],\"recoveryCodes\":true,"
        + "\"dependent\":true,\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"rn\"],"
        + "\"permissions\":[\"fp\"],\"familyScopedAttributes\":{\"a\":\"b\"}}],\"scimTenantId\":\"st\","
        + "\"samlTenantId\":\"sat\",\"oidcTenantId\":\"ot\",\"consentTenantId\":\"ct\",\"lastLoginTime\":50}}");

    AuthenticationInfo info = exchangeTokenReturning(jwtResponse);

    Assertions.assertThat(info.getSessionExpiration()).isEqualTo(10);
    Assertions.assertThat(info.getExternalToken()).isEqualTo("et");
    Assertions.assertThat(info.getClaims()).containsEntry("k", "v");
    Assertions.assertThat(info.getTenantSSOID()).isEqualTo("sso1");
    Assertions.assertThat(info.getTrustedDeviceJwt()).isEqualTo("td");
    Assertions.assertThat(info.getNextRefreshSeconds()).isEqualTo(20);
    Assertions.assertThat(info.getCookieName()).isEqualTo("cn");
    Assertions.assertThat(info.getSessionCookieName()).isEqualTo("scn");
    Assertions.assertThat(info.getSessionCookieDomain()).isEqualTo("scd");
    Assertions.assertThat(info.getKnownDeviceJwt()).isEqualTo("kd");
    Assertions.assertThat(info.getExternalPasskey()).isTrue();
    IDPResponse idp = info.getIdpResponse();
    Assertions.assertThat(Arrays.asList(idp.getSamlResponse(), idp.getSamlGeneratedUser(),
        idp.getSamlGeneratedRoles(), idp.getOidcResponse(), idp.getOidcGeneratedUser(), idp.getOidcGeneratedRoles()))
        .containsExactly("sr", "sgu", "sgr", "or", "ogu", "ogr");
    UserResponse user = info.getUser();
    Assertions.assertThat(user.getExternalIds()).containsExactly("e1");
    Assertions.assertThat(Arrays.asList(user.getWebauthn(), user.getPassword(), user.getSCIM(), user.getPush(),
        user.getOIDC(), user.getVerifiedRecoveryEmail(), user.getVerifiedRecoveryPhone(), user.getRecoveryCodes(),
        user.getDependent())).containsOnly(true);
    Assertions.assertThat(user.getPermissions()).containsExactly("p1");
    Assertions.assertThat(user.getConsentExpiration()).isEqualTo(30L);
    Assertions.assertThat(user.getRecoveryEmail()).isEqualTo("re");
    Assertions.assertThat(user.getRecoveryPhone()).isEqualTo("rp");
    Assertions.assertThat(user.getModifiedTime()).isEqualTo(40L);
    Assertions.assertThat(user.getRoleIds()).containsExactly("r1");
    UserFamily family = user.getUserFamilies().get(0);
    Assertions.assertThat(family.getFamilyId()).isEqualTo("f1");
    Assertions.assertThat(family.getRoleNames()).containsExactly("rn");
    Assertions.assertThat(family.getPermissions()).containsExactly("fp");
    Assertions.assertThat(family.getFamilyScopedAttributes()).containsEntry("a", "b");
    Assertions.assertThat(Arrays.asList(user.getScimTenantId(), user.getSamlTenantId(), user.getOidcTenantId(),
        user.getConsentTenantId())).containsExactly("st", "sat", "ot", "ct");
    Assertions.assertThat(user.getLastLoginTime()).isEqualTo(50L);
  }

  @Test
  void testExchangeTokenWithNullObjects() throws Exception {
    AuthenticationInfo info = exchangeTokenReturning(parseJWTResponse(
        "{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"user\":null,\"idpResponse\":null,\"claims\":null}"));
    Assertions.assertThat(info.getUser()).isNull();
    Assertions.assertThat(info.getIdpResponse()).isNull();
    Assertions.assertThat(info.getClaims()).isNull();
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
