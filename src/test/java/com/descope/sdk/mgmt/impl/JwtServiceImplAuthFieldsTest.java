package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AssociatedTenant;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.MgmtSignUpUser;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.request.AnonymousUserRequest;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.user.User;
import com.descope.sdk.mgmt.JwtService;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

class JwtServiceImplAuthFieldsTest {

  private static final String COOKIES = "\"sessionJwt\":\"session\",\"refreshJwt\":\"refresh\","
      + "\"cookieDomain\":\"example.com\",\"cookiePath\":\"/\",\"cookieMaxAge\":10,\"cookieExpiration\":20";
  private static final String FULL_RESPONSE = "{" + COOKIES + ",\"firstSeen\":true,"
      + "\"user\":{\"userId\":\"U1\",\"userTenants\":[{\"tenantId\":\"T1\",\"customAttributes\":{\"k\":\"v\"}}]},"
      + "\"cookieName\":\"DSR\",\"sessionCookieName\":\"DS\",\"sessionCookieDomain\":\"s.example.com\","
      + "\"externalToken\":\"ext\",\"tenantSSOID\":\"sso1\",\"trustedDeviceJwt\":\"trusted\","
      + "\"knownDeviceJwt\":\"known\",\"nextRefreshSeconds\":30,\"ssoAuthenticationOnly\":false,"
      + "\"externalPasskey\":true,\"sessionExpiration\":600,\"claims\":{\"k\":\"v\"},"
      + "\"idpResponse\":null,\"somethingNew\":1}";

  private final ObjectMapper mapper = new ObjectMapper();
  private HttpServer server;
  private MockedStatic<JwtUtils> jwtUtils;
  private JwtService service;
  private volatile String responseBody = FULL_RESPONSE;
  private volatile String method;
  private volatile String path;
  private volatile String auth;
  private volatile JsonNode body;

