package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_DOMAIN;
import static com.descope.sdk.TestUtils.MOCK_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_MASKED_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_MASKED_PHONE;
import static com.descope.sdk.TestUtils.MOCK_PHONE;
import static com.descope.sdk.TestUtils.MOCK_REFRESH_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.enchantedlink.EnchantedLinkResponse;
import com.descope.model.enchantedlink.EnchantedLinkSignUpLoginOptions;
import com.descope.model.enchantedlink.EnchantedLinkSignUpUser;
import com.descope.model.enchantedlink.PhoneEnchantedLinkResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.sdk.auth.EnchantedLinkService;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.MockedStatic;

/** Checks what the enchanted link overloads send over HTTP. */
class EnchantedLinkServiceRequestTest {

  private static final String PROJECT_ID = "P123";
  private static final String AUTH_MANAGEMENT_KEY = "some-auth-management-key";
  private static final String PROJECT_BEARER = "Bearer " + PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY;
  private static final String JWT_BEARER =
      "Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN + ":" + AUTH_MANAGEMENT_KEY;
  private static final String EMAIL_RESPONSE =
      "{\"pendingRef\":\"ref\",\"linkId\":\"42\",\"maskedEmail\":\"" + MOCK_MASKED_EMAIL + "\"}";
  private static final String PHONE_RESPONSE =
      "{\"pendingRef\":\"ref\",\"linkId\":\"42\",\"maskedPhone\":\"" + MOCK_MASKED_PHONE + "\"}";
  private static final Map<String, String> TEMPLATE_OPTIONS = Collections.singletonMap("k", "v");

  private final ObjectMapper mapper = new ObjectMapper();
  private HttpServer server;
  private EnchantedLinkService service;
  private String responseBody = "{}";
  private int requests;
  private String method;
  private String path;
  private String auth;
  private String body;

