package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_MASKED_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_MASKED_PHONE;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.PROJECT_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.magiclink.response.MaskedPhoneRes;
import com.descope.model.otp.OTPOperationResponse;
import com.descope.model.otp.OTPSignInOptions;
import com.descope.model.otp.OTPSignUpOptions;
import com.descope.model.otp.OTPUpdateOptions;
import com.descope.model.user.User;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.auth.OTPService;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

// OTP requests and responses as the spec names them
public class OTPServiceWireFormatTest {

  private static final ObjectMapper WRITER = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
  private static final ObjectMapper READER =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
  private static final String AUTH_MANAGEMENT_KEY = "some-auth-management-key";
  private static final String REFRESH_JWT = "some-refresh-jwt";
  private static final String PHONE = "+12025550100";
  private static final String EMAIL = "user@example.com";

  private static final class Sent<R> {
    private String authorization;
    private URI uri;
    private JsonNode body;
    private R result;
  }

  private static OTPService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .authManagementKey(AUTH_MANAGEMENT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return AuthenticationServiceBuilder.buildServices(client).getOtpService();
  }

  @SuppressWarnings("unchecked")
  private static <R> Sent<R> send(Object response, Function<OTPService, R> call) {
    OTPService otpService = service();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    Sent<R> sent = new Sent<>();
    AtomicReference<String> authorization = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authorization.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      sent.result = call.apply(otpService);
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(OTPOperationResponse.class));
    sent.authorization = authorization.get();
    sent.uri = uri.getValue();
    sent.body = WRITER.valueToTree(body.getValue());
    return sent;
  }

  private static void assertRejected(Function<OTPService, Object> call, String argument) {
    OTPService otpService = service();
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertThatThrownBy(() -> call.apply(otpService))
          .isInstanceOf(ServerCommonException.class)
          .hasMessage("The " + argument + " argument is invalid");
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  private static OTPOperationResponse phoneResponse() {
    return new OTPOperationResponse(null, MOCK_MASKED_PHONE, 3);
  }

  private static LoginOptions loginOptions() {
    return LoginOptions.builder()
        .ssoAppId("app1")
        .pkceChallenge("challenge".getBytes(StandardCharsets.UTF_8))
        .tenantId("t1")
        .build();
  }

  private static OTPSignInOptions signInOptions() {
    return OTPSignInOptions.builder().providerId("p1").ssoAppId("app2").useRecovery(true).build();
  }

  private static void assertSignInBody(JsonNode body) {
    assertThat(body.get("loginId").asText()).isEqualTo(PHONE);
    assertThat(body.get("providerId").asText()).isEqualTo("p1");
    assertThat(body.get("ssoAppId").asText()).isEqualTo("app2");
    assertThat(body.get("useRecovery").asBoolean()).isTrue();
    JsonNode options = body.get("loginOptions");
    assertThat(options.get("ssoAppId").asText()).isEqualTo("app1");
    assertThat(options.get("pkceChallenge").asText()).isEqualTo("Y2hhbGxlbmdl");
    assertThat(options.get("tenantId").asText()).isEqualTo("t1");
  }

  private static void assertPhoneResult(OTPOperationResponse result) {
    assertThat(result.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
    assertThat(result.getVerificationAttempts()).isEqualTo(3);
  }

  @Test
  void testSignInWithOptions() {
    Sent<OTPOperationResponse> sent = send(phoneResponse(),
        s -> s.signIn(DeliveryMethod.IM, PHONE, loginOptions(), null, signInOptions()));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/auth/otp/signin/im");
    assertThat(sent.authorization).isEqualTo("Bearer " + PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY);
    assertSignInBody(sent.body);
    assertPhoneResult(sent.result);
  }

  @Test
  void testSignInWithOptionsMfaSendsRefreshJwt() {
    LoginOptions options = loginOptions();
    options.setMfa(true);
    Sent<OTPOperationResponse> sent = send(new OTPOperationResponse(MOCK_MASKED_EMAIL, null, 2),
        s -> s.signIn(DeliveryMethod.EMAIL, EMAIL, options, REFRESH_JWT, null));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/auth/otp/signin/email");
    assertThat(sent.authorization).isEqualTo("Bearer " + PROJECT_ID + ":" + REFRESH_JWT + ":" + AUTH_MANAGEMENT_KEY);
    assertThat(sent.body.get("loginOptions").get("mfa").asBoolean()).isTrue();
    assertThat(sent.body.has("providerId")).isFalse();
    assertThat(sent.result.getMaskedEmail()).isEqualTo(MOCK_MASKED_EMAIL);
    assertThat(sent.result.getVerificationAttempts()).isEqualTo(2);
  }

  @Test
  void testSignInWithOptionsChecks() {
    assertRejected(s -> s.signIn(DeliveryMethod.SMS, "", null, null, null), "Login ID");
    assertRejected(s -> s.signIn(null, PHONE, null, null, null), "Method");
    assertRejected(s -> s.signIn(DeliveryMethod.SMS, PHONE, LoginOptions.builder().stepup(true).build(), null,
        null), "refreshToken");
  }

  @Test
  void testSignUpOrInWithOptions() {
    Sent<OTPOperationResponse> sent = send(phoneResponse(),
        s -> s.signUpOrIn(DeliveryMethod.WHATSAPP, PHONE, loginOptions(), null, signInOptions()));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/auth/otp/signup-in/whatsapp");
    assertThat(sent.authorization).isEqualTo("Bearer " + PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY);
    assertSignInBody(sent.body);
    assertPhoneResult(sent.result);
  }

  @Test
  void testSignUpOrInWithOptionsChecks() {
    assertRejected(s -> s.signUpOrIn(DeliveryMethod.IM, "", null, null, null), "Login ID");
    assertRejected(s -> s.signUpOrIn(null, PHONE, null, null, null), "Method");
    assertRejected(s -> s.signUpOrIn(DeliveryMethod.IM, PHONE, LoginOptions.builder().mfa(true).build(), null,
        null), "refreshToken");
  }

  @Test
  void testSignUpWithOptions() {
    User user = User.builder().name("n").phone(PHONE).recoveryEmail("r@example.com").recoveryPhone("+12025550101")
        .build();
    SignUpOptions signUpOptions = SignUpOptions.builder()
        .templateOptions(Collections.singletonMap("k", "v"))
        .locale("en")
        .pkceChallenge("challenge".getBytes(StandardCharsets.UTF_8))
        .templateId("lt1")
        .tenantId("t1")
        .build();
    OTPSignUpOptions otpSignUpOptions = OTPSignUpOptions.builder().providerId("p1").templateId("tt1").build();
    Sent<OTPOperationResponse> sent = send(phoneResponse(),
        s -> s.signUp(DeliveryMethod.IM, PHONE, user, signUpOptions, otpSignUpOptions));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/auth/otp/signup/im");
    assertThat(sent.authorization).isEqualTo("Bearer " + PROJECT_ID + ":" + AUTH_MANAGEMENT_KEY);
    JsonNode body = sent.body;
    assertThat(body.get("loginId").asText()).isEqualTo(PHONE);
    assertThat(body.get("phone").asText()).isEqualTo(PHONE);
    assertThat(body.get("providerId").asText()).isEqualTo("p1");
    assertThat(body.get("templateId").asText()).isEqualTo("tt1");
    assertThat(body.get("user").get("recoveryEmail").asText()).isEqualTo("r@example.com");
    assertThat(body.get("user").get("recoveryPhone").asText()).isEqualTo("+12025550101");
    JsonNode options = body.get("loginOptions");
    assertThat(options.get("templateOptions").get("k").asText()).isEqualTo("v");
    assertThat(options.get("locale").asText()).isEqualTo("en");
    assertThat(options.get("pkceChallenge").asText()).isEqualTo("Y2hhbGxlbmdl");
    assertThat(options.get("templateId").asText()).isEqualTo("lt1");
    assertThat(options.get("tenantId").asText()).isEqualTo("t1");
    assertPhoneResult(sent.result);
  }

  @Test
  void testSignUpWithOptionsSendsWhatsAppAsPhone() {
    Sent<OTPOperationResponse> sent = send(phoneResponse(),
        s -> s.signUp(DeliveryMethod.WHATSAPP, PHONE, User.builder().phone(PHONE).build(), null, null));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/auth/otp/signup/whatsapp");
    assertThat(sent.body.get("phone").asText()).isEqualTo(PHONE);
    assertThat(sent.body.has("whatsApp")).isFalse();
  }

  @Test
  void testSignUpWithOptionsChecks() {
    User user = User.builder().phone(PHONE).build();
    assertRejected(s -> s.signUp(DeliveryMethod.IM, "", user, null, null), "Login ID");
    assertRejected(s -> s.signUp(null, PHONE, user, null, null), "Method");
    assertRejected(s -> s.signUp(DeliveryMethod.IM, "abc", User.builder().phone("abc").build(), null, null),
        "user.phone");
    assertRejected(s -> s.signUp(DeliveryMethod.EMAIL, "abc", null, null, null), "user.email");
  }

  private static OTPUpdateOptions updateOptions() {
    return OTPUpdateOptions.builder()
        .providerId("p1")
        .templateId("tt1")
        .locale("en")
        .failOnConflict(true)
        .mfa(true)
        .build();
  }

  private static void assertUpdateBody(JsonNode body) {
    assertThat(body.get("providerId").asText()).isEqualTo("p1");
    assertThat(body.get("templateId").asText()).isEqualTo("tt1");
    assertThat(body.get("locale").asText()).isEqualTo("en");
    assertThat(body.get("failOnConflict").asBoolean()).isTrue();
    assertThat(body.get("mfa").asBoolean()).isTrue();
  }

  @Test
  void testUpdateUserEmailWithOptions() {
    Sent<OTPOperationResponse> sent = send(new OTPOperationResponse(MOCK_MASKED_EMAIL, null, 4),
        s -> s.updateUserEmail("u1", EMAIL, REFRESH_JWT, null, null, updateOptions()));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/auth/otp/update/email");
    assertThat(sent.authorization).isEqualTo("Bearer " + PROJECT_ID + ":" + REFRESH_JWT + ":" + AUTH_MANAGEMENT_KEY);
    assertThat(sent.body.get("loginId").asText()).isEqualTo("u1");
    assertThat(sent.body.get("email").asText()).isEqualTo(EMAIL);
    assertUpdateBody(sent.body);
    assertThat(sent.result.getMaskedEmail()).isEqualTo(MOCK_MASKED_EMAIL);
    assertThat(sent.result.getVerificationAttempts()).isEqualTo(4);
  }

  @Test
  void testUpdateUserEmailWithoutOptionsOmitsNewFields() {
    Sent<OTPOperationResponse> sent = send(new OTPOperationResponse(MOCK_MASKED_EMAIL, null, 4),
        s -> s.updateUserEmail("u1", EMAIL, REFRESH_JWT, null, null, null));
    assertThat(sent.body.has("providerId")).isFalse();
    assertThat(sent.body.has("mfa")).isFalse();
    assertThat(sent.body.has("failOnConflict")).isFalse();
  }

  @Test
  void testUpdateUserEmailWithOptionsChecks() {
    assertRejected(s -> s.updateUserEmail("", EMAIL, REFRESH_JWT, null, null, null), "Login ID");
    assertRejected(s -> s.updateUserEmail("u1", "abc", REFRESH_JWT, null, null, null), "Email");
    assertRejected(s -> s.updateUserEmail("u1", EMAIL, "", null, null, null), "Refresh Token");
  }

  @Test
  void testUpdateUserPhoneWithOptions() {
    Sent<OTPOperationResponse> sent = send(phoneResponse(),
        s -> s.updateUserPhone(DeliveryMethod.IM, "u1", PHONE, REFRESH_JWT, null, null, updateOptions()));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/auth/otp/update/phone/im");
    assertThat(sent.authorization).isEqualTo("Bearer " + PROJECT_ID + ":" + REFRESH_JWT + ":" + AUTH_MANAGEMENT_KEY);
    assertThat(sent.body.get("loginId").asText()).isEqualTo("u1");
    assertThat(sent.body.get("phone").asText()).isEqualTo(PHONE);
    assertUpdateBody(sent.body);
    assertPhoneResult(sent.result);
  }

  @Test
  void testUpdateUserPhoneWithOptionsChecks() {
    assertRejected(s -> s.updateUserPhone(DeliveryMethod.IM, "", PHONE, REFRESH_JWT, null, null, null), "Login ID");
    assertRejected(s -> s.updateUserPhone(DeliveryMethod.IM, "u1", "abc", REFRESH_JWT, null, null, null), "Phone");
    assertRejected(s -> s.updateUserPhone(DeliveryMethod.EMAIL, "u1", PHONE, REFRESH_JWT, null, null, null),
        "Method");
    assertRejected(s -> s.updateUserPhone(DeliveryMethod.IM, "u1", PHONE, "", null, null, null), "Refresh Token");
  }

  @Test
  void testExistingMethodsAcceptIM() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new MaskedPhoneRes(MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    OTPService otpService = service();
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertThat(otpService.signIn(DeliveryMethod.IM, PHONE, null)).isEqualTo(MOCK_MASKED_PHONE);
      assertThat(otpService.signUpOrIn(DeliveryMethod.IM, PHONE)).isEqualTo(MOCK_MASKED_PHONE);
      assertThat(otpService.signUp(DeliveryMethod.IM, PHONE, User.builder().phone(PHONE).build()))
          .isEqualTo(MOCK_MASKED_PHONE);
      assertThat(otpService.updateUserPhone(DeliveryMethod.IM, "u1", PHONE, REFRESH_JWT, null))
          .isEqualTo(MOCK_MASKED_PHONE);
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy, times(4)).post(uri.capture(), body.capture(), any());
    assertThat(uri.getAllValues()).extracting(URI::getPath).containsExactly("/v1/auth/otp/signin/im",
        "/v1/auth/otp/signup-in/im", "/v1/auth/otp/signup/im", "/v1/auth/otp/update/phone/im");
    JsonNode signUpBody = WRITER.valueToTree(body.getAllValues().get(2));
    assertThat(signUpBody.get("phone").asText()).isEqualTo(PHONE);
  }

  @Test
  void testVerifyCodeReadsFullResponse() throws Exception {
    String json = "{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"sessionExpiration\":100,"
        + "\"externalToken\":\"et\",\"claims\":{\"c\":\"v\"},\"tenantSSOID\":\"sso1\","
        + "\"trustedDeviceJwt\":\"td\",\"nextRefreshSeconds\":60,\"cookieName\":\"DSR\","
        + "\"sessionCookieName\":\"DS\",\"sessionCookieDomain\":\"example.com\",\"knownDeviceJwt\":\"kd\","
        + "\"externalPasskey\":true,"
        + "\"user\":{\"userId\":\"u1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,\"SCIM\":true,"
        + "\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":5,"
        + "\"recoveryEmail\":\"r@example.com\",\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"+12025550101\","
        + "\"verifiedRecoveryPhone\":true,\"modifiedTime\":7,\"roleIds\":[\"r1\"],\"recoveryCodes\":true,"
        + "\"dependent\":true,\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"rn\"],"
        + "\"permissions\":[\"fp\"],\"familyScopedAttributes\":{\"a\":\"b\"}}],\"scimTenantId\":\"t1\","
        + "\"samlTenantId\":\"t2\",\"oidcTenantId\":\"t3\",\"consentTenantId\":\"t4\",\"lastLoginTime\":9},"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"su\",\"samlGeneratedRoles\":\"sg\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ou\",\"oidcGeneratedRoles\":\"og\"}}";
    JWTResponse jwtResponse = READER.readValue(json, JWTResponse.class);
    OTPService otpService = service();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());
    doReturn(new SigningKeysResponse(Arrays.asList(MOCK_SIGNING_KEY)))
        .when(apiProxy).get(any(), eq(SigningKeysResponse.class));
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        info = otpService.verifyCode(DeliveryMethod.IM, PHONE, "123456");
      }
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), body.capture(), eq(JWTResponse.class));
    assertThat(uri.getValue().getPath()).isEqualTo("/v1/auth/otp/verify/im");
    JsonNode sentBody = WRITER.valueToTree(body.getValue());
    assertThat(sentBody.get("loginId").asText()).isEqualTo(PHONE);
    assertThat(sentBody.get("code").asText()).isEqualTo("123456");

    assertThat(info.getSessionExpiration()).isEqualTo(100);
    assertThat(info.getExternalToken()).isEqualTo("et");
    assertThat(info.getClaims()).containsEntry("c", "v");
    assertThat(info.getTenantSSOID()).isEqualTo("sso1");
    assertThat(info.getTrustedDeviceJwt()).isEqualTo("td");
    assertThat(info.getNextRefreshSeconds()).isEqualTo(60);
    assertThat(info.getCookieName()).isEqualTo("DSR");
    assertThat(info.getSessionCookieName()).isEqualTo("DS");
    assertThat(info.getSessionCookieDomain()).isEqualTo("example.com");
    assertThat(info.getKnownDeviceJwt()).isEqualTo("kd");
    assertThat(info.getExternalPasskey()).isTrue();

    UserResponse user = info.getUser();
    assertThat(user.getExternalIds()).containsExactly("e1");
    assertThat(user.getWebauthn()).isTrue();
    assertThat(user.getPassword()).isTrue();
    assertThat(user.getSCIM()).isTrue();
    assertThat(user.getPush()).isTrue();
    assertThat(user.getPermissions()).containsExactly("p1");
    assertThat(user.getOIDC()).isTrue();
    assertThat(user.getConsentExpiration()).isEqualTo(5);
    assertThat(user.getRecoveryEmail()).isEqualTo("r@example.com");
    assertThat(user.getVerifiedRecoveryEmail()).isTrue();
    assertThat(user.getRecoveryPhone()).isEqualTo("+12025550101");
    assertThat(user.getVerifiedRecoveryPhone()).isTrue();
    assertThat(user.getModifiedTime()).isEqualTo(7L);
    assertThat(user.getRoleIds()).containsExactly("r1");
    assertThat(user.getRecoveryCodes()).isTrue();
    assertThat(user.getDependent()).isTrue();
    assertThat(user.getUserFamilies()).hasSize(1);
    assertThat(user.getUserFamilies().get(0).getFamilyId()).isEqualTo("f1");
    assertThat(user.getUserFamilies().get(0).getRoleNames()).containsExactly("rn");
    assertThat(user.getUserFamilies().get(0).getPermissions()).containsExactly("fp");
    assertThat(user.getUserFamilies().get(0).getFamilyScopedAttributes()).containsEntry("a", "b");
    assertThat(user.getScimTenantId()).isEqualTo("t1");
    assertThat(user.getSamlTenantId()).isEqualTo("t2");
    assertThat(user.getOidcTenantId()).isEqualTo("t3");
    assertThat(user.getConsentTenantId()).isEqualTo("t4");
    assertThat(user.getLastLoginTime()).isEqualTo(9L);

    assertThat(info.getIdpResponse().getSamlResponse()).isEqualTo("sr");
    assertThat(info.getIdpResponse().getSamlGeneratedUser()).isEqualTo("su");
    assertThat(info.getIdpResponse().getSamlGeneratedRoles()).isEqualTo("sg");
    assertThat(info.getIdpResponse().getOidcResponse()).isEqualTo("or");
    assertThat(info.getIdpResponse().getOidcGeneratedUser()).isEqualTo("ou");
    assertThat(info.getIdpResponse().getOidcGeneratedRoles()).isEqualTo("og");
  }

  @Test
  void testOperationResponseReadsSpecKeys() throws Exception {
    OTPOperationResponse phone =
        READER.readValue("{\"maskedPhone\":\"+1***\",\"verificationAttempts\":3}", OTPOperationResponse.class);
    assertThat(phone.getMaskedPhone()).isEqualTo("+1***");
    assertThat(phone.getVerificationAttempts()).isEqualTo(3);
    OTPOperationResponse email =
        READER.readValue("{\"maskedEmail\":\"u***\",\"verificationAttempts\":1}", OTPOperationResponse.class);
    assertThat(email.getMaskedEmail()).isEqualTo("u***");
  }
}
