package com.descope.sdk.mgmt.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.IDPResponse;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.MgmtSignInOptions;
import com.descope.model.jwt.MgmtSignUpUser;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.request.AnonymousUserRequest;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.user.User;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.JwtService;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class JwtServiceImplRequestTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String JWT_RESPONSE_JSON = "{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\","
      + "\"sessionExpiration\":100,\"externalToken\":\"et\",\"claims\":{\"c\":\"v\"},\"tenantSSOID\":\"t1\","
      + "\"trustedDeviceJwt\":\"tdj\",\"nextRefreshSeconds\":60,\"cookieName\":\"cn\","
      + "\"sessionCookieName\":\"scn\",\"sessionCookieDomain\":\"scd\",\"knownDeviceJwt\":\"kdj\","
      + "\"externalPasskey\":true,\"unknownField\":1,"
      + "\"user\":{\"userId\":\"u1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,"
      + "\"SCIM\":true,\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":5,"
      + "\"recoveryEmail\":\"re@example.com\",\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"+1555\","
      + "\"verifiedRecoveryPhone\":true,\"modifiedTime\":6,\"roleIds\":[\"rid\"],\"recoveryCodes\":true,"
      + "\"dependent\":true,\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"fr\"],"
      + "\"permissions\":[\"fp\"],\"familyScopedAttributes\":{\"a\":\"b\"}}],\"scimTenantId\":\"st\","
      + "\"samlTenantId\":\"sa\",\"oidcTenantId\":\"ot\",\"consentTenantId\":\"ct\",\"lastLoginTime\":7},"
      + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
      + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"}}";

  private static JwtService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getJwtService();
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
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      mockedJwtUtils.when(() -> JwtUtils.getToken(any(), any()))
          .thenAnswer(inv -> Token.builder().jwt(inv.getArgument(0)).build());
      call.run();
    }
    ClassicHttpRequest request = captor.getValue();
    assertEquals("POST", request.getMethod());
    assertEquals("Bearer " + MGMT_PROJECT_ID + ":" + MGMT_KEY, request.getFirstHeader("Authorization").getValue());
    return request;
  }

  private static Map<?, ?> requestBody(ClassicHttpRequest request) throws IOException {
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new ObjectMapper().readValue(bs.toByteArray(), Map.class);
  }

  private static void assertAuthInfo(AuthenticationInfo info) {
    assertEquals("s", info.getToken().getJwt());
    assertEquals("r", info.getRefreshToken().getJwt());
    assertEquals(100, info.getSessionExpiration());
    assertEquals("et", info.getExternalToken());
    assertEquals(Collections.singletonMap("c", "v"), info.getClaims());
    assertEquals("t1", info.getTenantSSOID());
    assertEquals("tdj", info.getTrustedDeviceJwt());
    assertEquals(60, info.getNextRefreshSeconds());
    assertEquals("cn", info.getCookieName());
    assertEquals("scn", info.getSessionCookieName());
    assertEquals("scd", info.getSessionCookieDomain());
    assertEquals("kdj", info.getKnownDeviceJwt());
    assertTrue(info.getExternalPasskey());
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
    assertEquals("re@example.com", user.getRecoveryEmail());
    assertTrue(user.getVerifiedRecoveryEmail());
    assertEquals("+1555", user.getRecoveryPhone());
    assertTrue(user.getVerifiedRecoveryPhone());
    assertEquals(6L, user.getModifiedTime());
    assertEquals(Arrays.asList("rid"), user.getRoleIds());
    assertTrue(user.getRecoveryCodes());
    assertTrue(user.getDependent());
    assertEquals("f1", user.getUserFamilies().get(0).getFamilyId());
    assertEquals(Arrays.asList("fr"), user.getUserFamilies().get(0).getRoleNames());
    assertEquals(Arrays.asList("fp"), user.getUserFamilies().get(0).getPermissions());
    assertEquals(Collections.singletonMap("a", "b"), user.getUserFamilies().get(0).getFamilyScopedAttributes());
    assertEquals("st", user.getScimTenantId());
    assertEquals("sa", user.getSamlTenantId());
    assertEquals("ot", user.getOidcTenantId());
    assertEquals("ct", user.getConsentTenantId());
    assertEquals(7L, user.getLastLoginTime());
    IDPResponse idp = info.getIdpResponse();
    assertEquals("sr", idp.getSamlResponse());
    assertEquals("sgu", idp.getSamlGeneratedUser());
    assertEquals("sgr", idp.getSamlGeneratedRoles());
    assertEquals("or", idp.getOidcResponse());
    assertEquals("ogu", idp.getOidcGeneratedUser());
    assertEquals("ogr", idp.getOidcGeneratedRoles());
  }

  @Test
  void testSignInWithOptions() throws Exception {
    JwtService service = service();
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> service.signIn("", null, MgmtSignInOptions.builder().build()));
    assertEquals("The loginId argument is invalid", thrown.getMessage());

    AtomicReference<AuthenticationInfo> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(JWT_RESPONSE_JSON,
        () -> res.set(service.signIn("mario@descope.com", new LoginOptions(), MgmtSignInOptions.builder()
            .ssoAppId("app1")
            .refreshDuration(3600)
            .selectedTenantId("t1")
            .ignoreEnforceSSO(true)
            .build())));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/auth/signin"));
    Map<?, ?> body = requestBody(request);
    assertEquals("mario@descope.com", body.get("loginId"));
    assertEquals("app1", body.get("ssoAppId"));
    assertEquals(3600, body.get("refreshDuration"));
    assertEquals("t1", body.get("selectedTenantId"));
    assertEquals(true, body.get("ignoreEnforceSSO"));
    assertAuthInfo(res.get());
  }

  @Test
  void testSignInWithoutOptionsOmitsNewFields() throws Exception {
    JwtService service = service();
    ClassicHttpRequest request = captureRequest(JWT_RESPONSE_JSON,
        () -> service.signIn("mario@descope.com", new LoginOptions()));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/auth/signin"));
    Map<?, ?> body = requestBody(request);
    assertFalse(body.containsKey("ssoAppId"));
    assertFalse(body.containsKey("refreshDuration"));
    assertFalse(body.containsKey("selectedTenantId"));
    assertFalse(body.containsKey("ignoreEnforceSSO"));
  }

  private static MgmtSignUpUser signUpUser() {
    return MgmtSignUpUser.builder()
        .user(User.builder().name("n").email("e@example.com")
            .recoveryEmail("re@example.com").recoveryPhone("+1555").build())
        .refreshDuration(3600)
        .selectedTenantId("t1")
        .ignoreEnforceSSO(true)
        .build();
  }

  private static void assertSignUpBody(Map<?, ?> body) {
    assertEquals("mario@descope.com", body.get("loginId"));
    assertEquals(3600, body.get("refreshDuration"));
    assertEquals("t1", body.get("selectedTenantId"));
    assertEquals(true, body.get("ignoreEnforceSSO"));
    Map<?, ?> user = (Map<?, ?>) body.get("user");
    assertEquals("n", user.get("name"));
    assertEquals("re@example.com", user.get("recoveryEmail"));
    assertEquals("+1555", user.get("recoveryPhone"));
  }

  @Test
  void testSignUpWithNewFields() throws Exception {
    JwtService service = service();
    AtomicReference<AuthenticationInfo> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(JWT_RESPONSE_JSON,
        () -> res.set(service.signUp("mario@descope.com", signUpUser())));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/auth/signup"));
    assertSignUpBody(requestBody(request));
    assertAuthInfo(res.get());
  }

  @Test
  void testSignUpOrInWithNewFields() throws Exception {
    JwtService service = service();
    AtomicReference<AuthenticationInfo> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(JWT_RESPONSE_JSON,
        () -> res.set(service.signUpOrIn("mario@descope.com", signUpUser())));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/auth/signup-in"));
    assertSignUpBody(requestBody(request));
    assertAuthInfo(res.get());
  }

  @Test
  void testSignUpWithoutNewFieldsOmitsThem() throws Exception {
    JwtService service = service();
    ClassicHttpRequest request = captureRequest(JWT_RESPONSE_JSON,
        () -> service.signUp("mario@descope.com", new MgmtSignUpUser()));
    Map<?, ?> body = requestBody(request);
    assertFalse(body.containsKey("refreshDuration"));
    assertFalse(body.containsKey("selectedTenantId"));
    assertFalse(body.containsKey("ignoreEnforceSSO"));
  }

  @Test
  void testAnonymousWithRoles() throws Exception {
    JwtService service = service();
    AtomicReference<AuthenticationInfo> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\"}",
        () -> res.set(service.anonymous(AnonymousUserRequest.builder()
            .selectedTenant("t1")
            .roles(Arrays.asList("r1", "r2"))
            .build())));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/auth/anonymous"));
    Map<?, ?> body = requestBody(request);
    assertEquals("t1", body.get("selectedTenant"));
    assertEquals(Arrays.asList("r1", "r2"), body.get("roles"));
    assertEquals("s", res.get().getToken().getJwt());
    assertEquals("r", res.get().getRefreshToken().getJwt());
  }

  @Test
  void testAnonymousWithoutRolesOmitsThem() throws Exception {
    JwtService service = service();
    ClassicHttpRequest request = captureRequest("{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\"}",
        () -> service.anonymous(new AnonymousUserRequest()));
    assertFalse(requestBody(request).containsKey("roles"));
  }
}
