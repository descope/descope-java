package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_JWT_RESPONSE;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_URL;
import static com.descope.sdk.TestUtils.PROJECT_ID;
import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.descope.enums.SAMLPrompt;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.IDPResponse;
import com.descope.model.auth.SAMLResponse;
import com.descope.model.client.Client;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.user.response.UserFamily;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.SAMLService;
import com.descope.utils.JwtUtils;
import com.descope.utils.UriUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class SamlLinkServiceImplTest {

  private SAMLService samlService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.samlService = AuthenticationServiceBuilder.buildServices(client).getSamlService();
  }

  @Test
  void testStart() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new SAMLResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
          () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String start = samlService.start("tenant", "returnurl", new LoginOptions());
      Assertions.assertThat(start).isNotBlank().contains(MOCK_URL);
    }
  }

  @Test
  void testExchangeToken() {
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
        authenticationInfo = samlService.exchangeToken("somecode");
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
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
        .when(apiProxy).get(any(), eq(SigningKeysResponse.class));

    AuthenticationInfo authenticationInfo;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
          () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        authenticationInfo = samlService.exchangeToken("somecode");
      }
    }

    Assertions.assertThat(authenticationInfo).isNotNull();
    Assertions.assertThat(authenticationInfo.getUser()).isNotNull();
    Assertions.assertThat(authenticationInfo.getIdpResponse()).isNull();
  }

  @Test
  void testExchangeTokenWithIDPResponse() {
    IDPResponse idpResponse = new IDPResponse(
        Arrays.asList("engineering", "devops"),
        mapOf("department", "engineering", "title", "Staff Engineer"),
        null);
    JWTResponse jwtResponseWithIdp = new JWTResponse(
        "someSessionJwt", "someRefreshJwt", "", "/", 1234567, 1234567890,
        MOCK_JWT_RESPONSE.getUser(), true, idpResponse);

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponseWithIdp).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
        .when(apiProxy).get(any(), eq(SigningKeysResponse.class));

    AuthenticationInfo authenticationInfo;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
          () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        authenticationInfo = samlService.exchangeToken("somecode");
      }
    }

    Assertions.assertThat(authenticationInfo).isNotNull();
    Assertions.assertThat(authenticationInfo.getIdpResponse()).isNotNull();
    Assertions.assertThat(authenticationInfo.getIdpResponse().getIdpGroups())
        .isEqualTo(Arrays.asList("engineering", "devops"));
    Assertions.assertThat(authenticationInfo.getIdpResponse().getIdpSAMLAttributes())
        .containsEntry("department", "engineering")
        .containsEntry("title", "Staff Engineer");
    Assertions.assertThat(authenticationInfo.getIdpResponse().getIdpOIDCClaims()).isNull();
  }

  // SAML shares the code exchange: an authentication-only login returns without a session
  @Test
  void testExchangeTokenAuthenticationOnlyWithoutSession() {
    // No session or refresh JWT, a user, and flagged ssoAuthenticationOnly (last argument)
    JWTResponse jwtResponse = new JWTResponse("", "", null, null, null, null,
        MOCK_JWT_RESPONSE.getUser(), false, null, true);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());

    AuthenticationInfo authenticationInfo;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
          () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authenticationInfo = samlService.exchangeToken("somecode");
    }

    // No tokens, but the user and the flag reach the caller
    Assertions.assertThat(authenticationInfo.getToken()).isNull();
    Assertions.assertThat(authenticationInfo.getRefreshToken()).isNull();
    Assertions.assertThat(authenticationInfo.getUser()).isNotNull();
    Assertions.assertThat(authenticationInfo.getSsoAuthenticationOnly()).isTrue();
  }

  @Test
  @SuppressWarnings("unchecked")
  void testStartWithOptions() throws Exception {
    LoginOptions options = LoginOptions.builder().ssoAppId("app1").tenantId("t1")
        .pkceChallenge("chal".getBytes(StandardCharsets.UTF_8)).build();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new SAMLResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      String url = samlService.start("tenant", "https://ret.com", options,
          Arrays.asList(SAMLPrompt.LOGIN, SAMLPrompt.of("custom value")), true, "hint@x.com", "init@x.com");
      Assertions.assertThat(url).isEqualTo(MOCK_URL);
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(SAMLResponse.class));
    Assertions.assertThat(uri.getValue().getPath()).isEqualTo("/v1/auth/saml/authorize");
    Assertions.assertThat(UriUtils.splitQuery(uri.getValue().toURL()))
        .containsEntry("tenant", Arrays.asList("tenant"))
        .containsEntry("redirectURL", Arrays.asList("https://ret.com"))
        .containsEntry("prompt", Arrays.asList("login", "custom value"))
        .containsEntry("forceAuthn", Arrays.asList("true"))
        .containsEntry("loginHint", Arrays.asList("hint@x.com"))
        .containsEntry("initiatedEmail", Arrays.asList("init@x.com"));
    Assertions.assertThat(authHeader.get()).isEqualTo("Bearer " + PROJECT_ID);
    String json = new ObjectMapper().setSerializationInclusion(Include.NON_NULL).writeValueAsString(body.getValue());
    Assertions.assertThat(json).contains("\"ssoAppId\":\"app1\"").contains("\"tenantId\":\"t1\"")
        .contains("\"pkceChallenge\":\"Y2hhbA==\"");
  }

  @Test
  void testStartWithOptionsOmitsUnset() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new SAMLResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      samlService.start("tenant", null, null, null, false, null, null);
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    verify(apiProxy).post(uri.capture(), any(), eq(SAMLResponse.class));
    Assertions.assertThat(uri.getValue().getRawQuery()).isEqualTo("tenant=tenant");
  }

  @Test
  @SuppressWarnings("unchecked")
  void testStartWithOptionsStepUpSendsRefreshJwt() {
    LoginOptions options = LoginOptions.builder().stepup(true).jwt("some-refresh-jwt").build();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new SAMLResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      samlService.start("tenant", null, options, null, false, null, null);
    }
    Assertions.assertThat(authHeader.get()).isEqualTo("Bearer " + PROJECT_ID + ":some-refresh-jwt");
  }

  @Test
  void testStartWithOptionsStepUpWithoutRefreshJwtFails() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertThatThrownBy(() -> samlService.start("tenant", null, LoginOptions.builder().mfa(true).build(), null,
          false, null, null)).isInstanceOf(ServerCommonException.class).hasMessageContaining("refreshToken");
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  @Test
  void testExchangeTokenReadsNewFields() throws Exception {
    String json = "{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"sessionExpiration\":10,\"externalToken\":\"ext\","
        + "\"claims\":{\"a\":\"b\"},\"tenantSSOID\":\"sso1\",\"trustedDeviceJwt\":\"tdj\",\"nextRefreshSeconds\":20,"
        + "\"cookieName\":\"cn\",\"sessionCookieName\":\"scn\",\"sessionCookieDomain\":\"scd\","
        + "\"knownDeviceJwt\":\"kdj\",\"externalPasskey\":true,\"unknownField\":1,"
        + "\"user\":{\"userId\":\"u1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,\"SCIM\":true,"
        + "\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":30,\"recoveryEmail\":\"re\","
        + "\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"rp\",\"verifiedRecoveryPhone\":true,"
        + "\"modifiedTime\":40,\"roleIds\":[\"r1\"],\"recoveryCodes\":true,\"dependent\":true,"
        + "\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"rn\"],\"permissions\":[\"fp\"],"
        + "\"familyScopedAttributes\":{\"k\":\"v\"}}],\"scimTenantId\":\"st\",\"samlTenantId\":\"sat\","
        + "\"oidcTenantId\":\"ot\",\"consentTenantId\":\"ct\",\"lastLoginTime\":50},"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"}}";
    JWTResponse jwtResponse = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false).readValue(json, JWTResponse.class);
    Assertions.assertThat(jwtResponse.getSessionExpiration()).isEqualTo(10);
    Assertions.assertThat(jwtResponse.getExternalToken()).isEqualTo("ext");
    Assertions.assertThat(jwtResponse.getClaims()).containsEntry("a", "b");
    Assertions.assertThat(jwtResponse.getTrustedDeviceJwt()).isEqualTo("tdj");
    Assertions.assertThat(jwtResponse.getNextRefreshSeconds()).isEqualTo(20);
    Assertions.assertThat(jwtResponse.getCookieName()).isEqualTo("cn");
    Assertions.assertThat(jwtResponse.getSessionCookieName()).isEqualTo("scn");
    Assertions.assertThat(jwtResponse.getSessionCookieDomain()).isEqualTo("scd");
    Assertions.assertThat(jwtResponse.getKnownDeviceJwt()).isEqualTo("kdj");
    Assertions.assertThat(jwtResponse.getExternalPasskey()).isTrue();

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        info = samlService.exchangeToken("somecode");
      }
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    verify(apiProxy).post(uri.capture(), any(), eq(JWTResponse.class));
    Assertions.assertThat(uri.getValue().getPath()).isEqualTo("/v1/auth/saml/exchange");
    Assertions.assertThat(info.getTenantSSOID()).isEqualTo("sso1");

    UserResponse user = info.getUser();
    Assertions.assertThat(user.getExternalIds()).containsExactly("e1");
    Assertions.assertThat(user.getWebauthn()).isTrue();
    Assertions.assertThat(user.getPassword()).isTrue();
    Assertions.assertThat(user.getSCIM()).isTrue();
    Assertions.assertThat(user.getPush()).isTrue();
    Assertions.assertThat(user.getPermissions()).containsExactly("p1");
    Assertions.assertThat(user.getOIDC()).isTrue();
    Assertions.assertThat(user.getConsentExpiration()).isEqualTo(30L);
    Assertions.assertThat(user.getRecoveryEmail()).isEqualTo("re");
    Assertions.assertThat(user.getVerifiedRecoveryEmail()).isTrue();
    Assertions.assertThat(user.getRecoveryPhone()).isEqualTo("rp");
    Assertions.assertThat(user.getVerifiedRecoveryPhone()).isTrue();
    Assertions.assertThat(user.getModifiedTime()).isEqualTo(40L);
    Assertions.assertThat(user.getRoleIds()).containsExactly("r1");
    Assertions.assertThat(user.getRecoveryCodes()).isTrue();
    Assertions.assertThat(user.getDependent()).isTrue();
    Assertions.assertThat(user.getUserFamilies()).hasSize(1);
    UserFamily family = user.getUserFamilies().get(0);
    Assertions.assertThat(family.getFamilyId()).isEqualTo("f1");
    Assertions.assertThat(family.getRoleNames()).containsExactly("rn");
    Assertions.assertThat(family.getPermissions()).containsExactly("fp");
    Assertions.assertThat(family.getFamilyScopedAttributes()).containsEntry("k", "v");
    Assertions.assertThat(user.getScimTenantId()).isEqualTo("st");
    Assertions.assertThat(user.getSamlTenantId()).isEqualTo("sat");
    Assertions.assertThat(user.getOidcTenantId()).isEqualTo("ot");
    Assertions.assertThat(user.getConsentTenantId()).isEqualTo("ct");
    Assertions.assertThat(user.getLastLoginTime()).isEqualTo(50L);

    IDPResponse idp = info.getIdpResponse();
    Assertions.assertThat(idp.getSamlResponse()).isEqualTo("sr");
    Assertions.assertThat(idp.getSamlGeneratedUser()).isEqualTo("sgu");
    Assertions.assertThat(idp.getSamlGeneratedRoles()).isEqualTo("sgr");
    Assertions.assertThat(idp.getOidcResponse()).isEqualTo("or");
    Assertions.assertThat(idp.getOidcGeneratedUser()).isEqualTo("ogu");
    Assertions.assertThat(idp.getOidcGeneratedRoles()).isEqualTo("ogr");
  }

  @Test
  void testSAMLPromptOf() {
    Assertions.assertThat(SAMLPrompt.of("")).isNull();
    Assertions.assertThat(SAMLPrompt.of(null)).isNull();
    Assertions.assertThat(SAMLPrompt.of("login")).isEqualTo(SAMLPrompt.LOGIN);
    Assertions.assertThat(SAMLPrompt.of("future").getValue()).isEqualTo("future");
  }
}
