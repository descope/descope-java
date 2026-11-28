package com.descope.sdk.auth.impl;

import static com.descope.sdk.TestUtils.MOCK_URL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AccessKeyLoginOptions;
import com.descope.model.auth.OAuthResponse;
import com.descope.model.auth.SAMLResponse;
import com.descope.model.client.Client;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.user.User;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.AuthenticationService;
import com.descope.sdk.auth.EnchantedLinkService;
import com.descope.sdk.auth.MagicLinkService;
import com.descope.sdk.auth.OAuthService;
import com.descope.sdk.auth.OTPService;
import com.descope.sdk.auth.SAMLService;
import com.descope.sdk.auth.SSOServiceProvider;
import com.descope.utils.JwtUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

// Request bodies and query params as the spec names them
public class AuthRequestWireFormatTest {

  private static final ObjectMapper MAPPER = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
  private static final String REFRESH_JWT = "refresh-jwt";

  private Client client;

  @BeforeEach
  void setUp() {
    client = TestUtils.getClient();
  }

  private static String json(Object body) throws Exception {
    return MAPPER.writeValueAsString(body);
  }

  private static LoginOptions stepupWithJwt() {
    final LoginOptions loginOptions = new LoginOptions();
    loginOptions.setStepup(true);
    loginOptions.setJwt(REFRESH_JWT);
    return loginOptions;
  }

  @Test
  void testLoginOptionsOmitsJwtFields() throws Exception {
    final String body = json(stepupWithJwt());
    assertThat(body).doesNotContain("jwtrequired").doesNotContain("\"jwt\"").contains("\"stepup\":true");
  }

  @Test
  void testAccessKeyLoginOptionsSelectedTenant() throws Exception {
    final AccessKeyLoginOptions options = AccessKeyLoginOptions.builder().selectedTenant("t1").build();
    assertThat(json(options)).isEqualTo("{\"selectedTenant\":\"t1\"}");
  }

