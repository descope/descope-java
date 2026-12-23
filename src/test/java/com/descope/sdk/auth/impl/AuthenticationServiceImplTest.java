package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.PROJECT_ID;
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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.ClientFunctionalException;
import com.descope.exception.ErrorCode;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AccessKeyLoginOptions;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.AuthenticationServices;
import com.descope.model.auth.ExchangeAccessKeyResponse;
import com.descope.model.auth.LogoutOptions;
import com.descope.model.auth.LogoutResponse;
import com.descope.model.auth.MyTenant;
import com.descope.model.auth.MyTenantsResponse;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.mgmt.AccessKeyResponse;
import com.descope.model.mgmt.ManagementServices;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.OTPTestUserResponse;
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
import com.fasterxml.jackson.annotation.JsonInclude.Include;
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

  @Test
  @SuppressWarnings("unchecked")
  void testExchangeAccessKeyWithResponse() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    AuthenticationServiceImpl.ExchangeAccessKeyJWTResponse response =
        new AuthenticationServiceImpl.ExchangeAccessKeyJWTResponse();
    response.setSessionJwt("someSessionJwt");
    response.setKeyId("someKeyId");
    doReturn(response).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      AccessKeyLoginOptions loginOptions = new AccessKeyLoginOptions(mapOf("k", "v"));
      ExchangeAccessKeyResponse result = authenticationService.exchangeAccessKeyWithResponse("someKey", loginOptions);
      assertEquals(MOCK_TOKEN, result.getToken());
      assertEquals("someKeyId", result.getKeyId());
      ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
      ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), any());
      assertEquals("/v1/auth/accesskey/exchange", uriCaptor.getValue().getPath());
      assertEquals(mapOf("loginOptions", loginOptions), bodyCaptor.getValue());
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void testExchangeAccessKeyWithTenantAndResource() throws Exception {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        // Set to check that the exchange leaves it out of the bearer
        .authManagementKey("someAuthManagementKey")
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    AuthenticationService service = AuthenticationServiceBuilder.buildServices(client).getAuthService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    AuthenticationServiceImpl.ExchangeAccessKeyJWTResponse response =
        new AuthenticationServiceImpl.ExchangeAccessKeyJWTResponse();
    response.setSessionJwt("someSessionJwt");
    response.setKeyId("someKeyId");
    doReturn(response).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    ExchangeAccessKeyResponse result;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      result = service.exchangeAccessKeyWithResponse("someKey", AccessKeyLoginOptions.builder()
          .customClaims(mapOf("k", "v"))
          .selectedTenant("t1")
          .resource("https://api.example.com")
          .build());
    }
    assertEquals(MOCK_TOKEN, result.getToken());
    assertEquals("someKeyId", result.getKeyId());
    assertEquals("Bearer " + PROJECT_ID + ":someKey", authHeader.get());
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), any());
    assertEquals("/v1/auth/accesskey/exchange", uri.getValue().getPath());
    ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
    assertEquals("{\"loginOptions\":{\"customClaims\":{\"k\":\"v\"},\"selectedTenant\":\"t1\","
        + "\"resource\":\"https://api.example.com\"}}", mapper.writeValueAsString(body.getValue()));
  }

  @Test
  void testAccessKeyLoginOptionsOmitUnsetFields() throws Exception {
    ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
    // The customClaims-only constructor sends what it did before the other fields existed
    assertEquals("{\"customClaims\":{\"k\":\"v\"}}",
        mapper.writeValueAsString(new AccessKeyLoginOptions(mapOf("k", "v"))));
    assertEquals("{\"resource\":\"https://api.example.com\"}",
        mapper.writeValueAsString(AccessKeyLoginOptions.builder().resource("https://api.example.com").build()));
  }

  @Test
  void testExchangeAccessKeyWithResponseMissingKey() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> authenticationService.exchangeAccessKeyWithResponse(""));
    assertEquals("The accessKey argument is invalid", thrown.getMessage());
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
  @SuppressWarnings("unchecked")
  void testLogoutAllWithOptions() throws Exception {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(TestUtils.PROJECT_ID)
        .authManagementKey("some-auth-management-key")
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    AuthenticationService service = AuthenticationServiceBuilder.buildServices(client).getAuthService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new LogoutResponse(null, null, "https://idp.example.com/slo")).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    LogoutResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      response = service.logoutAll("someRefreshJwt", LogoutOptions.builder()
          .logoutType(Arrays.asList("someType"))
          .ssoLogout(true)
          .redirectUrl("https://app.example.com/signed-out")
          .build());
    }
    assertEquals("https://idp.example.com/slo", response.getSsoLogoutUrl());
    assertEquals("Bearer " + TestUtils.PROJECT_ID + ":someRefreshJwt:some-auth-management-key", header.get());
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), any());
    assertEquals("https://api.descope.com/v1/auth/logoutall", uri.getValue().toString());
    ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
    assertEquals(
        "{\"ssoLogout\":true,\"redirectUrl\":\"https://app.example.com/signed-out\",\"logoutType\":[\"someType\"]}",
        mapper.writeValueAsString(body.getValue()));
  }

  @Test
  void testLogoutAllWithoutOptionsSendsEmptyBody() throws Exception {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new LogoutResponse()).when(apiProxy).post(any(), any(), any());
    LogoutResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      response = authenticationService.logoutAll("someRefreshJwt", null);
    }
    assertNotNull(response);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(any(), body.capture(), any());
    ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
    assertEquals("{}", mapper.writeValueAsString(body.getValue()));
  }

  @Test
  void testLogoutAllWithOptionsMissingRefreshToken() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ServerCommonException thrown = assertThrows(ServerCommonException.class,
          () -> authenticationService.logoutAll("", LogoutOptions.builder().ssoLogout(true).build()));
      assertThat(thrown.getMessage()).contains("refresh token");
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void testLogoutWithOptions() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .authManagementKey("someAuthManagementKey")
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    AuthenticationService service = AuthenticationServiceBuilder.buildServices(client).getAuthService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    LogoutResponse expected = new LogoutResponse("domain.com", "/path", "https://idp.example.com/slo");
    doReturn(expected).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    LogoutOptions options = LogoutOptions.builder().ssoLogout(true).redirectUrl("https://app.example.com/out").build();
    LogoutResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      response = service.logout("someRefreshJwt", options);
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(LogoutResponse.class));
    assertEquals("/v1/auth/logout", uri.getValue().getPath());
    assertEquals("Bearer " + PROJECT_ID + ":someRefreshJwt:someAuthManagementKey", authHeader.get());
    assertEquals(options, body.getValue());
    assertEquals("domain.com", response.getCookieDomain());
    assertEquals("/path", response.getCookiePath());
    assertEquals("https://idp.example.com/slo", response.getSsoLogoutUrl());
  }

  @Test
  void testLogoutWithNullOptionsSendsEmptyBody() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new LogoutResponse()).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      LogoutResponse response = authenticationService.logout("someRefreshJwt", null);
      assertNotNull(response);
    }
    verify(apiProxy).post(any(), eq(new LogoutOptions()), eq(LogoutResponse.class));
  }

  @Test
  void testLogoutWithOptionsMissingRefreshToken() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ServerCommonException thrown = assertThrows(ServerCommonException.class,
          () -> authenticationService.logout("", LogoutOptions.builder().ssoLogout(true).build()));
      assertThat(thrown.getMessage()).contains("refresh token");
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void testMyTenants() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .authManagementKey("someAuthManagementKey")
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    AuthenticationService service = AuthenticationServiceBuilder.buildServices(client).getAuthService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    MyTenantsResponse expected =
        new MyTenantsResponse(Arrays.asList(new MyTenant("t1", "Tenant 1", mapOf("plan", "gold"))));
    doReturn(expected).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    MyTenantsResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      response = service.myTenants("someRefreshJwt", false, Arrays.asList("t1", "t2"));
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    verify(apiProxy).post(uri.capture(), eq(mapOf("dct", false, "ids", Arrays.asList("t1", "t2"))),
        eq(MyTenantsResponse.class));
    assertEquals("/v1/auth/me/tenants", uri.getValue().getPath());
    assertEquals("Bearer " + PROJECT_ID + ":someRefreshJwt:someAuthManagementKey", authHeader.get());
    assertEquals(expected, response);
  }

  @Test
  void testMyTenantsSelectedTenantOmitsIds() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MyTenantsResponse()).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      assertNotNull(authenticationService.myTenants("someRefreshJwt", true, null));
    }
    verify(apiProxy).post(any(), eq(mapOf("dct", true)), eq(MyTenantsResponse.class));
  }

  @Test
  void testMyTenantsMissingRefreshToken() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ServerCommonException thrown = assertThrows(ServerCommonException.class,
          () -> authenticationService.myTenants("", true, null));
      assertThat(thrown.getMessage()).contains("refresh token");
    }
    verify(apiProxy, never()).post(any(), any(), any());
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
