package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_DOMAIN;
import static com.descope.sdk.TestUtils.MOCK_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_JWT_RESPONSE;
import static com.descope.sdk.TestUtils.MOCK_MASKED_EMAIL;
import static com.descope.sdk.TestUtils.MOCK_MASKED_PHONE;
import static com.descope.sdk.TestUtils.MOCK_PHONE;
import static com.descope.sdk.TestUtils.MOCK_REFRESH_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_SIGNING_KEY;
import static com.descope.sdk.TestUtils.MOCK_TOKEN;
import static com.descope.sdk.TestUtils.MOCK_URL;
import static com.descope.sdk.TestUtils.PROJECT_ID;
import static com.descope.sdk.TestUtils.UPDATE_MOCK_EMAIL;
import static com.descope.utils.CollectionUtils.mapOf;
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
import static org.mockito.Mockito.verify;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.client.Client;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.magiclink.response.Masked;
import com.descope.model.magiclink.response.MaskedEmailRes;
import com.descope.model.magiclink.response.MaskedPhoneRes;
import com.descope.model.user.User;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.MagicLinkTestUserResponse;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.MagicLinkService;
import com.descope.sdk.mgmt.UserService;
import com.descope.sdk.mgmt.impl.ManagementServiceBuilder;
import com.descope.utils.JwtUtils;
import com.descope.utils.UriUtils;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class MagicLinkServiceImplTest {

  private static final ObjectMapper MAPPER =
      new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL);
  private static final String ALL_LOGIN_OPTIONS = "{'stepup':true,'mfa':true,'customClaims':{'k':'v'},"
      + "'templateOptions':{'a':'b'},'revokeOtherSessions':true,'revokeOtherSessionsTypes':['web'],'locale':'en',"
      + "'templateId':'lt','tenantId':'T1','ssoAppId':'la'}";

  private MagicLinkService magicLinkService;
  private UserService userService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.magicLinkService =
        AuthenticationServiceBuilder.buildServices(client).getMagicLinkService();
    this.userService = ManagementServiceBuilder.buildServices(client).getUserService();
  }

  @Test
  void signUp() {
    User user = new User("someUserName", MOCK_EMAIL, "+910000000000");

    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedEmailRes maskedEmailRes = new MaskedEmailRes(MOCK_MASKED_EMAIL);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String signUp = magicLinkService.signUp(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN, user);
      assertThat(signUp).isNotBlank().contains("*");
    }
  }

  @SneakyThrows
  @Test
  void testVerify() {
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
        authenticationInfo = magicLinkService.verify("SomeToken");
      }
    }

    assertThat(authenticationInfo).isNotNull();

    Token sessionToken = authenticationInfo.getToken();
    assertThat(sessionToken).isNotNull();
    assertThat(sessionToken.getJwt()).isNotBlank();
    assertThat(sessionToken.getClaims()).isNotEmpty();
    assertThat(sessionToken.getProjectId()).isEqualTo(PROJECT_ID);

    Token refreshToken = authenticationInfo.getRefreshToken();
    assertThat(refreshToken).isNotNull();
    assertThat(refreshToken.getJwt()).isNotBlank();
    assertThat(refreshToken.getClaims()).isNotEmpty();
    assertThat(refreshToken.getProjectId()).isEqualTo(PROJECT_ID);

    UserResponse user = authenticationInfo.getUser();
    assertThat(user).isNotNull();
    assertThat(user.getUserId()).isNotBlank();
    assertThat(user.getLoginIds()).isNotEmpty();
  }

  @Test
  void signIn() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedEmailRes maskedEmailRes = new MaskedEmailRes(MOCK_MASKED_EMAIL);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String signIn =
          magicLinkService.signIn(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN, null, null);
      assertThat(signIn).isNotBlank().contains("*");
    }
  }

  @Test
  void testSignUpOrInForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedEmailRes maskedEmailRes = new MaskedEmailRes(MOCK_MASKED_EMAIL);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String signUpOrIn =
          magicLinkService.signUpOrIn(DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_DOMAIN);
      assertThat(signUpOrIn).isNotBlank().contains("*");
    }
  }

  @Test
  void testSignUpOrInForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.signUpOrIn(DeliveryMethod.EMAIL, "", MOCK_DOMAIN));

    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyLoginId() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.updateUserEmail("", MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));

    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyEmail() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.updateUserEmail(MOCK_EMAIL, "", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));

    assertNotNull(thrown);
    assertEquals("The Email argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForInvalidEmail() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.updateUserEmail(MOCK_EMAIL, "abc", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));

    assertNotNull(thrown);
    assertEquals("The Email argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyRefreshToken() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> magicLinkService.updateUserEmail(MOCK_EMAIL, MOCK_EMAIL, MOCK_DOMAIN, "", null));

    assertNotNull(thrown);
    assertEquals("The Refresh Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedEmailRes maskedEmailRes = new MaskedEmailRes(MOCK_MASKED_EMAIL);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String updateUserEmail =
          magicLinkService.updateUserEmail(MOCK_EMAIL, UPDATE_MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null);
      assertThat(updateUserEmail).isNotBlank().contains("*");
    }
  }

  @Test
  void testUpdateUserPhoneForLoginID() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                magicLinkService.updateUserPhone(
                    DeliveryMethod.SMS, "", MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPhoneForEmptyPhone() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                magicLinkService.updateUserPhone(
                    DeliveryMethod.SMS, MOCK_EMAIL, "", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertNotNull(thrown);
    assertEquals("The Phone argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPhoneForInvalidPhone() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                magicLinkService.updateUserPhone(
                    DeliveryMethod.SMS, MOCK_EMAIL, "1234E", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertNotNull(thrown);
    assertEquals("The Phone argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPhoneForInvalidMethod() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                magicLinkService.updateUserPhone(
                    DeliveryMethod.EMAIL, MOCK_EMAIL, MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertNotNull(thrown);
    assertEquals("The Method argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserPhoneForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    MaskedPhoneRes maskedEmailRes = new MaskedPhoneRes(MOCK_MASKED_PHONE);
    doReturn(maskedEmailRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String updateUserPhone =
          magicLinkService.updateUserPhone(
            DeliveryMethod.SMS, MOCK_EMAIL, MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null);
      assertThat(updateUserPhone).isNotBlank().contains("X");
    }
  }

  // Runs the call against a mocked proxy and checks the path, Authorization header and JSON body it sends
  @SneakyThrows
  @SuppressWarnings("unchecked")
  private void assertRequest(String path, String auth, String body, Function<MagicLinkService, String> call) {
    ApiProxy apiProxy = mock(ApiProxy.class);
    Masked masked = path.endsWith("email") ? new MaskedEmailRes(MOCK_MASKED_EMAIL)
        : new MaskedPhoneRes(MOCK_MASKED_PHONE);
    doReturn(masked).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      assertThat(call.apply(magicLinkService)).isEqualTo(masked.getMasked());
    }
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> request = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uri.capture(), request.capture(), eq(masked.getClass()));
    assertThat(uri.getValue().getPath()).isEqualTo("/v1/auth/magiclink/" + path);
    assertThat(header.get()).isEqualTo("Bearer " + PROJECT_ID + auth);
    JsonNode sent = MAPPER.readTree(MAPPER.writeValueAsString(request.getValue()));
    if (sent.has("loginOptions")) {
      // Serialized from the LoginOptions.isJWTRequired helper, not a request field
      ((ObjectNode) sent.get("loginOptions")).remove("jwtrequired");
    }
    assertThat(sent).isEqualTo(MAPPER.readTree(body.replace('\'', '"')));
  }

  private static LoginOptions allLoginOptions() {
    return LoginOptions.builder().stepup(true).mfa(true).customClaims(mapOf("k", "v"))
        .templateOptions(mapOf("a", "b")).revokeOtherSessions(true)
        .revokeOtherSessionsTypes(new String[] {"web"}).locale("en").templateId("lt").tenantId("T1")
        .ssoAppId("la").build();
  }

  @Test
  void testSignInWithAllFields() {
    for (DeliveryMethod method : Arrays.asList(DeliveryMethod.EMAIL, DeliveryMethod.SMS, DeliveryMethod.WHATSAPP)) {
      // Step-up and MFA send the refresh token in the bearer
      assertRequest("signin/" + method.getValue(), ":" + MOCK_REFRESH_TOKEN,
          "{'loginId':'u1','redirectUrl':'" + MOCK_DOMAIN + "','loginOptions':" + ALL_LOGIN_OPTIONS
              + ",'providerId':'p','templateId':'t','ssoAppId':'s','useRecovery':true}",
          s -> s.signIn(method, "u1", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, allLoginOptions(), "p", "t", "s", true));
    }
    assertRequest("signin/email", "", "{'loginId':'u1'}",
        s -> s.signIn(DeliveryMethod.EMAIL, "u1", null, null, null, null, null, null, null));
  }

  @Test
  void testSignUpOrInWithAllFields() {
    for (DeliveryMethod method : Arrays.asList(DeliveryMethod.EMAIL, DeliveryMethod.SMS, DeliveryMethod.WHATSAPP)) {
      assertRequest("signup-in/" + method.getValue(), ":" + MOCK_REFRESH_TOKEN,
          "{'loginId':'u1','redirectUrl':'" + MOCK_DOMAIN + "','loginOptions':" + ALL_LOGIN_OPTIONS
              + ",'providerId':'p','templateId':'t','ssoAppId':'s'}",
          s -> s.signUpOrIn(method, "u1", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, allLoginOptions(), "p", "t", "s"));
    }
    assertRequest("signup-in/email", "", "{'loginId':'u1'}",
        s -> s.signUpOrIn(DeliveryMethod.EMAIL, "u1", null, null, null, null, null, null));
  }

  @Test
  void testSignUpWithAllFields() {
    SignUpOptions options = SignUpOptions.builder().customClaims(mapOf("k", "v")).templateOptions(mapOf("a", "b"))
        .locale("en").templateId("lt").tenantId("T1").build();
    User user = User.builder().name("n").email(MOCK_EMAIL).phone(MOCK_PHONE).givenName("g").middleName("m")
        .familyName("f").loginId("u2").recoveryEmail("r@domain.com").recoveryPhone("+15555555556").build();
    String common = "'loginId':'u1','redirectUrl':'" + MOCK_DOMAIN + "','user':{'name':'n','email':'" + MOCK_EMAIL
        + "','phone':'" + MOCK_PHONE + "','givenName':'g','middleName':'m','familyName':'f','loginId':'u2',"
        + "'recoveryEmail':'r@domain.com','recoveryPhone':'+15555555556'},'loginOptions':{'customClaims':{'k':'v'},"
        + "'templateOptions':{'a':'b'},'locale':'en','templateId':'lt','tenantId':'T1'},'providerId':'p',"
        + "'templateId':'t'}";
    assertRequest("signup/email", "", "{'email':'" + MOCK_EMAIL + "'," + common,
        s -> s.signUp(DeliveryMethod.EMAIL, "u1", MOCK_DOMAIN, user, options, "p", "t"));
    for (DeliveryMethod method : Arrays.asList(DeliveryMethod.SMS, DeliveryMethod.WHATSAPP)) {
      assertRequest("signup/" + method.getValue(), "", "{'phone':'" + MOCK_PHONE + "'," + common,
          s -> s.signUp(method, "u1", MOCK_DOMAIN, user, options, "p", "t"));
    }
  }

  @Test
  void testSignUpFallsBackToLoginId() {
    assertRequest("signup/sms", "",
        "{'loginId':'+15555555555','phone':'+15555555555','user':{'phone':'+15555555555'}}",
        s -> s.signUp(DeliveryMethod.SMS, "+15555555555", null, null, null, null, null));
    assertRequest("signup/email", "",
        "{'loginId':'a@b.com','email':'a@b.com','user':{'email':'a@b.com'}}",
        s -> s.signUp(DeliveryMethod.EMAIL, "a@b.com", null, null, null, null, null));
  }

  @Test
  void testUpdateWithAllFields() {
    UpdateOptions options = new UpdateOptions(true, true);
    String common = "'loginId':'u1','redirectUrl':'" + MOCK_DOMAIN + "','addToLoginIDs':true,"
        + "'onMergeUseExisting':true,'templateOptions':{'a':'b'},'providerId':'p','templateId':'t','locale':'en',"
        + "'failOnConflict':true}";
    assertRequest("update/email", ":" + MOCK_REFRESH_TOKEN, "{'email':'" + MOCK_EMAIL + "'," + common,
        s -> s.updateUserEmail("u1", MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, options, mapOf("a", "b"), "p", "t",
            "en", true));
    for (DeliveryMethod method : Arrays.asList(DeliveryMethod.SMS, DeliveryMethod.WHATSAPP)) {
      assertRequest("update/phone/" + method.getValue(), ":" + MOCK_REFRESH_TOKEN,
          "{'phone':'" + MOCK_PHONE + "'," + common,
          s -> s.updateUserPhone(method, "u1", MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, options,
              mapOf("a", "b"), "p", "t", "en", true));
    }
  }

  @Test
  void testExistingOverloadsSendTheSameRequest() {
    String uri = "'URI':'" + MOCK_DOMAIN + "'";
    assertRequest("signin/email", "", "{'loginId':'u1'," + uri + "}",
        s -> s.signIn(DeliveryMethod.EMAIL, "u1", MOCK_DOMAIN, null, null));
    assertRequest("signup-in/sms", "", "{'loginId':'u1'," + uri + "}",
        s -> s.signUpOrIn(DeliveryMethod.SMS, "u1", MOCK_DOMAIN));
    assertRequest("signup/sms", "", "{'loginId':'u1'," + uri + ",'user':{'phone':'" + MOCK_PHONE + "'}}",
        s -> s.signUp(DeliveryMethod.SMS, "u1", MOCK_DOMAIN, User.builder().phone(MOCK_PHONE).build()));
    String flags = ",'addToLoginIDs':false,'onMergeUseExisting':false}";
    assertRequest("update/email", ":" + MOCK_REFRESH_TOKEN,
        "{'loginId':'u1','email':'" + MOCK_EMAIL + "'," + uri + flags,
        s -> s.updateUserEmail("u1", MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
    assertRequest("update/phone/sms", ":" + MOCK_REFRESH_TOKEN,
        "{'loginId':'u1','phone':'" + MOCK_PHONE + "'," + uri + flags,
        s -> s.updateUserPhone(DeliveryMethod.SMS, "u1", MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null));
  }

  private void assertInvalid(String argument, Function<MagicLinkService, String> call) {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> call.apply(magicLinkService));
    assertEquals("The " + argument + " argument is invalid", thrown.getMessage());
  }

  @Test
  void testNewOverloadsValidateArguments() {
    LoginOptions stepup = LoginOptions.builder().stepup(true).build();
    DeliveryMethod email = DeliveryMethod.EMAIL;
    DeliveryMethod sms = DeliveryMethod.SMS;
    assertInvalid("Login ID", s -> s.signIn(email, "", null, null, null, null, null, null, null));
    assertInvalid("token", s -> s.signIn(email, "u1", null, "", stepup, null, null, null, null));
    assertInvalid("Login ID", s -> s.signUpOrIn(email, "", null, null, null, null, null, null));
    assertInvalid("token", s -> s.signUpOrIn(email, "u1", null, "", stepup, null, null, null));
    assertInvalid("Login ID", s -> s.signUp(email, "", null, null, null, null, null));
    assertInvalid("user.email", s -> s.signUp(email, "u1", null, null, null, null, null));
    assertInvalid("user.phone", s -> s.signUp(sms, "u1", null, null, null, null, null));
    assertInvalid("Login ID",
        s -> s.updateUserEmail("", MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, null, null, null, null, null, null));
    assertInvalid("Email",
        s -> s.updateUserEmail("u1", "", null, MOCK_REFRESH_TOKEN, null, null, null, null, null, null));
    assertInvalid("Refresh Token",
        s -> s.updateUserEmail("u1", MOCK_EMAIL, null, "", null, null, null, null, null, null));
    assertInvalid("Login ID",
        s -> s.updateUserPhone(sms, "", MOCK_PHONE, null, MOCK_REFRESH_TOKEN, null, null, null, null, null, null));
    assertInvalid("Phone",
        s -> s.updateUserPhone(sms, "u1", "", null, MOCK_REFRESH_TOKEN, null, null, null, null, null, null));
    assertInvalid("Method",
        s -> s.updateUserPhone(email, "u1", MOCK_PHONE, null, MOCK_REFRESH_TOKEN, null, null, null, null, null, null));
    assertInvalid("Refresh Token",
        s -> s.updateUserPhone(sms, "u1", MOCK_PHONE, null, "", null, null, null, null, null, null));
  }

  @Test
  @SneakyThrows
  void testVerifyReturnsClaimsAndTenantAttributes() {
    JWTResponse response = MAPPER.readValue("{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"sessionExpiration\":123,"
        + "\"claims\":{\"k\":\"v\"},\"user\":{\"userId\":\"U1\",\"userTenants\":[{\"tenantId\":\"T1\","
        + "\"customAttributes\":{\"plan\":\"gold\"}}]}}", JWTResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      info = magicLinkService.verify("SomeToken");
    }
    assertThat(info.getSessionExpiration()).isEqualTo(123);
    assertThat(info.getClaims()).isEqualTo(mapOf("k", "v"));
    assertThat(info.getUser().getUserTenants().get(0).getCustomAttributes()).isEqualTo(mapOf("plan", "gold"));
    // Read-only: not sent back when the tenant is reused in a request
    assertThat(MAPPER.writeValueAsString(info.getUser().getUserTenants().get(0))).doesNotContain("customAttributes");
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() {
    String loginId = TestUtils.getRandomName("u-");
    userService.createTestUser(
        loginId, UserRequest.builder().email(loginId + "@descope.com").build());
    MagicLinkTestUserResponse response =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.EMAIL);
    assertThat(response.getLink()).isNotBlank();
    Map<String, List<String>> params = UriUtils.splitQuery("https://kuku.com" + response.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    AuthenticationInfo authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalUpdateEmail() {
    String loginId = TestUtils.getRandomName("u-");
    userService.createTestUser(
        loginId, UserRequest.builder().email(loginId + "@descope.com").build());
    MagicLinkTestUserResponse response =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.EMAIL);
    assertThat(response.getLink()).isNotBlank();
    Map<String, List<String>> params = UriUtils.splitQuery("https://kuku.com" + response.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    AuthenticationInfo authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    MagicLinkTestUserResponse response2 =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.EMAIL);
    assertThat(response2.getLink()).isNotBlank();
    magicLinkService.updateUserEmail(
        loginId, loginId + "1@descope.com", MOCK_URL, authInfo.getRefreshToken().getJwt(), null);
    params = UriUtils.splitQuery("https://kuku.com" + response2.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalUpdatePhone() {
    String loginId = TestUtils.getRandomName("u-");
    userService.createTestUser(
        loginId, UserRequest.builder().phone(MOCK_PHONE).verifiedPhone(true).build());
    MagicLinkTestUserResponse response =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.SMS);
    assertThat(response.getLink()).isNotBlank();
    Map<String, List<String>> params = UriUtils.splitQuery("https://kuku.com" + response.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    AuthenticationInfo authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    MagicLinkTestUserResponse response2 =
        userService.generateMagicLinkForTestUser(loginId, MOCK_URL, DeliveryMethod.SMS);
    assertThat(response2.getLink()).isNotBlank();
    magicLinkService.updateUserPhone(
        DeliveryMethod.SMS, loginId, "+1-555-555-5556", MOCK_URL, authInfo.getRefreshToken().getJwt(), null);
    params = UriUtils.splitQuery("https://kuku.com" + response2.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    authInfo = magicLinkService.verify(params.get("t").get(0));
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    userService.delete(loginId);
  }

}