  /** Runs the call against a mocked proxy and returns the posted URI and body. */
  private Object[] capturePost(Object response, Runnable call) {
    final ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(response).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class);
        MockedStatic<JwtUtils> mockedJwtUtils = mockStatic(JwtUtils.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      mockedJwtUtils.when(() -> JwtUtils.isJWTRequired(any())).thenCallRealMethod();
      catchThrowable(call::run);
      final ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
      final ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
      verify(apiProxy).post(uri.capture(), body.capture(), any());
      return new Object[] {uri.getValue(), body.getValue()};
    }
  }

  @Test
  void testMagicLinkSignInSendsRedirectUrl() throws Exception {
    final MagicLinkService service = AuthenticationServiceBuilder.buildServices(client).getMagicLinkService();
    final Object[] post = capturePost(null,
        () -> service.signIn(DeliveryMethod.EMAIL, "a@b.com", MOCK_URL, null, null));
    assertThat(json(post[1])).contains("\"redirectUrl\":\"" + MOCK_URL + "\"").doesNotContain("\"URI\"");
  }

  @Test
  void testMagicLinkSignUpSendsRedirectUrl() throws Exception {
    final MagicLinkService service = AuthenticationServiceBuilder.buildServices(client).getMagicLinkService();
    final User user = new User();
    user.setEmail("a@b.com");
    final Object[] post = capturePost(null,
        () -> service.signUp(DeliveryMethod.EMAIL, "a@b.com", MOCK_URL, user));
    assertThat(json(post[1])).contains("\"redirectUrl\":\"" + MOCK_URL + "\"").doesNotContain("\"URI\"");
  }

  @Test
  void testMagicLinkUpdateEmailOmitsCrossDevice() throws Exception {
    final MagicLinkService service = AuthenticationServiceBuilder.buildServices(client).getMagicLinkService();
    final Object[] post = capturePost(null,
        () -> service.updateUserEmail("id", "a@b.com", MOCK_URL, REFRESH_JWT, null));
    assertThat(json(post[1])).contains("\"redirectUrl\":\"" + MOCK_URL + "\"")
        .doesNotContain("\"URI\"").doesNotContain("crossDevice");
  }

  @Test
  void testEnchantedLinkUpdatePhoneOmitsCrossDevice() throws Exception {
    final EnchantedLinkService service = AuthenticationServiceBuilder.buildServices(client).getEnchantedLinkService();
    final Object[] post = capturePost(null,
        () -> service.updateUserPhone("id", "+972555555555", MOCK_URL, REFRESH_JWT, null));
    assertThat(json(post[1])).contains("\"redirectUrl\":\"" + MOCK_URL + "\"")
        .doesNotContain("\"URI\"").doesNotContain("crossDevice");
  }

  @Test
  void testOtpWhatsappSignUpSendsPhone() throws Exception {
    final OTPService service = AuthenticationServiceBuilder.buildServices(client).getOtpService();
    final User user = new User();
    user.setPhone("+972555555555");
    final Object[] post = capturePost(null, () -> service.signUp(DeliveryMethod.WHATSAPP, "id", user));
    assertThat(json(post[1])).contains("\"phone\":\"+972555555555\"").doesNotContain("whatsApp");
  }

  @Test
  void testOAuthStartQueryAndEmptyBody() throws Exception {
    final OAuthService service = AuthenticationServiceBuilder.buildServices(client).getOauthService();
    final Object[] post = capturePost(new OAuthResponse(MOCK_URL),
        () -> service.start("google", MOCK_URL, null));
    assertThat(((URI) post[0]).getQuery()).contains("redirectUrl=").doesNotContain("redirectURL");
    assertThat(json(post[1])).isEqualTo("{}");
  }

  @Test
  void testOAuthStartNullProvider() {
    final OAuthService service = AuthenticationServiceBuilder.buildServices(client).getOauthService();
    assertThrows(ServerCommonException.class, () -> service.start(null, MOCK_URL, null));
  }

  @Test
  void testSamlStartQueryAndEmptyBody() throws Exception {
    final SAMLService service = AuthenticationServiceBuilder.buildServices(client).getSamlService();
    final Object[] post = capturePost(new SAMLResponse(MOCK_URL), () -> service.start("t1", MOCK_URL, null));
    assertThat(((URI) post[0]).getQuery()).contains("redirectUrl=").doesNotContain("redirectURL");
    assertThat(json(post[1])).isEqualTo("{}");
  }

  @Test
  void testSamlStartNullTenant() {
    final SAMLService service = AuthenticationServiceBuilder.buildServices(client).getSamlService();
    assertThrows(ServerCommonException.class, () -> service.start(null, MOCK_URL, null));
  }

  @Test
  void testSamlStartStepupRequiresJwt() {
    final SAMLService service = AuthenticationServiceBuilder.buildServices(client).getSamlService();
    final LoginOptions loginOptions = new LoginOptions();
    loginOptions.setStepup(true);
    assertThrows(ServerCommonException.class, () -> service.start("t1", MOCK_URL, loginOptions));
  }

  @Test
  @SuppressWarnings("unchecked")
  void testSamlStartStepupSendsJwtAsBearer() {
    final SAMLService service = AuthenticationServiceBuilder.buildServices(client).getSamlService();
    final ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new SAMLResponse(MOCK_URL)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      final ArgumentCaptor<Supplier<String>> token = ArgumentCaptor.forClass(Supplier.class);
      mocked.when(() -> ApiProxyBuilder.buildProxy(token.capture(), any())).thenReturn(apiProxy);
      service.start("t1", MOCK_URL, stepupWithJwt());
      assertThat(token.getValue().get()).contains(REFRESH_JWT);
    }
  }

  @Test
  void testSsoStartQuery() throws Exception {
    final SSOServiceProvider service = AuthenticationServiceBuilder.buildServices(client).getSsoServiceProvider();
    final Object[] post = capturePost(new OAuthResponse(MOCK_URL),
        () -> service.start("t1", MOCK_URL, null, null));
    assertThat(((URI) post[0]).getQuery()).contains("redirectUrl=").doesNotContain("redirectURL");
    assertThat(json(post[1])).isEqualTo("{}");
  }

  @Test
  void testLogoutSendsEmptyBody() throws Exception {
    final AuthenticationService service = AuthenticationServiceBuilder.buildServices(client).getAuthService();
    assertThat(json(capturePost(null, () -> service.logout(REFRESH_JWT))[1])).isEqualTo("{}");
    assertThat(json(capturePost(null, () -> service.logoutAll(REFRESH_JWT))[1])).isEqualTo("{}");
  }

  @Test
  void testRefreshSendsEmptyBody() throws Exception {
    final AuthenticationServiceImpl service =
        (AuthenticationServiceImpl) AuthenticationServiceBuilder.buildServices(client).getAuthService();
    assertThat(json(capturePost(null, () -> service.refreshSession(REFRESH_JWT))[1])).isEqualTo("{}");
  }
}
