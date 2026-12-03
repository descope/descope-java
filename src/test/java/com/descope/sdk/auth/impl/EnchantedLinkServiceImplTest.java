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
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.enchantedlink.EmptyResponse;
import com.descope.model.enchantedlink.EnchantedLinkResponse;
import com.descope.model.enchantedlink.EnchantedLinkSignInOptions;
import com.descope.model.enchantedlink.EnchantedLinkSignUpOptions;
import com.descope.model.enchantedlink.PhoneEnchantedLinkResponse;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.magiclink.request.SignInRequest;
import com.descope.model.magiclink.request.SignUpRequest;
import com.descope.model.magiclink.request.UpdatePhoneRequest;
import com.descope.model.user.User;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.EnchantedLinkTestUserResponse;
import com.descope.model.user.response.UserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.EnchantedLinkService;
import com.descope.sdk.mgmt.UserService;
import com.descope.sdk.mgmt.impl.ManagementServiceBuilder;
import com.descope.utils.JwtUtils;
import com.descope.utils.UriUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class EnchantedLinkServiceImplTest {
  private EnchantedLinkService enchantedLinkService;
  private UserService userService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.enchantedLinkService =
        AuthenticationServiceBuilder.buildServices(client).getEnchantedLinkService();
    this.userService = ManagementServiceBuilder.buildServices(client).getUserService();
  }

  @Test
  void signUp() {
    User user = new User("someUserName", MOCK_EMAIL, "+910000000000");

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mock(EnchantedLinkResponse.class)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(),
        any())).thenReturn(apiProxy);
      EnchantedLinkResponse signUp = enchantedLinkService.signUp(MOCK_EMAIL, MOCK_DOMAIN, user);
      assertNotNull(signUp);
    }
  }

  @Test
  void signIn() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mock(EnchantedLinkResponse.class)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      EnchantedLinkResponse response = enchantedLinkService.signIn(MOCK_EMAIL, MOCK_DOMAIN, null, null);
      assertThat(response).isNotNull();
    }
  }

  @Test
  void testSignUpOrInForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mock(EnchantedLinkResponse.class)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      EnchantedLinkResponse response = enchantedLinkService.signUpOrIn(MOCK_EMAIL, MOCK_DOMAIN);
      assertThat(response).isNotNull();
    }
  }

  @Test
  void testSignUpOrInForEmptyLoginId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class, () -> enchantedLinkService.signUpOrIn("", MOCK_DOMAIN));

    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyLoginId() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> enchantedLinkService.updateUserEmail("", MOCK_EMAIL, MOCK_DOMAIN, "", null));

    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyEmail() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> enchantedLinkService.updateUserEmail(MOCK_EMAIL, "", MOCK_DOMAIN, "", null));

    assertNotNull(thrown);
    assertEquals("The Email argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForInvalidEmail() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> enchantedLinkService.updateUserEmail(MOCK_EMAIL, "abc", MOCK_DOMAIN, "", null));

    assertNotNull(thrown);
    assertEquals("The Email argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForEmptyRefreshToken() {

    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> enchantedLinkService.updateUserEmail(MOCK_EMAIL, MOCK_EMAIL, MOCK_DOMAIN, "", null));

    assertNotNull(thrown);
    assertEquals("The Refresh Token argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateUserEmailForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    EnchantedLinkResponse mockRes = new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL);
    doReturn(mockRes).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      EnchantedLinkResponse enchantedLinkRes =
          enchantedLinkService.updateUserEmail(MOCK_EMAIL, MOCK_EMAIL, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null);
      assertThat(enchantedLinkRes.getMaskedEmail()).isNotBlank().contains("*");
    }
  }

  @Test
  void signUpWithPhoneSendsPhoneBodyToSmsRoute() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
          () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      PhoneEnchantedLinkResponse response =
          enchantedLinkService.signUpWithPhone(MOCK_PHONE, MOCK_DOMAIN, null);

      ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
      ArgumentCaptor<SignUpRequest> bodyCaptor = ArgumentCaptor.forClass(SignUpRequest.class);
      verify(apiProxy, times(1)).post(uriCaptor.capture(), bodyCaptor.capture(),
          eq(PhoneEnchantedLinkResponse.class));
      assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signup/sms");
      SignUpRequest sent = bodyCaptor.getValue();
      assertThat(sent.getPhone()).isEqualTo(MOCK_PHONE);
      assertThat(sent.getLoginId()).isEqualTo(MOCK_PHONE);
      assertThat(sent.getEmail()).isNull();
      assertThat(sent.getUri()).isEqualTo(MOCK_DOMAIN);
      assertThat(sent.getUser().getPhone()).isEqualTo(MOCK_PHONE);
      assertThat(response.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
    }
  }

  @Test
  void signInWithPhoneSendsLoginIdToSmsRoute() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
          () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      PhoneEnchantedLinkResponse response =
          enchantedLinkService.signInWithPhone(MOCK_PHONE, MOCK_DOMAIN, null, null);

      ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
      ArgumentCaptor<SignInRequest> bodyCaptor = ArgumentCaptor.forClass(SignInRequest.class);
      verify(apiProxy, times(1)).post(uriCaptor.capture(), bodyCaptor.capture(),
          eq(PhoneEnchantedLinkResponse.class));
      assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signin/sms");
      SignInRequest sent = bodyCaptor.getValue();
      assertThat(sent.getLoginId()).isEqualTo(MOCK_PHONE);
      assertThat(sent.getUri()).isEqualTo(MOCK_DOMAIN);
      assertThat(response.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
    }
  }

  @Test
  void signUpOrInWithPhoneSendsLoginIdToSmsRoute() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
          () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      PhoneEnchantedLinkResponse response =
          enchantedLinkService.signUpOrInWithPhone(MOCK_PHONE, MOCK_DOMAIN);

      ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
      ArgumentCaptor<SignInRequest> bodyCaptor = ArgumentCaptor.forClass(SignInRequest.class);
      verify(apiProxy, times(1)).post(uriCaptor.capture(), bodyCaptor.capture(),
          eq(PhoneEnchantedLinkResponse.class));
      assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signup-in/sms");
      SignInRequest sent = bodyCaptor.getValue();
      assertThat(sent.getLoginId()).isEqualTo(MOCK_PHONE);
      assertThat(sent.getUri()).isEqualTo(MOCK_DOMAIN);
      assertThat(response.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
    }
  }

  @Test
  void updateUserPhoneSendsPhoneBodyToSmsRoute() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
          () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      PhoneEnchantedLinkResponse response = enchantedLinkService.updateUserPhone(
          MOCK_EMAIL, MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null);

      ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
      ArgumentCaptor<UpdatePhoneRequest> bodyCaptor = ArgumentCaptor.forClass(UpdatePhoneRequest.class);
      verify(apiProxy, times(1)).post(uriCaptor.capture(), bodyCaptor.capture(),
          eq(PhoneEnchantedLinkResponse.class));
      assertThat(uriCaptor.getValue().getPath())
          .isEqualTo("/v1/auth/enchantedlink/update/phone/sms");
      UpdatePhoneRequest sent = bodyCaptor.getValue();
      assertThat(sent.getPhone()).isEqualTo(MOCK_PHONE);
      assertThat(sent.getLoginId()).isEqualTo(MOCK_EMAIL);
      assertThat(sent.getUri()).isEqualTo(MOCK_DOMAIN);
      assertThat(response.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
    }
  }

  @Test
  void updateUserPhoneRejectsInvalidArguments() {
    assertEquals("The Login ID argument is invalid", assertThrows(ServerCommonException.class,
        () -> enchantedLinkService.updateUserPhone("", MOCK_PHONE, MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null))
        .getMessage());
    assertEquals("The Phone argument is invalid", assertThrows(ServerCommonException.class,
        () -> enchantedLinkService.updateUserPhone(MOCK_EMAIL, "abc", MOCK_DOMAIN, MOCK_REFRESH_TOKEN, null))
        .getMessage());
    assertEquals("The Refresh Token argument is invalid", assertThrows(ServerCommonException.class,
        () -> enchantedLinkService.updateUserPhone(MOCK_EMAIL, MOCK_PHONE, MOCK_DOMAIN, "", null))
        .getMessage());
  }

  @Test
  void testGetSession() {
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
        authenticationInfo = enchantedLinkService.getSession("testRef");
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
  void testVerify() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mock(EmptyResponse.class)).when(apiProxy).post(any(), any(), any());

    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        enchantedLinkService.verify("token");
      }
    }
  }

  private static final String PKCE = "cGtjZS12YWx1ZQ==";
  private static final byte[] PKCE_BYTES = "pkce-value".getBytes(StandardCharsets.UTF_8);

  private static final class SentCall {
    String authHeader;
    String path;
    JsonNode body;
  }

  // Runs the call on a mocked proxy and returns what it sent
  @SuppressWarnings("unchecked")
  private static SentCall send(Object response, Function<EnchantedLinkService, Object> call) {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    EnchantedLinkService service = AuthenticationServiceBuilder.buildServices(client).getEnchantedLinkService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      assertThat(call.apply(service)).isNotNull();
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy, times(1)).post(uriCaptor.capture(), bodyCaptor.capture(), any());
    SentCall sent = new SentCall();
    sent.authHeader = header.get();
    sent.path = uriCaptor.getValue().getPath();
    sent.body = new ObjectMapper().setSerializationInclusion(Include.NON_NULL).valueToTree(bodyCaptor.getValue());
    return sent;
  }

  private static LoginOptions newLoginOptions() {
    return LoginOptions.builder().ssoAppId("app1").pkceChallenge(PKCE_BYTES).tenantId("t1").build();
  }

  private static EnchantedLinkSignInOptions newSignInOptions() {
    return EnchantedLinkSignInOptions.builder().providerId("p1").ssoAppId("app2").useRecovery(true).build();
  }

  private static void assertSignInBody(SentCall sent, String loginId) {
    assertThat(sent.authHeader).isEqualTo("Bearer " + PROJECT_ID);
    assertThat(sent.body.get("loginId").asText()).isEqualTo(loginId);
    assertThat(sent.body.get("providerId").asText()).isEqualTo("p1");
    assertThat(sent.body.get("ssoAppId").asText()).isEqualTo("app2");
    assertThat(sent.body.get("useRecovery").asBoolean()).isTrue();
    JsonNode loginOptions = sent.body.get("loginOptions");
    assertThat(loginOptions.get("ssoAppId").asText()).isEqualTo("app1");
    assertThat(loginOptions.get("pkceChallenge").asText()).isEqualTo(PKCE);
    assertThat(loginOptions.get("tenantId").asText()).isEqualTo("t1");
  }

  @Test
  void signInSendsSignInOptions() {
    SentCall sent = send(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL),
        s -> s.signIn(MOCK_EMAIL, null, null, newLoginOptions(), newSignInOptions()));
    assertThat(sent.path).isEqualTo("/v1/auth/enchantedlink/signin/email");
    assertSignInBody(sent, MOCK_EMAIL);

    sent = send(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE),
        s -> s.signInWithPhone(MOCK_PHONE, null, null, newLoginOptions(), newSignInOptions()));
    assertThat(sent.path).isEqualTo("/v1/auth/enchantedlink/signin/sms");
    assertSignInBody(sent, MOCK_PHONE);
  }

  @Test
  void signInWithoutSignInOptionsOmitsThem() {
    SentCall sent = send(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL),
        s -> s.signIn(MOCK_EMAIL, MOCK_DOMAIN, null, null));
    assertThat(sent.body.has("providerId")).isFalse();
    assertThat(sent.body.has("ssoAppId")).isFalse();
    assertThat(sent.body.has("useRecovery")).isFalse();
    assertThat(sent.body.has("loginOptions")).isFalse();
  }

  @Test
  void signUpOrInSendsLoginAndSignInOptions() {
    SentCall sent = send(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL),
        s -> s.signUpOrIn(MOCK_EMAIL, null, null, newLoginOptions(), newSignInOptions()));
    assertThat(sent.path).isEqualTo("/v1/auth/enchantedlink/signup-in/email");
    assertSignInBody(sent, MOCK_EMAIL);

    sent = send(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE),
        s -> s.signUpOrInWithPhone(MOCK_PHONE, null, null, newLoginOptions(), newSignInOptions()));
    assertThat(sent.path).isEqualTo("/v1/auth/enchantedlink/signup-in/sms");
    assertSignInBody(sent, MOCK_PHONE);
  }

  @Test
  void signUpOrInStepUpSendsRefreshJwt() {
    LoginOptions stepup = LoginOptions.builder().stepup(true).build();
    SentCall sent = send(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL),
        s -> s.signUpOrIn(MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, stepup, null));
    assertThat(sent.authHeader).isEqualTo("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN);
  }

  @Test
  void signUpOrInRejectsInvalidArguments() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertThatThrownBy(() -> enchantedLinkService.signUpOrIn("", null, null, null, newSignInOptions()))
          .isInstanceOf(ServerCommonException.class).hasMessage("The Login ID argument is invalid");
      assertThatThrownBy(() -> enchantedLinkService.signUpOrInWithPhone(MOCK_PHONE, null, null,
          LoginOptions.builder().mfa(true).build(), null))
          .isInstanceOf(ServerCommonException.class).hasMessage("The token argument is invalid");
    }
    verify(apiProxy, never()).post(any(), any(), any());
  }

  @Test
  void signUpSendsSignUpOptions() {
    User user = User.builder().name("n").recoveryEmail("r@descope.com").recoveryPhone("+15555555555").build();
    SignUpOptions signUpOptions = SignUpOptions.builder()
        .locale("en").pkceChallenge(PKCE_BYTES).templateId("tmpl1").tenantId("t1").build();
    EnchantedLinkSignUpOptions requestOptions =
        EnchantedLinkSignUpOptions.builder().providerId("p1").templateId("tmpl2").build();
    for (boolean phone : new boolean[] {false, true}) {
      SentCall sent = phone
          ? send(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE),
              s -> s.signUpWithPhone(MOCK_PHONE, null, user, signUpOptions, requestOptions))
          : send(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL),
              s -> s.signUp(MOCK_EMAIL, null, user, signUpOptions, requestOptions));
      assertThat(sent.path).isEqualTo("/v1/auth/enchantedlink/signup/" + (phone ? "sms" : "email"));
      assertThat(sent.authHeader).isEqualTo("Bearer " + PROJECT_ID);
      assertThat(sent.body.get("providerId").asText()).isEqualTo("p1");
      assertThat(sent.body.get("templateId").asText()).isEqualTo("tmpl2");
      assertThat(sent.body.get("user").get("recoveryEmail").asText()).isEqualTo("r@descope.com");
      assertThat(sent.body.get("user").get("recoveryPhone").asText()).isEqualTo("+15555555555");
      JsonNode loginOptions = sent.body.get("loginOptions");
      assertThat(loginOptions.get("locale").asText()).isEqualTo("en");
      assertThat(loginOptions.get("pkceChallenge").asText()).isEqualTo(PKCE);
      assertThat(loginOptions.get("templateId").asText()).isEqualTo("tmpl1");
      assertThat(loginOptions.get("tenantId").asText()).isEqualTo("t1");
    }
  }

  @Test
  void updateSendsUpdateOptions() {
    UpdateOptions updateOptions = UpdateOptions.builder()
        .providerId("p1").templateId("tmpl1").locale("en").failOnConflict(true).build();
    for (boolean phone : new boolean[] {false, true}) {
      SentCall sent = phone
          ? send(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE),
              s -> s.updateUserPhone(MOCK_EMAIL, MOCK_PHONE, null, MOCK_REFRESH_TOKEN, updateOptions))
          : send(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL),
              s -> s.updateUserEmail(MOCK_EMAIL, MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, updateOptions));
      assertThat(sent.path).isEqualTo("/v1/auth/enchantedlink/update/" + (phone ? "phone/sms" : "email"));
      assertThat(sent.authHeader).isEqualTo("Bearer " + PROJECT_ID + ":" + MOCK_REFRESH_TOKEN);
      assertThat(sent.body.get("providerId").asText()).isEqualTo("p1");
      assertThat(sent.body.get("templateId").asText()).isEqualTo("tmpl1");
      assertThat(sent.body.get("locale").asText()).isEqualTo("en");
      assertThat(sent.body.get("failOnConflict").asBoolean()).isTrue();
    }
    SentCall sent = send(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL),
        s -> s.updateUserEmail(MOCK_EMAIL, MOCK_EMAIL, null, MOCK_REFRESH_TOKEN, null));
    assertThat(sent.body.has("failOnConflict")).isFalse();
    assertThat(sent.body.has("providerId")).isFalse();
  }

  @Test
  void verifySendsPkceVerifier() {
    SentCall sent = send(new EmptyResponse(), s -> {
      s.verify("token", PKCE);
      return true;
    });
    assertThat(sent.path).isEqualTo("/v1/auth/enchantedlink/verify");
    assertThat(sent.authHeader).isEqualTo("Bearer " + PROJECT_ID);
    assertThat(sent.body.get("token").asText()).isEqualTo("token");
    assertThat(sent.body.get("pkceVerifier").asText()).isEqualTo(PKCE);

    sent = send(new EmptyResponse(), s -> {
      s.verify("token");
      return true;
    });
    assertThat(sent.body.has("pkceVerifier")).isFalse();
  }

  @Test
  void getSessionReadsAllResponseFields() throws Exception {
    String json = ("{'sessionJwt':'s','refreshJwt':'r','sessionExpiration':11,'externalToken':'ext',"
        + "'claims':{'a':'b'},'tenantSSOID':'sso1','trustedDeviceJwt':'td','nextRefreshSeconds':12,"
        + "'cookieName':'cn','sessionCookieName':'scn','sessionCookieDomain':'scd','knownDeviceJwt':'kd',"
        + "'externalPasskey':true,'unknownField':1,"
        + "'idpResponse':{'samlResponse':'sr','samlGeneratedUser':'sgu','samlGeneratedRoles':'sgr',"
        + "'oidcResponse':'or','oidcGeneratedUser':'ogu','oidcGeneratedRoles':'ogr'},"
        + "'user':{'userId':'u1','externalIds':['e1'],'webauthn':true,'password':true,'SCIM':true,'push':true,"
        + "'permissions':['p'],'OIDC':true,'consentExpiration':'13','recoveryEmail':'re',"
        + "'verifiedRecoveryEmail':true,'recoveryPhone':'rp','verifiedRecoveryPhone':true,'modifiedTime':14,"
        + "'roleIds':['r1'],'recoveryCodes':true,'dependent':true,'userFamilies':[{'familyId':'f1',"
        + "'roleNames':['rn'],'permissions':['fp'],'familyScopedAttributes':{'k':'v'}}],'scimTenantId':'st',"
        + "'samlTenantId':'sat','oidcTenantId':'ot','consentTenantId':'ct','lastLoginTime':15}}")
        .replace('\'', '"');
    JWTResponse jwtResponse = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .readValue(json, JWTResponse.class);
    AtomicReference<AuthenticationInfo> info = new AtomicReference<>();
    try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
      SentCall sent = send(jwtResponse, s -> {
        info.set(s.getSession("ref1"));
        return true;
      });
      assertThat(sent.path).isEqualTo("/v1/auth/enchantedlink/pending-session");
      assertThat(sent.authHeader).isEqualTo("Bearer " + PROJECT_ID);
      assertThat(sent.body.get("pendingRef").asText()).isEqualTo("ref1");
    }
    AuthenticationInfo authInfo = info.get();
    assertThat(authInfo.getSessionExpiration()).isEqualTo(11);
    assertThat(authInfo.getExternalToken()).isEqualTo("ext");
    assertThat(authInfo.getClaims()).containsEntry("a", "b");
    assertThat(authInfo.getTenantSSOID()).isEqualTo("sso1");
    assertThat(authInfo.getTrustedDeviceJwt()).isEqualTo("td");
    assertThat(authInfo.getNextRefreshSeconds()).isEqualTo(12);
    assertThat(authInfo.getCookieName()).isEqualTo("cn");
    assertThat(authInfo.getSessionCookieName()).isEqualTo("scn");
    assertThat(authInfo.getSessionCookieDomain()).isEqualTo("scd");
    assertThat(authInfo.getKnownDeviceJwt()).isEqualTo("kd");
    assertThat(authInfo.getExternalPasskey()).isTrue();
    assertThat(authInfo.getIdpResponse().getSamlResponse()).isEqualTo("sr");
    assertThat(authInfo.getIdpResponse().getSamlGeneratedUser()).isEqualTo("sgu");
    assertThat(authInfo.getIdpResponse().getSamlGeneratedRoles()).isEqualTo("sgr");
    assertThat(authInfo.getIdpResponse().getOidcResponse()).isEqualTo("or");
    assertThat(authInfo.getIdpResponse().getOidcGeneratedUser()).isEqualTo("ogu");
    assertThat(authInfo.getIdpResponse().getOidcGeneratedRoles()).isEqualTo("ogr");
    UserResponse user = authInfo.getUser();
    assertThat(user.getExternalIds()).containsExactly("e1");
    assertThat(user.getWebauthn()).isTrue();
    assertThat(user.getPassword()).isTrue();
    assertThat(user.getSCIM()).isTrue();
    assertThat(user.getPush()).isTrue();
    assertThat(user.getPermissions()).containsExactly("p");
    assertThat(user.getOIDC()).isTrue();
    assertThat(user.getConsentExpiration()).isEqualTo(13L);
    assertThat(user.getRecoveryEmail()).isEqualTo("re");
    assertThat(user.getVerifiedRecoveryEmail()).isTrue();
    assertThat(user.getRecoveryPhone()).isEqualTo("rp");
    assertThat(user.getVerifiedRecoveryPhone()).isTrue();
    assertThat(user.getModifiedTime()).isEqualTo(14L);
    assertThat(user.getRoleIds()).containsExactly("r1");
    assertThat(user.getRecoveryCodes()).isTrue();
    assertThat(user.getDependent()).isTrue();
    assertThat(user.getUserFamilies()).hasSize(1);
    assertThat(user.getUserFamilies().get(0).getFamilyId()).isEqualTo("f1");
    assertThat(user.getUserFamilies().get(0).getRoleNames()).containsExactly("rn");
    assertThat(user.getUserFamilies().get(0).getPermissions()).containsExactly("fp");
    assertThat(user.getUserFamilies().get(0).getFamilyScopedAttributes()).containsEntry("k", "v");
    assertThat(user.getScimTenantId()).isEqualTo("st");
    assertThat(user.getSamlTenantId()).isEqualTo("sat");
    assertThat(user.getOidcTenantId()).isEqualTo("ot");
    assertThat(user.getConsentTenantId()).isEqualTo("ct");
    assertThat(user.getLastLoginTime()).isEqualTo(15L);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() {
    String loginId = TestUtils.getRandomName("u-");
    userService.createTestUser(
        loginId, UserRequest.builder().email(loginId + "@descope.com").build());
    EnchantedLinkTestUserResponse response = userService.generateEnchantedLinkForTestUser(loginId, MOCK_URL);
    assertThat(response.getLink()).isNotBlank();
    assertThat(response.getPendingRef()).isNotBlank();
    Map<String, List<String>> params = UriUtils.splitQuery("https://kuku.com" + response.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    enchantedLinkService.verify(params.get("t").get(0));
    AuthenticationInfo authInfo = enchantedLinkService.getSession(response.getPendingRef());
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalUpdateEmail() {
    String loginId = TestUtils.getRandomName("u-");
    userService.createTestUser(
        loginId, UserRequest.builder().email(loginId + "@descope.com").build());
    EnchantedLinkTestUserResponse response = userService.generateEnchantedLinkForTestUser(loginId, MOCK_URL);
    assertThat(response.getLink()).isNotBlank();
    assertThat(response.getPendingRef()).isNotBlank();
    Map<String, List<String>> params = UriUtils.splitQuery("https://kuku.com" + response.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    enchantedLinkService.verify(params.get("t").get(0));
    AuthenticationInfo authInfo = enchantedLinkService.getSession(response.getPendingRef());
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    EnchantedLinkTestUserResponse response2 = userService.generateEnchantedLinkForTestUser(loginId, MOCK_URL);
    assertThat(response2.getLink()).isNotBlank();
    assertThat(response2.getPendingRef()).isNotBlank();
    enchantedLinkService.updateUserEmail(
        loginId, loginId + "1@descope.com", MOCK_URL, authInfo.getRefreshToken().getJwt(), null);
    params = UriUtils.splitQuery("https://kuku.com" + response2.getLink());
    assertThat(params.get("t").size()).isEqualTo(1);
    enchantedLinkService.verify(params.get("t").get(0));
    authInfo = enchantedLinkService.getSession(response2.getPendingRef());
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();    
    userService.delete(loginId);
  }
}
