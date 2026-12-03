package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.ClientFunctionalException;
import com.descope.exception.ErrorCode;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AccessKeyLoginOptions;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.AuthenticationServices;
import com.descope.model.auth.IDPResponse;
import com.descope.model.auth.RefreshSessionRequest;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.mgmt.AccessKeyResponse;
import com.descope.model.mgmt.ManagementServices;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.MyTenant;
import com.descope.model.user.response.MyTenantsResponse;
import com.descope.model.user.response.OTPTestUserResponse;
import com.descope.model.user.response.UserFamily;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.AuthenticationService;
import com.descope.sdk.auth.OTPService;
import com.descope.sdk.mgmt.AccessKeyService;
import com.descope.sdk.mgmt.RolesService;
import com.descope.sdk.mgmt.TenantService;
import com.descope.sdk.mgmt.UserService;
import com.descope.sdk.mgmt.impl.ManagementServiceBuilder;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class AuthenticationServiceImplTest {

  private AuthenticationService authenticationService;
  private UserService userService;
  private OTPService otpService;
  private RolesService roleService;
  private TenantService tenantService;
  private AccessKeyService accessKeyService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    AuthenticationServices authService = AuthenticationServiceBuilder.buildServices(client);
    this.authenticationService = authService.getAuthService();
    this.otpService = authService.getOtpService();
    ManagementServices mgmtServices = ManagementServiceBuilder.buildServices(client);
    this.userService = mgmtServices.getUserService();
    this.roleService = mgmtServices.getRolesService();
    this.tenantService = mgmtServices.getTenantService();
    this.accessKeyService = mgmtServices.getAccessKeyService();
  }

  @Test
  void testPermissionsAndRoles() {
    assertTrue(authenticationService.validatePermissions(MOCK_TOKEN, "someTenant", Arrays.asList("tp1", "tp2")));
    assertFalse(authenticationService.validatePermissions(MOCK_TOKEN, "someTenant", Arrays.asList("tp2", "tp3")));
    assertTrue(authenticationService.validatePermissions(MOCK_TOKEN, Arrays.asList("p1", "p2")));
    assertFalse(authenticationService.validatePermissions(MOCK_TOKEN, Arrays.asList("p2", "p3")));
    assertTrue(authenticationService.validateRoles(MOCK_TOKEN, "someTenant", Arrays.asList("tr1", "tr2")));
    assertFalse(authenticationService.validateRoles(MOCK_TOKEN, "someTenant", Arrays.asList("tr2", "tr3")));
    assertTrue(authenticationService.validateRoles(MOCK_TOKEN, Arrays.asList("r1", "r2")));
    assertFalse(authenticationService.validateRoles(MOCK_TOKEN, Arrays.asList("r2", "r3")));
  }

  @Test
  void testGetMatchedPermissionsAndRoles() {
    assertEquals(Arrays.asList("tp1", "tp2"),
        authenticationService.getMatchedPermissions(MOCK_TOKEN, "someTenant", Arrays.asList("tp1", "tp2")));
    assertEquals(Arrays.asList(),
        authenticationService.getMatchedPermissions(MOCK_TOKEN, "someTenant", null));
    assertEquals(Arrays.asList("tp1", "tp2"),
        authenticationService.getMatchedPermissions(MOCK_TOKEN, "someTenant", Arrays.asList("tp1", "tp2", "tp3")));
    assertEquals(Arrays.asList("p1", "p2"),
        authenticationService.getMatchedPermissions(MOCK_TOKEN, Arrays.asList("p1", "p2")));
    assertEquals(Arrays.asList(),
        authenticationService.getMatchedPermissions(MOCK_TOKEN, null));
    assertEquals(Arrays.asList("p1", "p2"),
        authenticationService.getMatchedPermissions(MOCK_TOKEN, Arrays.asList("p1", "p2", "p3")));
  }

  // Only the code exchange may return without a session; refresh must still reject a missing one
  @Test
  void testRefreshAuthenticationOnlyWithoutSessionThrows() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    // A response with no session or refresh JWT, flagged ssoAuthenticationOnly (last argument)
    doReturn(new JWTResponse("", "", null, null, null, null, null, null, null, true))
        .when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      // The refresh token passes validation, so only the missing session can fail
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      ClientFunctionalException thrown = assertThrows(ClientFunctionalException.class,
          () -> authenticationService.refreshSessionWithToken("someRefreshJwt"));
      // The session check's error, despite the authentication-only flag
      assertEquals(ErrorCode.INVALID_TOKEN, thrown.getCode());
      assertEquals("Invalid Token", thrown.getMessage());
    }
  }

  @Test
  void testRefreshAuthenticationInfoCopiesResponseFields() {
    JWTResponse response = new JWTResponse();
    response.setSessionJwt("someSessionJwt");
    response.setRefreshJwt("someRefreshJwt");
    response.setSessionExpiration(100);
    response.setExternalToken("ext");
    response.setClaims(mapOf("k", "v"));
    response.setTenantSSOID("t1");
    response.setTrustedDeviceJwt("tdj");
    response.setNextRefreshSeconds(30);
    response.setCookieName("DSR");
    response.setSessionCookieName("DS");
    response.setSessionCookieDomain("example.com");
    response.setKnownDeviceJwt("kdj");
    response.setExternalPasskey(true);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      AuthenticationInfo info = authenticationService.refreshSessionWithTokenAuthenticationInfo("someRefreshJwt");
      assertEquals(100, info.getSessionExpiration());
      assertEquals("ext", info.getExternalToken());
      assertEquals(mapOf("k", "v"), info.getClaims());
      assertEquals("t1", info.getTenantSSOID());
      assertEquals("tdj", info.getTrustedDeviceJwt());
      assertEquals(30, info.getNextRefreshSeconds());
      assertEquals("DSR", info.getCookieName());
      assertEquals("DS", info.getSessionCookieName());
      assertEquals("example.com", info.getSessionCookieDomain());
      assertEquals("kdj", info.getKnownDeviceJwt());
      assertEquals(true, info.getExternalPasskey());
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void testRefreshSessionWithExternalToken() throws Exception {
    String json = "{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"sessionExpiration\":100,\"externalToken\":\"et\","
        + "\"claims\":{\"a\":\"b\"},\"tenantSSOID\":\"t1\",\"trustedDeviceJwt\":\"td\",\"nextRefreshSeconds\":30,"
        + "\"cookieName\":\"cn\",\"sessionCookieName\":\"scn\",\"sessionCookieDomain\":\"scd\","
        + "\"knownDeviceJwt\":\"kd\",\"externalPasskey\":true,"
        + "\"user\":{\"userId\":\"u1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,\"SCIM\":true,"
        + "\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":5,\"recoveryEmail\":\"re\","
        + "\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"rp\",\"verifiedRecoveryPhone\":true,"
        + "\"modifiedTime\":\"7\",\"roleIds\":[\"ri\"],\"recoveryCodes\":true,\"dependent\":true,"
        + "\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"rn\"],\"permissions\":[\"fp\"],"
        + "\"familyScopedAttributes\":{\"k\":\"v\"}}],\"scimTenantId\":\"st\",\"samlTenantId\":\"sa\","
        + "\"oidcTenantId\":\"ot\",\"consentTenantId\":\"ct\",\"lastLoginTime\":9},"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"}}";
    JWTResponse response = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .readValue(json, JWTResponse.class);
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId("P123")
        .authManagementKey("someAuthMgmtKey")
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    AuthenticationService service = AuthenticationServiceBuilder.buildServices(client).getAuthService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      info = service.refreshSessionWithTokenAuthenticationInfo("someRefreshJwt", "someExternalToken");
    }
    assertEquals("Bearer P123:someRefreshJwt:someAuthMgmtKey", header.get());
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(JWTResponse.class));
    assertEquals("/v1/auth/refresh", uri.getValue().getPath());
    assertEquals(new RefreshSessionRequest("someExternalToken"), body.getValue());

    assertEquals(100, info.getSessionExpiration());
    assertEquals("et", info.getExternalToken());
    assertEquals(mapOf("a", "b"), info.getClaims());
    assertEquals("t1", info.getTenantSSOID());
    assertEquals("td", info.getTrustedDeviceJwt());
    assertEquals(30, info.getNextRefreshSeconds());
    assertEquals("cn", info.getCookieName());
    assertEquals("scn", info.getSessionCookieName());
    assertEquals("scd", info.getSessionCookieDomain());
    assertEquals("kd", info.getKnownDeviceJwt());
    assertTrue(info.getExternalPasskey());
    UserResponse user = info.getUser();
    assertEquals(Arrays.asList("e1"), user.getExternalIds());
    assertTrue(user.getWebauthn());
    assertTrue(user.getPassword());
    assertTrue(user.getSCIM());
    assertTrue(user.getPush());
    assertEquals(Arrays.asList("p1"), user.getPermissions());
    assertTrue(user.getOIDC());
    assertEquals(5, user.getConsentExpiration());
    assertEquals("re", user.getRecoveryEmail());
    assertTrue(user.getVerifiedRecoveryEmail());
    assertEquals("rp", user.getRecoveryPhone());
    assertTrue(user.getVerifiedRecoveryPhone());
    assertEquals(7L, user.getModifiedTime());
    assertEquals(Arrays.asList("ri"), user.getRoleIds());
    assertTrue(user.getRecoveryCodes());
    assertTrue(user.getDependent());
    assertEquals("f1", user.getUserFamilies().get(0).getFamilyId());
    assertEquals(Arrays.asList("rn"), user.getUserFamilies().get(0).getRoleNames());
    assertEquals(Arrays.asList("fp"), user.getUserFamilies().get(0).getPermissions());
    assertEquals(mapOf("k", "v"), user.getUserFamilies().get(0).getFamilyScopedAttributes());
    assertEquals("st", user.getScimTenantId());
    assertEquals("sa", user.getSamlTenantId());
    assertEquals("ot", user.getOidcTenantId());
    assertEquals("ct", user.getConsentTenantId());
    assertEquals(9L, user.getLastLoginTime());
    IDPResponse idp = info.getIdpResponse();
    assertEquals("sr", idp.getSamlResponse());
    assertEquals("sgu", idp.getSamlGeneratedUser());
    assertEquals("sgr", idp.getSamlGeneratedRoles());
    assertEquals("or", idp.getOidcResponse());
    assertEquals("ogu", idp.getOidcGeneratedUser());
    assertEquals("ogr", idp.getOidcGeneratedRoles());
  }

  @Test
  void testRefreshSessionWithoutExternalTokenSendsNoBody() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new JWTResponse("s", "r", null, null, null, null, null, null)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      authenticationService.refreshSessionWithTokenAuthenticationInfo("someRefreshJwt");
      authenticationService.refreshSessionWithTokenAuthenticationInfo("someRefreshJwt", "");
    }
    verify(apiProxy, times(2)).post(any(), isNull(), eq(JWTResponse.class));
  }

  @Test
  void testRefreshSessionWithExternalTokenMissingRefreshToken() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ServerCommonException thrown = assertThrows(ServerCommonException.class,
          () -> authenticationService.refreshSessionWithTokenAuthenticationInfo("", "someExternalToken"));
      assertTrue(thrown.getMessage().contains("refresh token"));
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void testSelectTenant() throws Exception {
    String json = "{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"cookieDomain\":\"d\",\"cookiePath\":\"/\","
        + "\"cookieMaxAge\":1,\"cookieExpiration\":2,\"firstSeen\":true,\"ssoAuthenticationOnly\":false,"
        + "\"sessionExpiration\":3,\"externalToken\":\"et\",\"claims\":{\"c\":\"v\"},\"tenantSSOID\":\"sso\","
        + "\"trustedDeviceJwt\":\"tdj\",\"nextRefreshSeconds\":4,\"cookieName\":\"cn\","
        + "\"sessionCookieName\":\"scn\",\"sessionCookieDomain\":\"scd\",\"knownDeviceJwt\":\"kdj\","
        + "\"externalPasskey\":true,\"unknownField\":1,"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"},"
        + "\"user\":{\"userId\":\"u1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,\"SCIM\":true,"
        + "\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":5,\"recoveryEmail\":\"re\","
        + "\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"rp\",\"verifiedRecoveryPhone\":true,"
        + "\"modifiedTime\":6,\"roleIds\":[\"r1\"],\"recoveryCodes\":true,\"dependent\":true,"
        + "\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"fr\"],\"permissions\":[\"fp\"],"
        + "\"familyScopedAttributes\":{\"a\":\"b\"}}],\"scimTenantId\":\"st\",\"samlTenantId\":\"sat\","
        + "\"oidcTenantId\":\"ot\",\"consentTenantId\":\"ct\",\"lastLoginTime\":7}}";
    JWTResponse jwtResponse = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .readValue(json, JWTResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      info = authenticationService.selectTenant("t1", "someRefreshJwt");
    }

    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(JWTResponse.class));
    assertEquals("/v1/auth/tenant/select", uri.getValue().getPath());
    assertEquals(mapOf("tenant", "t1"), body.getValue());
    assertThat(authHeader.get()).endsWith(":someRefreshJwt");

    assertEquals(MOCK_TOKEN, info.getToken());
    assertEquals(MOCK_TOKEN, info.getRefreshToken());
    assertTrue(info.getFirstSeen());
    assertFalse(info.getSsoAuthenticationOnly());
    assertEquals(3, info.getSessionExpiration());
    assertEquals("et", info.getExternalToken());
    assertEquals(mapOf("c", "v"), info.getClaims());
    assertEquals("sso", info.getTenantSSOID());
    assertEquals("tdj", info.getTrustedDeviceJwt());
    assertEquals(4, info.getNextRefreshSeconds());
    assertEquals("cn", info.getCookieName());
    assertEquals("scn", info.getSessionCookieName());
    assertEquals("scd", info.getSessionCookieDomain());
    assertEquals("kdj", info.getKnownDeviceJwt());
    assertTrue(info.getExternalPasskey());

    IDPResponse idp = info.getIdpResponse();
    assertEquals("sr", idp.getSamlResponse());
    assertEquals("sgu", idp.getSamlGeneratedUser());
    assertEquals("sgr", idp.getSamlGeneratedRoles());
    assertEquals("or", idp.getOidcResponse());
    assertEquals("ogu", idp.getOidcGeneratedUser());
    assertEquals("ogr", idp.getOidcGeneratedRoles());

    UserResponse user = info.getUser();
    assertEquals("u1", user.getUserId());
    assertEquals(Arrays.asList("e1"), user.getExternalIds());
    assertTrue(user.getWebauthn());
    assertTrue(user.getPassword());
    assertTrue(user.getSCIM());
    assertTrue(user.getPush());
    assertEquals(Arrays.asList("p1"), user.getPermissions());
    assertTrue(user.getOIDC());
    assertEquals(5L, user.getConsentExpiration());
    assertEquals("re", user.getRecoveryEmail());
    assertTrue(user.getVerifiedRecoveryEmail());
    assertEquals("rp", user.getRecoveryPhone());
    assertTrue(user.getVerifiedRecoveryPhone());
    assertEquals(6L, user.getModifiedTime());
    assertEquals(Arrays.asList("r1"), user.getRoleIds());
    assertTrue(user.getRecoveryCodes());
    assertTrue(user.getDependent());
    assertEquals(1, user.getUserFamilies().size());
    UserFamily family = user.getUserFamilies().get(0);
    assertEquals("f1", family.getFamilyId());
    assertEquals(Arrays.asList("fr"), family.getRoleNames());
    assertEquals(Arrays.asList("fp"), family.getPermissions());
    assertEquals(mapOf("a", "b"), family.getFamilyScopedAttributes());
    assertEquals("st", user.getScimTenantId());
    assertEquals("sat", user.getSamlTenantId());
    assertEquals("ot", user.getOidcTenantId());
    assertEquals("ct", user.getConsentTenantId());
    assertEquals(7L, user.getLastLoginTime());
  }

  @Test
  void testSelectTenantMissingArguments() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> authenticationService.selectTenant("", "someRefreshJwt"));
    assertEquals("tenant ID", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> authenticationService.selectTenant("t1", ""));
    assertEquals("refresh token", thrown.getMessage());
  }

  @Test
  void testValidateSessionWithTokenAcceptsOnlySessionTokens() {
    try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any()))
          .thenReturn(Token.builder().claims(mapOf("drn", "DS")).build());
      assertNotNull(authenticationService.validateSessionWithToken("jwt"));

      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any()))
          .thenReturn(Token.builder().claims(mapOf("token_type", "access_token")).build());
      assertNotNull(authenticationService.validateSessionWithToken("jwt"));

      // refresh token
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any()))
          .thenReturn(Token.builder().claims(mapOf("drn", "DSR")).build());
      ClientFunctionalException thrown = assertThrows(ClientFunctionalException.class,
          () -> authenticationService.validateSessionWithToken("jwt"));
      assertEquals(ErrorCode.INVALID_TOKEN, thrown.getCode());
      assertEquals("token is not a session token", thrown.getMessage());

      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any()))
          .thenReturn(Token.builder().claims(mapOf("token_type", "id_token")).build());
      assertThrows(ClientFunctionalException.class, () -> authenticationService.validateSessionWithToken("jwt"));

      // device tokens carry no token kind claim
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any()))
          .thenReturn(Token.builder().claims(mapOf("dtd", "someDevice")).build());
      assertThrows(ClientFunctionalException.class, () -> authenticationService.validateSessionWithToken("jwt"));

      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any()))
          .thenReturn(Token.builder().claims(mapOf("dfp", "someFingerprint")).build());
      assertThrows(ClientFunctionalException.class, () -> authenticationService.validateSessionWithToken("jwt"));

      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any()))
          .thenReturn(Token.builder().claims(mapOf("sub", "someUser")).build());
      assertThrows(ClientFunctionalException.class, () -> authenticationService.validateSessionWithToken("jwt"));
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void testMyTenants() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MyTenantsResponse response = new MyTenantsResponse(
        Arrays.asList(new MyTenant("t1", "Tenant 1", mapOf("k", "v"))));
    doReturn(response).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      MyTenantsResponse res = authenticationService.myTenants("someRefreshJwt", false, Arrays.asList("t1"));
      assertEquals(response, res);

      ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
      ArgumentCaptor<Map<String, Object>> body = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(uri.capture(), body.capture(), eq(MyTenantsResponse.class));
      assertThat(uri.getValue().getPath()).isEqualTo("/v1/auth/me/tenants");
      assertEquals(mapOf("dct", false, "ids", Arrays.asList("t1")), body.getValue());
      assertEquals("Bearer " + TestUtils.PROJECT_ID + ":someRefreshJwt", authHeader.get());

      authenticationService.myTenants("someRefreshJwt", true, null);
      verify(apiProxy).post(any(), eq(mapOf("dct", true)), eq(MyTenantsResponse.class));
    }
  }

  @Test
  void testMyTenantsMissingRefreshToken() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertThrows(ServerCommonException.class, () -> authenticationService.myTenants("", false, null));
      verify(apiProxy, never()).post(any(), any(), any());
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalPermissions() {
    String roleName = TestUtils.getRandomName("r-").substring(0, 20);
    roleService.create(roleName, "ttt", null);
    String tenantName = TestUtils.getRandomName("t-");
    String tenantId = tenantService.create(tenantName, Arrays.asList(tenantName + ".com"));
    String loginId = TestUtils.getRandomName("u-") + "@descope.com";
    userService.createTestUser(loginId,
        UserRequest.builder()
          .email(loginId)
          .verifiedEmail(true)
          .roleNames(Arrays.asList(roleName))
          .build());
    userService.addTenant(loginId, tenantId);
    userService.addTenantRoles(loginId, tenantId, Arrays.asList(roleName));
    OTPTestUserResponse code = userService.generateOtpForTestUser(loginId, DeliveryMethod.EMAIL);
    AuthenticationInfo authInfo = otpService.verifyCode(DeliveryMethod.EMAIL, loginId, code.getCode());
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    assertTrue(authenticationService.validateRoles(authInfo.getToken(), Arrays.asList(roleName)));
    assertFalse(authenticationService.validateRoles(authInfo.getToken(), Arrays.asList(roleName + "x")));
    assertTrue(authenticationService.validateRoles(authInfo.getToken(), tenantId, Arrays.asList(roleName)));
    assertFalse(authenticationService.validateRoles(authInfo.getToken(), tenantId, Arrays.asList(roleName + "x")));
    userService.delete(loginId);
    tenantService.delete(tenantId);
    roleService.delete(roleName);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() throws Exception {
    String loginId = TestUtils.getRandomName("u-") + "@descope.com";
    userService.createTestUser(loginId, UserRequest.builder().email(loginId).verifiedEmail(true).build());
    OTPTestUserResponse code = userService.generateOtpForTestUser(loginId, DeliveryMethod.EMAIL);
    AuthenticationInfo authInfo = otpService.verifyCode(DeliveryMethod.EMAIL, loginId, code.getCode());
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    Token token = authenticationService.validateSessionWithToken(authInfo.getToken().getJwt());
    assertThat(token.getJwt()).isNotBlank();
    token = authenticationService.refreshSessionWithToken(authInfo.getRefreshToken().getJwt());
    assertThat(token.getJwt()).isNotBlank();
    authInfo = authenticationService.refreshSessionWithTokenAuthenticationInfo(authInfo.getRefreshToken().getJwt());
    assertThat(authInfo.getRefreshToken()).isNotNull();
    assertThat(authInfo.getRefreshToken().getJwt()).isNotBlank();
    UserResponse u = authenticationService.me(authInfo.getRefreshToken().getJwt());
    assertThat(u.getEmail()).isEqualTo(loginId);
    authenticationService.logout(authInfo.getRefreshToken().getJwt());
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalExchangeToken() throws Exception {
    String name = TestUtils.getRandomName("ak-");
    AccessKeyResponse resp = accessKeyService.create(name, 0, null, null, null, mapOf("K1", "V1"));
    Token token = authenticationService.exchangeAccessKey(resp.getCleartext(),
        new AccessKeyLoginOptions(mapOf("kuku", "kiki")));

    // temporary
    @SuppressWarnings("unchecked")
    // Validate the nsec claims (passed through the exchange method)
    Map<String, Object> nsecClaims = Map.class.cast(token.getClaims().get("nsec"));
    assertEquals("kiki", nsecClaims.get("kuku"));
    // Validate the secured claims (passed through the Create method)
    assertEquals("V1", token.getClaims().get("K1"));
    accessKeyService.delete(resp.getKey().getId());
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalSelectTenant() {
    // setup
    String roleAName = TestUtils.getRandomName("r-").substring(0, 20);
    String roleBName = TestUtils.getRandomName("r-").substring(0, 20);
    roleService.create(roleAName, "ttt", null);
    roleService.create(roleBName, "ttt", null);
    String tenantAName = TestUtils.getRandomName("t-");
    String tenantAId = tenantService.create(tenantAName, Arrays.asList(tenantAName + ".com"));
    String tenantBName = TestUtils.getRandomName("t-");
    String tenantBId = tenantService.create(tenantBName, Arrays.asList(tenantBName + ".com"));
    String loginId = TestUtils.getRandomName("u-") + "@descope.com";
    userService.createTestUser(loginId,
            UserRequest.builder()
                    .email(loginId)
                    .verifiedEmail(true)
                    .build());
    userService.addTenant(loginId, tenantAId);
    userService.setTenantRoles(loginId, tenantAId, Arrays.asList(roleAName));
    userService.addTenant(loginId, tenantBId);
    userService.setTenantRoles(loginId, tenantBId, Arrays.asList(roleBName));
    // login
    OTPTestUserResponse code = userService.generateOtpForTestUser(loginId, DeliveryMethod.EMAIL);
    AuthenticationInfo authInfo = otpService.verifyCode(DeliveryMethod.EMAIL, loginId, code.getCode());
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    // go time
    assertFalse(authInfo.getToken().getClaims().containsKey("dct"));
    assertTrue(authenticationService.validateRoles(authInfo.getToken(), tenantAId, Arrays.asList(roleAName)));
    assertFalse(authenticationService.validateRoles(authInfo.getToken(), tenantAId, Arrays.asList(roleBName)));
    // root shouldn't have any of the tenants' roles
    assertFalse(authenticationService.validateRoles(authInfo.getToken(), Arrays.asList(roleAName)));
    assertFalse(authenticationService.validateRoles(authInfo.getToken(), Arrays.asList(roleBName)));

    authInfo = authenticationService.selectTenant(tenantAId, authInfo.getRefreshToken().getJwt());
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    assertThat(authInfo.getRefreshToken().getJwt()).isNotBlank();
    assertEquals(tenantAId, authInfo.getToken().getClaims().get("dct"));

    // no tenant roles without a tenant
    assertFalse(authenticationService.validateRoles(authInfo.getToken(), Arrays.asList(roleAName)));
    assertFalse(authenticationService.validateRoles(authInfo.getToken(), Arrays.asList(roleBName)));
    // tenant a gives role a
    assertTrue(authenticationService.validateRoles(authInfo.getToken(), tenantAId, Arrays.asList(roleAName)));
    // tenant a doesn't give tenant b's roles
    assertFalse(authenticationService.validateRoles(authInfo.getToken(), tenantAId, Arrays.asList(roleBName)));

    userService.delete(loginId);
    tenantService.delete(tenantAId);
    roleService.delete(roleAName);
    tenantService.delete(tenantBId);
    roleService.delete(roleBName);
  }

}
