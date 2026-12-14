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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import com.descope.model.auth.AssociatedTenant;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.enchantedlink.EmptyResponse;
import com.descope.model.enchantedlink.EnchantedLinkResponse;
import com.descope.model.enchantedlink.PhoneEnchantedLinkResponse;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.magiclink.request.SignInRequest;
import com.descope.model.magiclink.request.SignUpRequest;
import com.descope.model.magiclink.request.UpdateEmailRequest;
import com.descope.model.magiclink.request.UpdatePhoneRequest;
import com.descope.model.magiclink.request.VerifyRequest;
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
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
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

  private static final String OPTIONS_PROJECT_ID = "P123456789012345678901234567";
  private static final String AUTH_MANAGEMENT_KEY = "some-auth-management-key";
  // Base64 of "challenge" / "verifier": both are bytes on the wire
  private static final String PKCE_CHALLENGE = "Y2hhbGxlbmdl";
  private static final String PKCE_VERIFIER = "dmVyaWZpZXI=";
  // Same settings the proxy uses to send and read bodies
  private static final ObjectMapper WRITER = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL);
  private static final ObjectMapper READER =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  private static EnchantedLinkService optionsService(String authManagementKey) {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(OPTIONS_PROJECT_ID)
        .authManagementKey(authManagementKey)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return AuthenticationServiceBuilder.buildServices(client).getEnchantedLinkService();
  }

  @SuppressWarnings("unchecked")
  private static String headerOf(Object supplier) {
    return ((Supplier<String>) supplier).get();
  }

  private static LoginOptions newLoginOptions(boolean stepup) {
    return LoginOptions.builder().stepup(stepup).ssoAppId("app1").pkceChallenge(PKCE_CHALLENGE).tenantId("T1")
        .build();
  }

  private static void assertSignInBody(Object body, boolean withRecovery) {
    JsonNode json = WRITER.valueToTree(body);
    assertThat(json.get("loginId").asText()).isEqualTo(MOCK_EMAIL);
    assertThat(json.get("providerId").asText()).isEqualTo("prov1");
    assertThat(json.get("ssoAppId").asText()).isEqualTo("app2");
    if (withRecovery) {
      assertThat(json.get("useRecovery").asBoolean()).isTrue();
    } else {
      assertThat(json.has("useRecovery")).isFalse();
    }
    JsonNode loginOptions = json.get("loginOptions");
    assertThat(loginOptions.get("ssoAppId").asText()).isEqualTo("app1");
    assertThat(loginOptions.get("pkceChallenge").asText()).isEqualTo(PKCE_CHALLENGE);
    assertThat(loginOptions.get("tenantId").asText()).isEqualTo("T1");
  }

  @Test
  void signInWithOptionsSendsNewFields() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    EnchantedLinkResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      response = optionsService(null).signIn(MOCK_EMAIL, null, null, newLoginOptions(false), "prov1", "app2", true);
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<SignInRequest> bodyCaptor = ArgumentCaptor.forClass(SignInRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(EnchantedLinkResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signin/email");
    assertThat(header.get()).isEqualTo("Bearer " + OPTIONS_PROJECT_ID);
    assertSignInBody(bodyCaptor.getValue(), true);
    assertThat(response.getPendingRef()).isEqualTo(MOCK_URL);
    assertThat(response.getLinkId()).isEqualTo(MOCK_URL);
    assertThat(response.getMaskedEmail()).isEqualTo(MOCK_MASKED_EMAIL);
  }

  @Test
  void signInWithPhoneWithOptionsSendsRefreshJwtOnStepup() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    PhoneEnchantedLinkResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      response = optionsService(AUTH_MANAGEMENT_KEY).signInWithPhone(MOCK_EMAIL, null, MOCK_REFRESH_TOKEN,
          newLoginOptions(true), "prov1", "app2", true);
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<SignInRequest> bodyCaptor = ArgumentCaptor.forClass(SignInRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(PhoneEnchantedLinkResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signin/sms");
    assertThat(header.get())
        .isEqualTo("Bearer " + OPTIONS_PROJECT_ID + ":" + MOCK_REFRESH_TOKEN + ":" + AUTH_MANAGEMENT_KEY);
    assertSignInBody(bodyCaptor.getValue(), true);
    assertThat(response.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
  }

  @Test
  void signInWithOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> optionsService(null).signIn("", null, null, null, "prov1", "app2", true));
    assertThat(thrown.getMessage()).isEqualTo("The Login ID argument is invalid");
  }

  @Test
  void signUpOrInWithOptionsSendsNewFields() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    EnchantedLinkResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      response = optionsService(null).signUpOrIn(MOCK_EMAIL, null, null, newLoginOptions(false), "prov1", "app2");
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<SignInRequest> bodyCaptor = ArgumentCaptor.forClass(SignInRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(EnchantedLinkResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signup-in/email");
    assertThat(header.get()).isEqualTo("Bearer " + OPTIONS_PROJECT_ID);
    assertSignInBody(bodyCaptor.getValue(), false);
    assertThat(response.getMaskedEmail()).isEqualTo(MOCK_MASKED_EMAIL);
  }

  @Test
  void signUpOrInWithPhoneWithOptionsSendsRefreshJwtOnStepup() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    PhoneEnchantedLinkResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      response = optionsService(null).signUpOrInWithPhone(MOCK_EMAIL, null, MOCK_REFRESH_TOKEN,
          newLoginOptions(true), "prov1", "app2");
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<SignInRequest> bodyCaptor = ArgumentCaptor.forClass(SignInRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(PhoneEnchantedLinkResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signup-in/sms");
    assertThat(header.get()).isEqualTo("Bearer " + OPTIONS_PROJECT_ID + ":" + MOCK_REFRESH_TOKEN);
    assertSignInBody(bodyCaptor.getValue(), false);
    assertThat(response.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
  }

  @Test
  void signUpOrInWithOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> optionsService(null).signUpOrIn("", null, null, null, "prov1", "app2"));
    assertThat(thrown.getMessage()).isEqualTo("The Login ID argument is invalid");
  }

  @Test
  void signUpOrInWithOptionsForStepupWithoutToken() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> optionsService(null).signUpOrIn(MOCK_EMAIL, null, null, newLoginOptions(true), null, null));
    assertThat(thrown.getMessage()).isEqualTo("The token argument is invalid");
  }

  private static SignUpOptions newSignUpOptions() {
    return SignUpOptions.builder().locale("en").pkceChallenge(PKCE_CHALLENGE).tenantId("T1").build();
  }

  private static User newSignUpUser() {
    return User.builder().name("name").loginId("login1").recoveryEmail("recovery@descope.com")
        .recoveryPhone("+15555555555").build();
  }

  private static void assertSignUpBody(Object body) {
    JsonNode json = WRITER.valueToTree(body);
    assertThat(json.get("providerId").asText()).isEqualTo("prov1");
    JsonNode user = json.get("user");
    assertThat(user.get("loginId").asText()).isEqualTo("login1");
    assertThat(user.get("recoveryEmail").asText()).isEqualTo("recovery@descope.com");
    assertThat(user.get("recoveryPhone").asText()).isEqualTo("+15555555555");
    JsonNode loginOptions = json.get("loginOptions");
    assertThat(loginOptions.get("locale").asText()).isEqualTo("en");
    assertThat(loginOptions.get("pkceChallenge").asText()).isEqualTo(PKCE_CHALLENGE);
    assertThat(loginOptions.get("tenantId").asText()).isEqualTo("T1");
  }

  @Test
  void signUpWithProviderSendsNewFields() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    EnchantedLinkResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      response = optionsService(null).signUp(MOCK_EMAIL, null, newSignUpUser(), newSignUpOptions(), "prov1");
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<SignUpRequest> bodyCaptor = ArgumentCaptor.forClass(SignUpRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(EnchantedLinkResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signup/email");
    assertThat(header.get()).isEqualTo("Bearer " + OPTIONS_PROJECT_ID);
    assertSignUpBody(bodyCaptor.getValue());
    assertThat(bodyCaptor.getValue().getEmail()).isEqualTo(MOCK_EMAIL);
    assertThat(response.getMaskedEmail()).isEqualTo(MOCK_MASKED_EMAIL);
  }

  @Test
  void signUpWithPhoneWithProviderSendsNewFields() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    PhoneEnchantedLinkResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      response = optionsService(null).signUpWithPhone(MOCK_PHONE, null, newSignUpUser(), newSignUpOptions(),
          "prov1");
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<SignUpRequest> bodyCaptor = ArgumentCaptor.forClass(SignUpRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(PhoneEnchantedLinkResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/signup/sms");
    assertThat(header.get()).isEqualTo("Bearer " + OPTIONS_PROJECT_ID);
    assertSignUpBody(bodyCaptor.getValue());
    assertThat(bodyCaptor.getValue().getPhone()).isEqualTo(MOCK_PHONE);
    assertThat(response.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
  }

  @Test
  void verifyWithPkceVerifierSendsVerifier() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    AtomicReference<String> header = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      optionsService(null).verify("token", PKCE_VERIFIER);
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<VerifyRequest> bodyCaptor = ArgumentCaptor.forClass(VerifyRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(EmptyResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/verify");
    assertThat(header.get()).isEqualTo("Bearer " + OPTIONS_PROJECT_ID);
    JsonNode json = WRITER.valueToTree(bodyCaptor.getValue());
    assertThat(json.get("token").asText()).isEqualTo("token");
    assertThat(json.get("pkceVerifier").asText()).isEqualTo(PKCE_VERIFIER);
  }

  @Test
  void verifyWithoutPkceVerifierOmitsIt() {
    JsonNode json = WRITER.valueToTree(new VerifyRequest("token"));
    assertThat(json.has("pkceVerifier")).isFalse();
  }

  private static UpdateOptions newUpdateOptions() {
    return UpdateOptions.builder().providerId("prov1").locale("en").failOnConflict(true).build();
  }

  private static void assertUpdateBody(Object body) {
    JsonNode json = WRITER.valueToTree(body);
    assertThat(json.get("providerId").asText()).isEqualTo("prov1");
    assertThat(json.get("locale").asText()).isEqualTo("en");
    assertThat(json.get("failOnConflict").asBoolean()).isTrue();
  }

  @Test
  void updateUserEmailSendsNewUpdateOptions() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new EnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_EMAIL))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    EnchantedLinkResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      response = optionsService(AUTH_MANAGEMENT_KEY).updateUserEmail(MOCK_EMAIL, MOCK_EMAIL, null,
          MOCK_REFRESH_TOKEN, newUpdateOptions());
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<UpdateEmailRequest> bodyCaptor = ArgumentCaptor.forClass(UpdateEmailRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(EnchantedLinkResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/update/email");
    assertThat(header.get())
        .isEqualTo("Bearer " + OPTIONS_PROJECT_ID + ":" + MOCK_REFRESH_TOKEN + ":" + AUTH_MANAGEMENT_KEY);
    assertUpdateBody(bodyCaptor.getValue());
    assertThat(response.getMaskedEmail()).isEqualTo(MOCK_MASKED_EMAIL);
  }

  @Test
  void updateUserPhoneSendsNewUpdateOptions() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new PhoneEnchantedLinkResponse(MOCK_URL, MOCK_URL, MOCK_MASKED_PHONE))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    PhoneEnchantedLinkResponse response;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      response = optionsService(null).updateUserPhone(MOCK_EMAIL, MOCK_PHONE, null, MOCK_REFRESH_TOKEN,
          newUpdateOptions());
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<UpdatePhoneRequest> bodyCaptor = ArgumentCaptor.forClass(UpdatePhoneRequest.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), eq(PhoneEnchantedLinkResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/update/phone/sms");
    assertThat(header.get()).isEqualTo("Bearer " + OPTIONS_PROJECT_ID + ":" + MOCK_REFRESH_TOKEN);
    assertUpdateBody(bodyCaptor.getValue());
    assertThat(response.getMaskedPhone()).isEqualTo(MOCK_MASKED_PHONE);
  }

  @Test
  void updateUserEmailWithoutNewUpdateOptionsOmitsThem() {
    UpdateEmailRequest request = UpdateEmailRequest.builder().email(MOCK_EMAIL).loginId(MOCK_EMAIL).build();
    JsonNode json = WRITER.valueToTree(request);
    assertThat(json.has("providerId")).isFalse();
    assertThat(json.has("locale")).isFalse();
    assertThat(json.has("failOnConflict")).isFalse();
  }

  @Test
  void getSessionReturnsNewFields() throws Exception {
    // Every field the pending-session response adds, with the API's key casing
    String body = "{\"sessionJwt\":\"s\",\"refreshJwt\":\"r\",\"cookieDomain\":\"descope.com\",\"cookiePath\":\"/\","
        + "\"cookieMaxAge\":60,\"cookieExpiration\":1700000000,\"externalToken\":\"ext\",\"tenantSSOID\":\"T1\","
        + "\"trustedDeviceJwt\":\"tdj\",\"nextRefreshSeconds\":30,\"cookieName\":\"DSR\","
        + "\"sessionCookieName\":\"DS\",\"sessionCookieDomain\":\"app.descope.com\",\"knownDeviceJwt\":\"kdj\","
        + "\"externalPasskey\":true,"
        + "\"idpResponse\":{\"samlResponse\":\"sr\",\"samlGeneratedUser\":\"sgu\",\"samlGeneratedRoles\":\"sgr\","
        + "\"oidcResponse\":\"or\",\"oidcGeneratedUser\":\"ogu\",\"oidcGeneratedRoles\":\"ogr\"},"
        + "\"user\":{\"userId\":\"U1\",\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,\"SCIM\":true,"
        + "\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":100,"
        + "\"recoveryEmail\":\"recovery@descope.com\",\"verifiedRecoveryEmail\":true,"
        + "\"recoveryPhone\":\"+15555555555\",\"verifiedRecoveryPhone\":true,\"modifiedTime\":200,"
        + "\"roleIds\":[\"r1\"],\"recoveryCodes\":true,\"dependent\":true,"
        + "\"userFamilies\":[{\"familyId\":\"F1\",\"roleNames\":[\"fr\"]}],\"scimTenantId\":\"T2\","
        + "\"samlTenantId\":\"T3\",\"oidcTenantId\":\"T4\",\"consentTenantId\":\"T5\",\"lastLoginTime\":300,"
        + "\"userTenants\":[{\"tenantId\":\"T1\",\"permissions\":[\"tp\"],\"roleIds\":[\"tr\"]}]}}";
    JWTResponse jwtResponse = READER.readValue(body, JWTResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(jwtResponse).when(apiProxy).post(any(), any(), any());
    AtomicReference<String> header = new AtomicReference<>();
    AuthenticationInfo info;
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        header.set(headerOf(inv.getArgument(0)));
        return apiProxy;
      });
      try (MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
        mockedJwtUtils.when(() -> JwtUtils.getToken(anyString(), any())).thenReturn(MOCK_TOKEN);
        info = optionsService(null).getSession("ref");
      }
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    verify(apiProxy).post(uriCaptor.capture(), any(), eq(JWTResponse.class));
    assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/auth/enchantedlink/pending-session");
    assertThat(header.get()).isEqualTo("Bearer " + OPTIONS_PROJECT_ID);
    assertThat(info.getCookieDomain()).isEqualTo("descope.com");
    assertThat(info.getCookiePath()).isEqualTo("/");
    assertThat(info.getCookieMaxAge()).isEqualTo(60);
    assertThat(info.getCookieExpiration()).isEqualTo(1700000000);
    assertThat(info.getExternalToken()).isEqualTo("ext");
    assertThat(info.getTenantSSOID()).isEqualTo("T1");
    assertThat(info.getTrustedDeviceJwt()).isEqualTo("tdj");
    assertThat(info.getNextRefreshSeconds()).isEqualTo(30);
    assertThat(info.getCookieName()).isEqualTo("DSR");
    assertThat(info.getSessionCookieName()).isEqualTo("DS");
    assertThat(info.getSessionCookieDomain()).isEqualTo("app.descope.com");
    assertThat(info.getKnownDeviceJwt()).isEqualTo("kdj");
    assertThat(info.getExternalPasskey()).isTrue();
    assertThat(info.getIdpResponse().getSamlResponse()).isEqualTo("sr");
    assertThat(info.getIdpResponse().getSamlGeneratedUser()).isEqualTo("sgu");
    assertThat(info.getIdpResponse().getSamlGeneratedRoles()).isEqualTo("sgr");
    assertThat(info.getIdpResponse().getOidcResponse()).isEqualTo("or");
    assertThat(info.getIdpResponse().getOidcGeneratedUser()).isEqualTo("ogu");
    assertThat(info.getIdpResponse().getOidcGeneratedRoles()).isEqualTo("ogr");
    UserResponse user = info.getUser();
    assertThat(user.getExternalIds()).containsExactly("e1");
    assertThat(user.getWebauthn()).isTrue();
    assertThat(user.getPassword()).isTrue();
    assertThat(user.getSCIM()).isTrue();
    assertThat(user.getPush()).isTrue();
    assertThat(user.getPermissions()).containsExactly("p1");
    assertThat(user.getOIDC()).isTrue();
    assertThat(user.getConsentExpiration()).isEqualTo(100L);
    assertThat(user.getRecoveryEmail()).isEqualTo("recovery@descope.com");
    assertThat(user.getVerifiedRecoveryEmail()).isTrue();
    assertThat(user.getRecoveryPhone()).isEqualTo("+15555555555");
    assertThat(user.getVerifiedRecoveryPhone()).isTrue();
    assertThat(user.getModifiedTime()).isEqualTo(200L);
    assertThat(user.getRoleIds()).containsExactly("r1");
    assertThat(user.getRecoveryCodes()).isTrue();
    assertThat(user.getDependent()).isTrue();
    assertThat(user.getUserFamilies().get(0).getFamilyId()).isEqualTo("F1");
    assertThat(user.getScimTenantId()).isEqualTo("T2");
    assertThat(user.getSamlTenantId()).isEqualTo("T3");
    assertThat(user.getOidcTenantId()).isEqualTo("T4");
    assertThat(user.getConsentTenantId()).isEqualTo("T5");
    assertThat(user.getLastLoginTime()).isEqualTo(300L);
    assertThat(user.getUserTenants().get(0).getPermissions()).containsExactly("tp");
    assertThat(user.getUserTenants().get(0).getRoleIds()).containsExactly("tr");
  }

  @Test
  void associatedTenantDoesNotSendResponseOnlyFields() {
    AssociatedTenant tenant = AssociatedTenant.builder().tenantId("T1")
        .permissions(Collections.singletonList("p1")).roleIds(Collections.singletonList("r1")).build();
    JsonNode json = WRITER.valueToTree(tenant);
    assertThat(json.get("tenantId").asText()).isEqualTo("T1");
    assertThat(json.has("permissions")).isFalse();
    assertThat(json.has("roleIds")).isFalse();
  }
}