  @BeforeEach
  void setUp() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", exchange -> {
      requests++;
      method = exchange.getRequestMethod();
      path = exchange.getRequestURI().getRawPath();
      auth = exchange.getRequestHeaders().getFirst("Authorization");
      body = IOUtils.toString(exchange.getRequestBody(), StandardCharsets.UTF_8);
      byte[] out = responseBody.getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().add("Content-Type", "application/json");
      exchange.sendResponseHeaders(200, out.length);
      try (OutputStream os = exchange.getResponseBody()) {
        os.write(out);
      }
    });
    server.start();
    Client client = Client.builder()
        .uri("http://localhost:" + server.getAddress().getPort())
        .projectId(PROJECT_ID)
        .authManagementKey(AUTH_MANAGEMENT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    service = AuthenticationServiceBuilder.buildServices(client).getEnchantedLinkService();
  }

  @AfterEach
  void tearDown() {
    server.stop(0);
  }

  @Test
  void testSignIn() throws IOException {
    responseBody = EMAIL_RESPONSE;
    assertEmailResponse(service.signIn(MOCK_EMAIL, MOCK_DOMAIN, null, loginOptions(false), "prov", "tmpl", "app",
        true));
    assertRequest("/v1/auth/enchantedlink/signin/email", PROJECT_BEARER,
        signInBody(MOCK_EMAIL, false, ",\"useRecovery\":true"));
  }

  @Test
  void testSignInWithPhone() throws IOException {
    responseBody = PHONE_RESPONSE;
    assertPhoneResponse(service.signInWithPhone(MOCK_PHONE, MOCK_DOMAIN, null, loginOptions(false), "prov", "tmpl",
        "app", true));
    assertRequest("/v1/auth/enchantedlink/signin/sms", PROJECT_BEARER,
        signInBody(MOCK_PHONE, false, ",\"useRecovery\":true"));
  }

  @Test
  void testSignUpOrIn() throws IOException {
    responseBody = EMAIL_RESPONSE;
    assertEmailResponse(service.signUpOrIn(MOCK_EMAIL, MOCK_DOMAIN, null, loginOptions(false), "prov", "tmpl",
        "app"));
    assertRequest("/v1/auth/enchantedlink/signup-in/email", PROJECT_BEARER, signInBody(MOCK_EMAIL, false, ""));
  }

  @Test
  void testSignUpOrInWithPhone() throws IOException {
    responseBody = PHONE_RESPONSE;
    assertPhoneResponse(service.signUpOrInWithPhone(MOCK_PHONE, MOCK_DOMAIN, null, loginOptions(false), "prov",
        "tmpl", "app"));
    assertRequest("/v1/auth/enchantedlink/signup-in/sms", PROJECT_BEARER, signInBody(MOCK_PHONE, false, ""));
  }

  // Step-up signs in an already authenticated user, so the bearer carries the refresh JWT
  @Test
  void testStepupSendsRefreshJwt() throws IOException {
    service.signIn(MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, loginOptions(true), "prov", "tmpl", "app", null);
    assertRequest("/v1/auth/enchantedlink/signin/email", JWT_BEARER, signInBody(MOCK_EMAIL, true, ""));
    service.signUpOrIn(MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, loginOptions(true), "prov", "tmpl", "app");
    assertRequest("/v1/auth/enchantedlink/signup-in/email", JWT_BEARER, signInBody(MOCK_EMAIL, true, ""));
  }

  @Test
  void testUnsetFieldsAreOmitted() throws IOException {
    service.signIn(MOCK_EMAIL, null, null, null, null, null, null, null);
    assertRequest("/v1/auth/enchantedlink/signin/email", PROJECT_BEARER, "{\"loginId\":\"" + MOCK_EMAIL + "\"}");
    service.signUp(MOCK_EMAIL, null, null, null, null, null);
    assertRequest("/v1/auth/enchantedlink/signup/email", PROJECT_BEARER, "{\"loginId\":\"" + MOCK_EMAIL
        + "\",\"email\":\"" + MOCK_EMAIL + "\",\"user\":{\"email\":\"" + MOCK_EMAIL + "\"}}");
  }

  @Test
  void testSignInInvalidArguments() {
    assertInvalid("Login ID", () -> service.signIn("", null, null, null, null, null, null, null));
    assertInvalid("Login ID", () -> service.signInWithPhone("", null, null, null, null, null, null, null));
    assertInvalid("Login ID", () -> service.signUpOrIn("", null, null, null, null, null, null));
    assertInvalid("Login ID", () -> service.signUpOrInWithPhone("", null, null, null, null, null, null));
    LoginOptions stepup = loginOptions(true);
    assertInvalid("token", () -> service.signIn(MOCK_EMAIL, null, "", stepup, null, null, null, null));
    assertInvalid("token", () -> service.signInWithPhone(MOCK_PHONE, null, "", stepup, null, null, null, null));
    assertInvalid("token", () -> service.signUpOrIn(MOCK_EMAIL, null, "", stepup, null, null, null));
    assertInvalid("token", () -> service.signUpOrInWithPhone(MOCK_PHONE, null, "", stepup, null, null, null));
  }

  @Test
  void testSignUp() throws IOException {
    responseBody = EMAIL_RESPONSE;
    assertEmailResponse(service.signUp(MOCK_EMAIL, MOCK_DOMAIN, signUpUser(), signUpLoginOptions(), "prov", "tmpl"));
    assertRequest("/v1/auth/enchantedlink/signup/email", PROJECT_BEARER, signUpBody("email", MOCK_EMAIL));
  }

  @Test
  void testSignUpWithPhone() throws IOException {
    responseBody = PHONE_RESPONSE;
    assertPhoneResponse(service.signUpWithPhone(MOCK_PHONE, MOCK_DOMAIN, signUpUser(), signUpLoginOptions(), "prov",
        "tmpl"));
    assertRequest("/v1/auth/enchantedlink/signup/sms", PROJECT_BEARER, signUpBody("phone", MOCK_PHONE));
  }

  // The link goes to the user's own email or phone, so the login ID can be any string
  @Test
  void testSignUpSendsToUserContact() throws IOException {
    service.signUp("joe", null, EnchantedLinkSignUpUser.builder().email(MOCK_EMAIL).build(), null, null, null);
    assertRequest("/v1/auth/enchantedlink/signup/email", PROJECT_BEARER, "{\"loginId\":\"joe\",\"email\":\""
        + MOCK_EMAIL + "\",\"user\":{\"email\":\"" + MOCK_EMAIL + "\"}}");
    service.signUpWithPhone("joe", null, EnchantedLinkSignUpUser.builder().phone(MOCK_PHONE).build(), null, null,
        null);
    assertRequest("/v1/auth/enchantedlink/signup/sms", PROJECT_BEARER, "{\"loginId\":\"joe\",\"phone\":\""
        + MOCK_PHONE + "\",\"user\":{\"phone\":\"" + MOCK_PHONE + "\"}}");
  }

  @Test
  void testVerifyWithPkceVerifier() throws IOException {
    service.verify("some-token", "dmVyaWZpZXI=");
    assertRequest("/v1/auth/enchantedlink/verify", PROJECT_BEARER,
        "{\"token\":\"some-token\",\"pkceVerifier\":\"dmVyaWZpZXI=\"}");
  }

  @Test
  void testUpdateUserEmail() throws IOException {
    responseBody = EMAIL_RESPONSE;
    assertEmailResponse(service.updateUserEmail("login", MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN,
        new UpdateOptions(true, true), TEMPLATE_OPTIONS, "prov", "tmpl", "en", true));
    assertRequest("/v1/auth/enchantedlink/update/email", JWT_BEARER, updateBody("email", MOCK_EMAIL));
  }

  @Test
  void testUpdateUserPhone() throws IOException {
    responseBody = PHONE_RESPONSE;
    assertPhoneResponse(service.updateUserPhone("login", MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN,
        new UpdateOptions(true, true), TEMPLATE_OPTIONS, "prov", "tmpl", "en", true));
    assertRequest("/v1/auth/enchantedlink/update/phone/sms", JWT_BEARER, updateBody("phone", MOCK_PHONE));
  }

  @Test
  void testUpdateInvalidArguments() {
    assertInvalid("Login ID", () -> service.updateUserEmail("", MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, null, null,
        null, null, null, null));
    assertInvalid("Email", () -> service.updateUserEmail("login", "abc", null, MOCK_REFRESH_TOKEN, null, null,
        null, null, null, null));
    assertInvalid("Refresh Token", () -> service.updateUserEmail("login", MOCK_EMAIL, null, "", null, null,
        null, null, null, null));
    assertInvalid("Login ID", () -> service.updateUserPhone("", MOCK_PHONE, null, MOCK_REFRESH_TOKEN, null, null,
        null, null, null, null));
    assertInvalid("Phone", () -> service.updateUserPhone("login", "abc", null, MOCK_REFRESH_TOKEN, null, null,
        null, null, null, null));
    assertInvalid("Refresh Token", () -> service.updateUserPhone("login", MOCK_PHONE, null, "", null, null,
        null, null, null, null));
  }

  @Test
  void testGetSessionReadsClaimsAndTenantAttributes() throws IOException {
    responseBody = "{\"sessionJwt\":\"session\",\"refreshJwt\":\"refresh\",\"sessionExpiration\":1700000000,"
        + "\"claims\":{\"plan\":\"gold\"},\"user\":{\"userId\":\"U1\",\"userTenants\":["
        + "{\"tenantId\":\"T1\",\"customAttributes\":{\"tier\":\"one\"}}]}}";
    AuthenticationInfo info;
    // The JWTs above aren't signed
    try (MockedStatic<JwtUtils> jwtUtils = mockStatic(JwtUtils.class)) {
      jwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      info = service.getSession("ref");
    }
    assertRequest("/v1/auth/enchantedlink/pending-session", PROJECT_BEARER, "{\"pendingRef\":\"ref\"}");
    assertEquals(1700000000, info.getSessionExpiration());
    assertEquals(Collections.singletonMap("plan", "gold"), info.getClaims());
    assertEquals(Collections.singletonMap("tier", "one"),
        info.getUser().getUserTenants().get(0).getCustomAttributes());
    // Read-only: a tenant reused in a request doesn't send them
    assertFalse(mapper.writeValueAsString(info.getUser().getUserTenants().get(0)).contains("customAttributes"));
  }

  private static LoginOptions loginOptions(boolean stepup) {
    Map<String, Object> claims = new HashMap<>();
    claims.put("claim", 1);
    return LoginOptions.builder().stepup(stepup).customClaims(claims).templateOptions(TEMPLATE_OPTIONS)
        .revokeOtherSessions(true).revokeOtherSessionsTypes(new String[] {"web"}).locale("en").templateId("lt")
        .tenantId("T1").ssoAppId("la").pkceChallenge("Y2hhbGxlbmdl")
        .jwt("not-sent") // read by the OAuth and management JWT methods only
        .build();
  }

  private static String signInBody(String loginId, boolean stepup, String extra) {
    return "{\"loginId\":\"" + loginId + "\",\"redirectUrl\":\"" + MOCK_DOMAIN + "\",\"loginOptions\":{\"stepup\":"
        + stepup + ",\"mfa\":false,\"customClaims\":{\"claim\":1},\"templateOptions\":{\"k\":\"v\"},"
        + "\"revokeOtherSessions\":true,\"revokeOtherSessionsTypes\":[\"web\"],\"locale\":\"en\","
        + "\"templateId\":\"lt\",\"tenantId\":\"T1\",\"ssoAppId\":\"la\",\"pkceChallenge\":\"Y2hhbGxlbmdl\"},"
        + "\"providerId\":\"prov\",\"templateId\":\"tmpl\",\"ssoAppId\":\"app\"" + extra + "}";
  }

  private static EnchantedLinkSignUpUser signUpUser() {
    return EnchantedLinkSignUpUser.builder().loginId("other-login").name("name").givenName("given")
        .middleName("middle").familyName("family").recoveryEmail("recovery@domain.com").recoveryPhone("+15555555556")
        .build();
  }

  private static EnchantedLinkSignUpLoginOptions signUpLoginOptions() {
    return EnchantedLinkSignUpLoginOptions.builder().customClaims(Collections.singletonMap("claim", 1))
        .templateOptions(TEMPLATE_OPTIONS).locale("en").pkceChallenge("Y2hhbGxlbmdl").templateId("lt").tenantId("T1")
        .build();
  }

  // The user's missing email or phone is filled with the login ID
  private static String signUpBody(String contact, String loginId) {
    String contactJson = "\"" + contact + "\":\"" + loginId + "\"";
    return "{\"loginId\":\"" + loginId + "\"," + contactJson + ",\"redirectUrl\":\"" + MOCK_DOMAIN + "\",\"user\":{"
        + contactJson + ",\"loginId\":\"other-login\",\"name\":\"name\",\"givenName\":\"given\","
        + "\"middleName\":\"middle\",\"familyName\":\"family\",\"recoveryEmail\":\"recovery@domain.com\","
        + "\"recoveryPhone\":\"+15555555556\"},\"loginOptions\":{\"customClaims\":{\"claim\":1},"
        + "\"templateOptions\":{\"k\":\"v\"},\"locale\":\"en\",\"pkceChallenge\":\"Y2hhbGxlbmdl\","
        + "\"templateId\":\"lt\",\"tenantId\":\"T1\"},\"providerId\":\"prov\",\"templateId\":\"tmpl\"}";
  }

  private static String updateBody(String contact, String value) {
    return "{\"loginId\":\"login\",\"" + contact + "\":\"" + value + "\",\"redirectUrl\":\"" + MOCK_DOMAIN
        + "\",\"addToLoginIDs\":true,\"onMergeUseExisting\":true,\"templateOptions\":{\"k\":\"v\"},"
        + "\"providerId\":\"prov\",\"templateId\":\"tmpl\",\"locale\":\"en\",\"failOnConflict\":true}";
  }

  private void assertRequest(String expectedPath, String expectedAuth, String expectedBody) throws IOException {
    assertEquals("POST", method);
    assertEquals(expectedPath, path);
    assertEquals(expectedAuth, auth);
    assertEquals(mapper.readTree(expectedBody), mapper.readTree(body));
  }

  private void assertInvalid(String argument, Executable call) {
    assertEquals("The " + argument + " argument is invalid",
        assertThrows(ServerCommonException.class, call).getMessage());
    assertEquals(0, requests);
  }

  private static void assertEmailResponse(EnchantedLinkResponse response) {
    assertEquals(new EnchantedLinkResponse("ref", "42", MOCK_MASKED_EMAIL), response);
  }

  private static void assertPhoneResponse(PhoneEnchantedLinkResponse response) {
    assertEquals(new PhoneEnchantedLinkResponse("ref", "42", MOCK_MASKED_PHONE), response);
  }
}
