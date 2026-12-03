package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_JWT_RESPONSE;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_USER;
import static com.descope.sdk.TestUtils.PROJECT_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.descope.model.otp.AuthenticationVerifyRequestBody;
import com.descope.model.totp.TOTPResponse;
import com.descope.model.user.User;
import com.descope.model.user.response.UserFamily;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.TOTPService;
import com.descope.sdk.mgmt.UserService;
import com.descope.sdk.mgmt.impl.ManagementServiceBuilder;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Base32;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class TotpServiceImplTest {

  private TOTPService totpService;
  private UserService userService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.totpService =
        AuthenticationServiceBuilder.buildServices(client).getTotpService();
    this.userService = ManagementServiceBuilder.buildServices(client).getUserService();
  }

  @Test
  void signUp() {
    User user = new User("someUserName", MOCK_EMAIL, "+910000000000");

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mock(TOTPResponse.class)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      TOTPResponse response = totpService.signUp(MOCK_EMAIL, user);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void signInCode() {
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
        authenticationInfo = totpService.signInCode(MOCK_EMAIL, "123456", new LoginOptions());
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
  @SuppressWarnings("unchecked")
  void signUpWithSsoAppIdAndRecoveryFields() throws Exception {
    User user = User.builder().name("someUserName").email(MOCK_EMAIL)
        .recoveryEmail("recovery@example.com").recoveryPhone("+15555555555").build();
    ApiProxy apiProxy = mock(ApiProxy.class);
    TOTPResponse expected = mock(TOTPResponse.class);
    doReturn(expected).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    TOTPResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      response = authOnlyTotpService().signUp(MOCK_EMAIL, user, "someSsoAppId");
    }
    assertThat(response).isSameAs(expected);
    assertEquals("Bearer " + PROJECT_ID, authHeader.get());
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(TOTPResponse.class));
    assertEquals("/v1/auth/totp/signup", uri.getValue().getPath());
    JsonNode json = toJson(body.getValue());
    assertEquals(MOCK_EMAIL, json.get("loginId").asText());
    assertEquals("someSsoAppId", json.get("ssoAppId").asText());
    assertEquals("someUserName", json.get("user").get("name").asText());
    assertEquals("recovery@example.com", json.get("user").get("recoveryEmail").asText());
    assertEquals("+15555555555", json.get("user").get("recoveryPhone").asText());
  }

  @Test
  void signUpOmitsUnsetNewFields() throws Exception {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mock(TOTPResponse.class)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      totpService.signUp(MOCK_EMAIL, new User("someUserName", MOCK_EMAIL, null));
    }
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(any(), body.capture(), eq(TOTPResponse.class));
    JsonNode json = toJson(body.getValue());
    assertThat(json.has("ssoAppId")).isFalse();
    assertThat(json.get("user").has("recoveryEmail")).isFalse();
    assertThat(json.get("user").has("recoveryPhone")).isFalse();
  }

  @Test
  void signUpWithSsoAppIdForEmptyLoginId() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ServerCommonException thrown = assertThrows(ServerCommonException.class,
          () -> totpService.signUp("", MOCK_USER, "someSsoAppId"));
      assertEquals("The loginId argument is invalid", thrown.getMessage());
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void signInCodeWithNewLoginOptionsAndResponseFields() throws Exception {
    JWTResponse jwtResponse = mapper().readValue("{"
        + "\"sessionJwt\":\"" + MOCK_JWT_RESPONSE.getSessionJwt() + "\","
        + "\"refreshJwt\":\"" + MOCK_JWT_RESPONSE.getRefreshJwt() + "\","
        + "\"sessionExpiration\":100,\"externalToken\":\"et\",\"claims\":{\"c\":\"v\"},"
        + "\"tenantSSOID\":\"ssoid\",\"trustedDeviceJwt\":\"tdj\",\"nextRefreshSeconds\":200,"
        + "\"cookieName\":\"cn\",\"sessionCookieName\":\"scn\",\"sessionCookieDomain\":\"scd\","
        + "\"knownDeviceJwt\":\"kdj\",\"externalPasskey\":true,"
        + "\"user\":{\"userId\":\"u1\",\"loginIds\":[\"l1\"],\"externalIds\":[\"e1\"],\"webauthn\":true,"
        + "\"password\":true,\"SCIM\":true,\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,"
        + "\"consentExpiration\":300,\"recoveryEmail\":\"re\",\"verifiedRecoveryEmail\":true,"
        + "\"recoveryPhone\":\"rp\",\"verifiedRecoveryPhone\":true,\"modifiedTime\":400,\"roleIds\":[\"r1\"],"
        + "\"recoveryCodes\":true,\"dependent\":true,\"userFamilies\":[{\"familyId\":\"f1\","
        + "\"roleNames\":[\"fr\"],\"permissions\":[\"fp\"],\"familyScopedAttributes\":{\"a\":\"b\"}}],"
        + "\"scimTenantId\":\"st\",\"samlTenantId\":\"sat\",\"oidcTenantId\":\"ot\",\"consentTenantId\":\"ct\","
        + "\"lastLoginTime\":500,\"unknownField\":1},"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"}}",
        JWTResponse.class);
    assertEquals(100, jwtResponse.getSessionExpiration());
    assertEquals("et", jwtResponse.getExternalToken());
    assertEquals("v", jwtResponse.getClaims().get("c"));
    assertEquals("ssoid", jwtResponse.getTenantSSOID());
    assertEquals("tdj", jwtResponse.getTrustedDeviceJwt());
    assertEquals(200, jwtResponse.getNextRefreshSeconds());
    assertEquals("cn", jwtResponse.getCookieName());
    assertEquals("scn", jwtResponse.getSessionCookieName());
    assertEquals("scd", jwtResponse.getSessionCookieDomain());
    assertEquals("kdj", jwtResponse.getKnownDeviceJwt());
    assertEquals(Boolean.TRUE, jwtResponse.getExternalPasskey());

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
        .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    LoginOptions loginOptions = LoginOptions.builder().ssoAppId("someSsoAppId")
        .pkceChallenge("challenge".getBytes(StandardCharsets.UTF_8)).build();
    AtomicReference<String> authHeader = new AtomicReference<>();
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.compareAndSet(null, ((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        info = authOnlyTotpService().signInCode(MOCK_EMAIL, "123456", loginOptions);
      }
    }
    assertEquals("Bearer " + PROJECT_ID, authHeader.get());
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(JWTResponse.class));
    assertEquals("/v1/auth/totp/verify", uri.getValue().getPath());
    JsonNode json = toJson(body.getValue());
    assertEquals(MOCK_EMAIL, json.get("loginId").asText());
    assertEquals("123456", json.get("code").asText());
    assertEquals("someSsoAppId", json.get("loginOptions").get("ssoAppId").asText());
    assertEquals("Y2hhbGxlbmdl", json.get("loginOptions").get("pkceChallenge").asText());

    UserResponse user = info.getUser();
    assertEquals(Arrays.asList("e1"), user.getExternalIds());
    assertEquals(Boolean.TRUE, user.getWebauthn());
    assertEquals(Boolean.TRUE, user.getPassword());
    assertEquals(Boolean.TRUE, user.getSCIM());
    assertEquals(Boolean.TRUE, user.getPush());
    assertEquals(Arrays.asList("p1"), user.getPermissions());
    assertEquals(Boolean.TRUE, user.getOIDC());
    assertEquals(300L, user.getConsentExpiration());
    assertEquals("re", user.getRecoveryEmail());
    assertEquals(Boolean.TRUE, user.getVerifiedRecoveryEmail());
    assertEquals("rp", user.getRecoveryPhone());
    assertEquals(Boolean.TRUE, user.getVerifiedRecoveryPhone());
    assertEquals(400L, user.getModifiedTime());
    assertEquals(Arrays.asList("r1"), user.getRoleIds());
    assertEquals(Boolean.TRUE, user.getRecoveryCodes());
    assertEquals(Boolean.TRUE, user.getDependent());
    UserFamily family = user.getUserFamilies().get(0);
    assertEquals("f1", family.getFamilyId());
    assertEquals(Arrays.asList("fr"), family.getRoleNames());
    assertEquals(Arrays.asList("fp"), family.getPermissions());
    assertEquals("b", family.getFamilyScopedAttributes().get("a"));
    assertEquals("st", user.getScimTenantId());
    assertEquals("sat", user.getSamlTenantId());
    assertEquals("ot", user.getOidcTenantId());
    assertEquals("ct", user.getConsentTenantId());
    assertEquals(500L, user.getLastLoginTime());
    IDPResponse idp = info.getIdpResponse();
    assertEquals("sr", idp.getSamlResponse());
    assertEquals("sgu", idp.getSamlGeneratedUser());
    assertEquals("sgr", idp.getSamlGeneratedRoles());
    assertEquals("or", idp.getOidcResponse());
    assertEquals("ogu", idp.getOidcGeneratedUser());
    assertEquals("ogr", idp.getOidcGeneratedRoles());
  }

  @Test
  void signInCodeOmitsUnsetNewLoginOptions() throws Exception {
    JsonNode json = toJson(new AuthenticationVerifyRequestBody(MOCK_EMAIL, "123456", new LoginOptions()));
    assertThat(json.get("loginOptions").has("ssoAppId")).isFalse();
    assertThat(json.get("loginOptions").has("pkceChallenge")).isFalse();
  }

  @Test
  void signInCodeParsesNullAndMissingNewFields() throws Exception {
    JWTResponse jwtResponse = mapper().readValue(
        "{\"claims\":null,\"user\":{\"userFamilies\":null},\"idpResponse\":null}", JWTResponse.class);
    assertThat(jwtResponse.getClaims()).isNull();
    assertThat(jwtResponse.getTenantSSOID()).isNull();
    assertThat(jwtResponse.getUser().getUserFamilies()).isNull();
    assertThat(jwtResponse.getUser().getSCIM()).isNull();
    assertThat(jwtResponse.getIdpResponse()).isNull();
  }

  private static TOTPService authOnlyTotpService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return AuthenticationServiceBuilder.buildServices(client).getTotpService();
  }

  private static ObjectMapper mapper() {
    return new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .setSerializationInclusion(Include.NON_NULL);
  }

  private static JsonNode toJson(Object body) throws Exception {
    return mapper().readTree(mapper().writeValueAsString(body));
  }

  @Test
  void testUpdateUserForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> totpService.updateUser(null));

    assertNotNull(thrown);
    assertEquals("The loginId argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mock(TOTPResponse.class)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      TOTPResponse updateUserEmail = totpService.updateUser(MOCK_EMAIL);
      assertNotNull(updateUserEmail);
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() throws Exception {
    String loginId = TestUtils.getRandomName("u-");
    TOTPResponse response = totpService.signUp(loginId, MOCK_USER);
    assertNotNull(response);
    assertThat(response.getKey()).isNotBlank();
    assertThat(response.getImage()).isNotBlank();
    assertThat(response.getProvisioningURL()).isNotBlank();
    String code = generate(response.getKey(), Math.floorDiv(Instant.now().getEpochSecond(), 30));
    assertNotNull(totpService.signInCode(loginId, code, null));
    userService.delete(loginId);
  }

  private String generate(String key, long counter) throws Exception {
    byte[] hash = generateHash(key, counter);
    return getDigitsFromHash(hash);
  }

  private byte[] generateHash(String key, long counter) throws Exception {
    byte[] data = new byte[8];
    long value = counter;
    for (int i = 8; i-- > 0; value >>>= 8) {
      data[i] = (byte) value;
    }
    // Create a HMAC-SHA1 signing key from the shared key
    Base32 base32 = new Base32();
    byte[] decodedKey = base32.decode(key);
    SecretKeySpec signKey = new SecretKeySpec(decodedKey, "HmacSHA1");
    Mac mac = Mac.getInstance("HmacSHA1");
    mac.init(signKey);

    // Create a hash of the counter value
    return mac.doFinal(data);
  }

  private String getDigitsFromHash(byte[] hash) {
    int digits = 6;
    int offset = hash[hash.length - 1] & 0xF;
    long truncatedHash = 0;
    for (int i = 0; i < 4; ++i) {
      truncatedHash <<= 8;
      truncatedHash |= (hash[offset + i] & 0xFF);
    }
    truncatedHash &= 0x7FFFFFFF;
    truncatedHash %= Math.pow(10, digits);
    // Left pad with 0s for a n-digit code
    return String.format("%0" + digits + "d", truncatedHash);
  }
}