  @BeforeEach
  void setUp() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", exchange -> {
      byte[] out = "{}".getBytes(StandardCharsets.UTF_8);
      // The client also calls the license route, which is not under test
      if (exchange.getRequestURI().getPath().startsWith("/v1/mgmt/auth/")) {
        method = exchange.getRequestMethod();
        path = exchange.getRequestURI().getPath();
        auth = exchange.getRequestHeaders().getFirst("Authorization");
        body = mapper.readTree(IOUtils.toString(exchange.getRequestBody(), StandardCharsets.UTF_8));
        out = responseBody.getBytes(StandardCharsets.UTF_8);
      }
      exchange.getResponseHeaders().add("Content-Type", "application/json");
      exchange.sendResponseHeaders(200, out.length);
      try (OutputStream os = exchange.getResponseBody()) {
        os.write(out);
      }
    });
    server.start();
    // The response JWTs are not signed, so validation returns a token holding the same string
    jwtUtils = mockStatic(JwtUtils.class);
    jwtUtils.when(() -> JwtUtils.getToken(anyString(), any()))
        .thenAnswer(call -> Token.builder().jwt(call.getArgument(0)).build());
    service = new JwtServiceImpl(Client.builder()
        .uri("http://localhost:" + server.getAddress().getPort())
        .projectId("P123")
        .managementKey("some-management-key")
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build());
  }

  @AfterEach
  void tearDown() {
    jwtUtils.close();
    server.stop(0);
  }

  @Test
  void testSignInSendsNewFields() throws IOException {
    LoginOptions options = LoginOptions.builder().ssoAppId("app1").customClaims(mapOf("k", "v"))
        .revokeOtherSessions(true).build();
    AuthenticationInfo info = service.signIn("user1", options, 3600, "T1", true);
    assertRequest("/v1/mgmt/auth/signin");
    assertEquals(mapper.readTree("{\"loginId\":\"user1\",\"stepup\":false,\"mfa\":false,"
        + "\"revokeOtherSessions\":true,\"customClaims\":{\"k\":\"v\"},\"ssoAppId\":\"app1\","
        + "\"refreshDuration\":3600,\"selectedTenantId\":\"T1\",\"ignoreEnforceSSO\":true}"), body);
    assertFullResponse(info);
  }

  @Test
  void testSignInWithoutLoginOptionsOmitsUnsetFields() throws IOException {
    service.signIn("user1", null, null, null, null);
    assertEquals(mapper.readTree("{\"loginId\":\"user1\",\"stepup\":false,\"mfa\":false,"
        + "\"revokeOtherSessions\":false}"), body);
  }

  @Test
  void testSignInRejectsRevokingByType() {
    LoginOptions options = LoginOptions.builder().revokeOtherSessions(true)
        .revokeOtherSessionsTypes(new String[] {"web"}).build();
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> service.signIn("user1", options, null, null, null));
    assertEquals("The revokeOtherSessionsTypes (this API can't limit the revocation by session type) "
        + "argument is invalid", thrown.getMessage());
    assertNull(path);
  }

  // Nothing is revoked, so the types have no effect and are left out
  @Test
  void testSignInOmitsTypesWhenNotRevoking() throws IOException {
    service.signIn("user1", LoginOptions.builder().revokeOtherSessionsTypes(new String[] {"web"}).build(),
        null, null, null);
    assertEquals(mapper.readTree("{\"loginId\":\"user1\",\"stepup\":false,\"mfa\":false,"
        + "\"revokeOtherSessions\":false}"), body);
  }

  // Callers of the existing overload may set ssoAppId, which it never sent
  @Test
  void testExistingSignInRequestIsUnchanged() throws IOException {
    service.signIn("user1", LoginOptions.builder().ssoAppId("app1").build());
    assertEquals(mapper.readTree("{\"loginId\":\"user1\",\"stepup\":false,\"mfa\":false,"
        + "\"revokeOtherSessions\":false}"), body);
  }

  @Test
  void testSignInRequiresLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> service.signIn("", null, 3600, "T1", true));
    assertEquals("The loginId argument is invalid", thrown.getMessage());
    assertNull(path);
  }

  @ParameterizedTest
  @ValueSource(strings = {"signup", "signup-in"})
  void testSignUpSendsNewFields(String route) throws IOException {
    MgmtSignUpUser details = MgmtSignUpUser.builder()
        .user(User.builder().loginId("user1").recoveryEmail("r@example.com").recoveryPhone("+15555555555").build())
        .refreshDuration(3600)
        .selectedTenantId("T1")
        // The tenant name is not part of the request
        .userTenants(Arrays.asList(new AssociatedTenant("T1", "Acme", Arrays.asList("admin"))))
        .ignoreEnforceSSO(true)
        .build();
    AuthenticationInfo info = signUp(route, details);
    assertRequest("/v1/mgmt/auth/" + route);
    assertEquals(mapper.readTree("{\"loginId\":\"user1\",\"emailVerified\":false,\"phoneVerified\":false,"
        + "\"user\":{\"loginId\":\"user1\",\"recoveryEmail\":\"r@example.com\",\"recoveryPhone\":\"+15555555555\"},"
        + "\"refreshDuration\":3600,\"selectedTenantId\":\"T1\","
        + "\"userTenants\":[{\"tenantId\":\"T1\",\"roleNames\":[\"admin\"]}],\"ignoreEnforceSSO\":true}"), body);
    assertFullResponse(info);
  }

  @ParameterizedTest
  @ValueSource(strings = {"signup", "signup-in"})
  void testSignUpOmitsUnsetFields(String route) throws IOException {
    signUp(route, new MgmtSignUpUser(new User("n", "e@example.com", null), true, false, "app1", null));
    assertEquals(mapper.readTree("{\"loginId\":\"user1\",\"emailVerified\":true,\"phoneVerified\":false,"
        + "\"user\":{\"name\":\"n\",\"email\":\"e@example.com\"},\"ssoAppId\":\"app1\"}"), body);
  }

  @Test
  void testAnonymousSendsRolesAndReturnsCookieFields() throws IOException {
    responseBody = "{" + COOKIES + "}";
    AuthenticationInfo info = service.anonymous(AnonymousUserRequest.builder()
        .customClaims(mapOf("k", "v")).selectedTenant("T1").refreshDuration(3600)
        .roles(Arrays.asList("admin")).build());
    assertRequest("/v1/mgmt/auth/anonymous");
    assertEquals(mapper.readTree("{\"customClaims\":{\"k\":\"v\"},\"selectedTenant\":\"T1\","
        + "\"refreshDuration\":3600,\"roles\":[\"admin\"]}"), body);
    assertCookieFields(info);
    assertNull(info.getUser());
    assertNull(info.getCookieName());
  }

  @Test
  void testAnonymousOmitsUnsetRoles() {
    service.anonymous(new AnonymousUserRequest(null, "T1", 3600));
    assertFalse(body.has("roles"));
  }

  @Test
  void testTenantCustomAttributesAreReadOnly() {
    AssociatedTenant tenant = new AssociatedTenant("T1", "Acme", null, null, null, "disabled");
    tenant.setCustomAttributes(mapOf("k", "v"));
    assertEquals("disabled", tenant.getStatus());
    assertFalse(mapper.valueToTree(tenant).has("customAttributes"));
  }

  private AuthenticationInfo signUp(String route, MgmtSignUpUser details) {
    return "signup".equals(route) ? service.signUp("user1", details) : service.signUpOrIn("user1", details);
  }

  private void assertRequest(String expectedPath) {
    assertEquals("POST", method);
    assertEquals(expectedPath, path);
    assertEquals("Bearer P123:some-management-key", auth);
  }

  private void assertCookieFields(AuthenticationInfo info) {
    assertEquals("session", info.getToken().getJwt());
    assertEquals("refresh", info.getRefreshToken().getJwt());
    assertEquals("example.com", info.getCookieDomain());
    assertEquals("/", info.getCookiePath());
    assertEquals(10, info.getCookieMaxAge());
    assertEquals(20, info.getCookieExpiration());
  }

  private void assertFullResponse(AuthenticationInfo info) {
    assertCookieFields(info);
    assertTrue(info.getFirstSeen());
    assertEquals(mapOf("k", "v"), info.getUser().getUserTenants().get(0).getCustomAttributes());
    assertEquals("DSR", info.getCookieName());
    assertEquals("DS", info.getSessionCookieName());
    assertEquals("s.example.com", info.getSessionCookieDomain());
    assertEquals("ext", info.getExternalToken());
    assertEquals("sso1", info.getTenantSSOID());
    assertEquals("trusted", info.getTrustedDeviceJwt());
    assertEquals("known", info.getKnownDeviceJwt());
    assertEquals(30, info.getNextRefreshSeconds());
    assertFalse(info.getSsoAuthenticationOnly());
    assertTrue(info.getExternalPasskey());
    assertEquals(600, info.getSessionExpiration());
    assertEquals("v", info.getClaims().get("k"));
  }
}
