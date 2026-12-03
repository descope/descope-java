package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_JWT_RESPONSE;
import static com.descope.sdk.TestUtils.MOCK_NAME;
import static com.descope.sdk.TestUtils.MOCK_PHONE;
import static com.descope.sdk.TestUtils.MOCK_PWD;
import static com.descope.sdk.TestUtils.MOCK_REFRESH_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_URL;
import static com.descope.sdk.TestUtils.MOCK_USER;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.IDPResponse;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.password.PasswordPolicy;
import com.descope.model.password.PasswordResetOptions;
import com.descope.model.password.PasswordResetResponse;
import com.descope.model.user.User;
import com.descope.model.user.response.UserFamily;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.PasswordService;
import com.descope.sdk.mgmt.UserService;
import com.descope.sdk.mgmt.impl.ManagementServiceBuilder;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

@SuppressWarnings("unchecked")
public class PasswordServiceImplTest {

  private PasswordService passwordService;
  private UserService userService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.passwordService =
        AuthenticationServiceBuilder.buildServices(client).getPasswordService();
    this.userService = ManagementServiceBuilder.buildServices(client).getUserService();
  }

  @Test
  void testSignupForSuccess() {
    User usr = new User("someUserName", MOCK_EMAIL, "+910000000000");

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
        authenticationInfo = passwordService.signUp(MOCK_EMAIL, usr, MOCK_PWD);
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
  void testSignupForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class, () -> passwordService.signUp("", new User(), MOCK_PWD));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInForSuccess() {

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
        authenticationInfo = passwordService.signIn(MOCK_EMAIL, MOCK_PWD);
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
  void testSignInForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> passwordService.signIn("", MOCK_PWD));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSendPasswordResetForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      passwordService.sendPasswordReset(MOCK_EMAIL, MOCK_URL);
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testSendPasswordResetForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class, () -> passwordService.sendPasswordReset("", MOCK_URL));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testReplaceUserPasswordForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(MOCK_JWT_RESPONSE).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
      .when(apiProxy).get(any(), eq(SigningKeysResponse.class));

    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        AuthenticationInfo authenticationInfo = passwordService.replaceUserPassword(MOCK_EMAIL, MOCK_PWD, MOCK_PWD);
        Assertions.assertThat(authenticationInfo).isNotNull();
        verify(apiProxy, times(1)).post(any(), any(), any());
      }
    }
  }

  @Test
  void testReplaceUserPasswordForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> passwordService.replaceUserPassword("", MOCK_PWD, MOCK_PWD));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPasswordForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any()))
          .thenReturn(apiProxy);
      passwordService.updateUserPassword(MOCK_EMAIL, MOCK_PWD, MOCK_REFRESH_TOKEN);
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testUpdateUserPasswordForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> passwordService.updateUserPassword("", MOCK_PWD, ""));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPasswordForEmptyRefreshToken() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> passwordService.updateUserPassword(MOCK_EMAIL, MOCK_PWD, ""));
    assertNotNull(thrown);
    assertEquals("The Refresh Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testGetPasswordPolicy() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    PasswordPolicy passwordPolicy =
        PasswordPolicy.builder()
            .minLength(8)
            .lowercase(false)
            .nonAlphanumeric(false)
            .number(true)
            .build();
    doReturn(passwordPolicy).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      PasswordPolicy response = passwordService.getPasswordPolicy();
      Assertions.assertThat(response.getMinLength()).isEqualTo(8);
      Assertions.assertThat(response.isNumber()).isTrue();
    }
  }

  @Test
  void testGetPasswordPolicyStrengthScore() throws Exception {
    PasswordPolicy policy = MAPPER.readValue("{\"minLength\":8,\"lowercase\":true,\"uppercase\":true,"
        + "\"number\":true,\"nonAlphanumeric\":true,\"strengthScoreEnabled\":true,\"strengthScore\":3,"
        + "\"unknown\":1}", PasswordPolicy.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(policy).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      PasswordPolicy response = passwordService.getPasswordPolicy();
      assertEquals(8, response.getMinLength());
      assertTrue(response.isLowercase());
      assertTrue(response.isUppercase());
      assertTrue(response.isNumber());
      assertTrue(response.isNonAlphanumeric());
      assertEquals(Boolean.TRUE, response.getStrengthScoreEnabled());
      assertEquals(3, response.getStrengthScore());
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    verify(apiProxy).get(uri.capture(), eq(PasswordPolicy.class));
    assertEquals("/v1/auth/password/policy", uri.getValue().getPath());
  }

  @Test
  void testSignInWithOptions() throws Exception {
    LoginOptions loginOptions = LoginOptions.builder().stepup(true).customClaims(mapOf("k", "v"))
        .templateOptions(mapOf("t", "o")).revokeOtherSessions(true).revokeOtherSessionsTypes(new String[] {"web"})
        .locale("en").templateId("tid").build();
    Sent sent = send(fullJwtResponse(),
        s -> s.signIn(MOCK_EMAIL, MOCK_PWD, "app1", loginOptions, MOCK_REFRESH_TOKEN));
    assertEquals("/v1/auth/password/signin", sent.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN, sent.auth);
    Map<String, Object> body = toMap(sent.body);
    assertEquals(MOCK_EMAIL, body.get("loginId"));
    assertEquals(MOCK_PWD, body.get("password"));
    assertEquals("app1", body.get("ssoAppId"));
    Map<String, Object> sentOptions = (Map<String, Object>) body.get("loginOptions");
    assertEquals(true, sentOptions.get("stepup"));
    assertEquals(mapOf("k", "v"), sentOptions.get("customClaims"));
    assertEquals(mapOf("t", "o"), sentOptions.get("templateOptions"));
    assertEquals(true, sentOptions.get("revokeOtherSessions"));
    assertEquals(Arrays.asList("web"), sentOptions.get("revokeOtherSessionsTypes"));
    assertEquals("en", sentOptions.get("locale"));
    assertEquals("tid", sentOptions.get("templateId"));
    assertFullAuthenticationInfo((AuthenticationInfo) sent.result);
  }

  @Test
  void testSignInWithOptionsSendsAuthManagementKeyLast() throws Exception {
    LoginOptions loginOptions = LoginOptions.builder().mfa(true).build();
    Sent sent = send("some-auth-management-key", fullJwtResponse(),
        s -> s.signIn(MOCK_EMAIL, MOCK_PWD, null, loginOptions, MOCK_REFRESH_TOKEN));
    assertEquals("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN + ":some-auth-management-key", sent.auth);
    Sent plain = send("some-auth-management-key", fullJwtResponse(),
        s -> s.signIn(MOCK_EMAIL, MOCK_PWD, null, null, null));
    assertEquals("Bearer " + PROJECT_ID + ":some-auth-management-key", plain.auth);
    Map<String, Object> body = toMap(plain.body);
    assertFalse(body.containsKey("ssoAppId"));
    assertFalse(body.containsKey("loginOptions"));
  }

  @Test
  void testSignInStepUpWithoutRefreshToken() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> passwordService.signIn(MOCK_EMAIL, MOCK_PWD, null, LoginOptions.builder().stepup(true).build(), null));
    assertEquals("The refreshToken argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignInWithOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> passwordService.signIn("", MOCK_PWD, null, null, null));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSignUpWithOptions() throws Exception {
    User user = User.builder().name(MOCK_NAME).email(MOCK_EMAIL).recoveryEmail("r@example.com")
        .recoveryPhone("+15555555555").build();
    SignUpOptions options = SignUpOptions.builder().customClaims(mapOf("k", "v"))
        .templateOptions(mapOf("t", "o")).build();
    Sent sent = send(fullJwtResponse(), s -> s.signUp(MOCK_EMAIL, user, MOCK_PWD, options));
    assertEquals("/v1/auth/password/signup", sent.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID, sent.auth);
    Map<String, Object> body = toMap(sent.body);
    assertEquals(MOCK_EMAIL, body.get("loginId"));
    assertEquals(MOCK_PWD, body.get("password"));
    Map<String, Object> sentUser = (Map<String, Object>) body.get("user");
    assertEquals(MOCK_NAME, sentUser.get("name"));
    assertEquals("r@example.com", sentUser.get("recoveryEmail"));
    assertEquals("+15555555555", sentUser.get("recoveryPhone"));
    Map<String, Object> sentOptions = (Map<String, Object>) body.get("loginOptions");
    assertEquals(mapOf("k", "v"), sentOptions.get("customClaims"));
    assertEquals(mapOf("t", "o"), sentOptions.get("templateOptions"));
    assertFullAuthenticationInfo((AuthenticationInfo) sent.result);
  }

  @Test
  void testSignUpWithOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> passwordService.signUp("", null, MOCK_PWD, null));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testReplaceUserPasswordWithRevoke() throws Exception {
    Sent sent = send(fullJwtResponse(),
        s -> s.replaceUserPassword(MOCK_EMAIL, MOCK_PWD, MOCK_PWD + "1", true, Arrays.asList("web")));
    assertEquals("/v1/auth/password/replace", sent.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID, sent.auth);
    Map<String, Object> body = toMap(sent.body);
    assertEquals(MOCK_EMAIL, body.get("loginId"));
    assertEquals(MOCK_PWD, body.get("oldPassword"));
    assertEquals(MOCK_PWD + "1", body.get("newPassword"));
    assertEquals(true, body.get("revokeOtherSessions"));
    assertEquals(Arrays.asList("web"), body.get("revokeOtherSessionsTypes"));
    assertFullAuthenticationInfo((AuthenticationInfo) sent.result);
  }

  @Test
  void testReplaceUserPasswordWithRevokeForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> passwordService.replaceUserPassword("", MOCK_PWD, MOCK_PWD, true, null));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSendPasswordResetWithOptions() throws Exception {
    PasswordResetResponse response = MAPPER.readValue("{\"resetMethod\":\"magiclink\",\"pendingRef\":\"pr\","
        + "\"linkId\":\"l1\",\"maskedEmail\":\"a***@b.com\",\"unknown\":1}", PasswordResetResponse.class);
    PasswordResetOptions options = PasswordResetOptions.builder().providerId("p1").templateId("tid")
        .locale("en").useRecovery(true).build();
    Sent sent = send(response, s -> s.sendPasswordReset(MOCK_EMAIL, MOCK_URL, mapOf("t", "o"), options));
    assertEquals("/v1/auth/password/reset", sent.uri.getPath());
    assertEquals("Bearer " + PROJECT_ID, sent.auth);
    Map<String, Object> body = toMap(sent.body);
    assertEquals(MOCK_EMAIL, body.get("loginId"));
    assertEquals(MOCK_URL, body.get("redirectUrl"));
    assertEquals(mapOf("t", "o"), body.get("templateOptions"));
    assertEquals("p1", body.get("providerId"));
    assertEquals("tid", body.get("templateId"));
    assertEquals("en", body.get("locale"));
    assertEquals(true, body.get("useRecovery"));
    PasswordResetResponse result = (PasswordResetResponse) sent.result;
    assertEquals("magiclink", result.getResetMethod());
    assertEquals("pr", result.getPendingRef());
    assertEquals("l1", result.getLinkId());
    assertEquals("a***@b.com", result.getMaskedEmail());
  }

  @Test
  void testSendPasswordResetWithoutOptions() {
    Sent sent = send(new PasswordResetResponse(), s -> s.sendPasswordReset(MOCK_EMAIL, null, null, null));
    assertEquals(mapOf("loginId", MOCK_EMAIL), toMap(sent.body));
  }

  @Test
  void testSendPasswordResetWithOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> passwordService.sendPasswordReset("", MOCK_URL, null, null));
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  private static final ObjectMapper MAPPER =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  private static JWTResponse fullJwtResponse() throws Exception {
    return MAPPER.readValue("{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"firstSeen\":true,"
        + "\"sessionExpiration\":100,\"externalToken\":\"et\",\"claims\":{\"c\":\"v\"},\"tenantSSOID\":\"T1\","
        + "\"trustedDeviceJwt\":\"td\",\"nextRefreshSeconds\":60,\"cookieName\":\"cn\",\"sessionCookieName\":\"scn\","
        + "\"sessionCookieDomain\":\"d.com\",\"knownDeviceJwt\":\"kd\",\"externalPasskey\":true,\"unknown\":1,"
        + "\"user\":{\"userId\":\"U1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,\"SCIM\":true,"
        + "\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":5,\"recoveryEmail\":\"r@b.com\","
        + "\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"+1\",\"verifiedRecoveryPhone\":true,\"modifiedTime\":6,"
        + "\"roleIds\":[\"R1\"],\"recoveryCodes\":true,\"dependent\":true,\"userFamilies\":[{\"familyId\":\"F1\","
        + "\"roleNames\":[\"rn\"],\"permissions\":[\"fp\"],\"familyScopedAttributes\":{\"a\":\"b\"}}],"
        + "\"scimTenantId\":\"st\",\"samlTenantId\":\"sa\",\"oidcTenantId\":\"ot\",\"consentTenantId\":\"ct\","
        + "\"lastLoginTime\":7},"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"}}", JWTResponse.class);
  }

  private static void assertFullAuthenticationInfo(AuthenticationInfo info) {
    assertNotNull(info.getToken());
    assertNotNull(info.getRefreshToken());
    assertEquals(Boolean.TRUE, info.getFirstSeen());
    assertEquals(100, info.getSessionExpiration());
    assertEquals("et", info.getExternalToken());
    assertEquals(mapOf("c", "v"), info.getClaims());
    assertEquals("T1", info.getTenantSSOID());
    assertEquals("td", info.getTrustedDeviceJwt());
    assertEquals(60, info.getNextRefreshSeconds());
    assertEquals("cn", info.getCookieName());
    assertEquals("scn", info.getSessionCookieName());
    assertEquals("d.com", info.getSessionCookieDomain());
    assertEquals("kd", info.getKnownDeviceJwt());
    assertEquals(Boolean.TRUE, info.getExternalPasskey());
    UserResponse user = info.getUser();
    assertEquals("U1", user.getUserId());
    assertEquals(Arrays.asList("e1"), user.getExternalIds());
    assertEquals(Boolean.TRUE, user.getWebauthn());
    assertEquals(Boolean.TRUE, user.getPassword());
    assertEquals(Boolean.TRUE, user.getSCIM());
    assertEquals(Boolean.TRUE, user.getPush());
    assertEquals(Arrays.asList("p1"), user.getPermissions());
    assertEquals(Boolean.TRUE, user.getOIDC());
    assertEquals(5L, user.getConsentExpiration());
    assertEquals("r@b.com", user.getRecoveryEmail());
    assertEquals(Boolean.TRUE, user.getVerifiedRecoveryEmail());
    assertEquals("+1", user.getRecoveryPhone());
    assertEquals(Boolean.TRUE, user.getVerifiedRecoveryPhone());
    assertEquals(6L, user.getModifiedTime());
    assertEquals(Arrays.asList("R1"), user.getRoleIds());
    assertEquals(Boolean.TRUE, user.getRecoveryCodes());
    assertEquals(Boolean.TRUE, user.getDependent());
    UserFamily family = user.getUserFamilies().get(0);
    assertEquals("F1", family.getFamilyId());
    assertEquals(Arrays.asList("rn"), family.getRoleNames());
    assertEquals(Arrays.asList("fp"), family.getPermissions());
    assertEquals(mapOf("a", "b"), family.getFamilyScopedAttributes());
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

  // Serializes like the API proxy does
  private static final ObjectMapper WRITER = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);

  @SuppressWarnings("unchecked")
  private static Map<String, Object> toMap(Object body) {
    return WRITER.convertValue(body, Map.class);
  }

  /** What one call sent and returned. */
  private static final class Sent {
    private String auth;
    private URI uri;
    private Object body;
    private Object result;
  }

  private static Sent send(Object response, Function<PasswordService, Object> call) {
    return send(null, response, call);
  }

  @SuppressWarnings("unchecked")
  private static Sent send(String authManagementKey, Object response, Function<PasswordService, Object> call) {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .authManagementKey(authManagementKey)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    PasswordService service = AuthenticationServiceBuilder.buildServices(client).getPasswordService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
        .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    Sent sent = new Sent();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        if (sent.auth == null) {
          sent.auth = ((Supplier<String>) inv.getArgument(0)).get();
        }
        return apiProxy;
      });
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      mockedJwtUtils.when(() -> JwtUtils.isJWTRequired(any())).thenCallRealMethod();
      sent.result = call.apply(service);
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), any());
    sent.uri = uri.getValue();
    sent.body = body.getValue();
    return sent;
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() {
    String loginId = TestUtils.getRandomName("u-");
    AuthenticationInfo authInfo = passwordService.signUp(loginId, MOCK_USER, MOCK_PWD);
    UserResponse user = authInfo.getUser();
    assertNotNull(user);
    assertEquals(MOCK_EMAIL, user.getEmail());
    assertEquals(MOCK_NAME, user.getName());
    assertEquals(MOCK_PHONE, user.getPhone());
    assertThat(user.getLoginIds()).containsExactly(loginId);
    assertThat(user.getUserId()).isNotBlank();
    assertEquals("enabled", user.getStatus());
    assertThat(user.getCreatedTime()).isGreaterThan(0);
    assertTrue(authInfo.getFirstSeen());
    assertThat(authInfo.getRefreshToken().getJwt()).isNotBlank();
    authInfo = passwordService.signIn(loginId, MOCK_PWD);
    user = authInfo.getUser();
    assertNotNull(user);
    assertFalse(authInfo.getFirstSeen());
    authInfo = passwordService.replaceUserPassword(loginId, MOCK_PWD, MOCK_PWD + "1");
    assertThat(authInfo.getRefreshToken().getJwt()).isNotBlank();
    authInfo = passwordService.signIn(loginId, MOCK_PWD + "1");
    assertThat(authInfo.getRefreshToken().getJwt()).isNotBlank();
    passwordService.updateUserPassword(
        loginId, MOCK_PWD + "2", authInfo.getRefreshToken().getJwt());
    passwordService.signIn(loginId, MOCK_PWD + "2");
    userService.delete(loginId);
    PasswordPolicy policy = passwordService.getPasswordPolicy();
    assertThat(policy.getMinLength()).isGreaterThan(7);
  }
}
