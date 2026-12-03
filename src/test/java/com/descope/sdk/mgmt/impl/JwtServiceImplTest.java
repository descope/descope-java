package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.descope.enums.DeliveryMethod;
import com.descope.enums.JwtTemplateAuthSchema;
import com.descope.enums.JwtTemplateEmptyClaimPolicy;
import com.descope.enums.JwtTemplateIssuerType;
import com.descope.enums.JwtTemplateType;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.jwt.JwtTemplate;
import com.descope.model.jwt.JwtTemplateLibraryEntry;
import com.descope.model.jwt.JwtTemplateValidationIssue;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.request.AnonymousUserRequest;
import com.descope.model.jwt.request.ApplyJwtTemplateFromLibraryRequest;
import com.descope.model.jwt.request.ClientAssertionRequest;
import com.descope.model.jwt.response.ClientAssertionResponse;
import com.descope.model.jwt.response.ValidateJwtTemplateResponse;
import com.descope.model.mgmt.ManagementServices;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.OTPTestUserResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.OTPService;
import com.descope.sdk.auth.impl.AuthenticationServiceBuilder;
import com.descope.sdk.mgmt.JwtService;
import com.descope.sdk.mgmt.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class JwtServiceImplTest {

  private final Map<String, Object> mockCustomClaims = mapOf("test", "claim");
  private JwtService jwtService;
  private UserService userService;
  private OTPService otpService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    ManagementServices mgmtServices = ManagementServiceBuilder.buildServices(client);
    this.jwtService = mgmtServices.getJwtService();
    this.userService = mgmtServices.getUserService();
    this.otpService = AuthenticationServiceBuilder.buildServices(client).getOtpService();
  }

  @Test
  void testupdateJWTWithCustomClaimsForEmptyJwt() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> jwtService.updateJWTWithCustomClaims("", mockCustomClaims));
    assertNotNull(thrown);
    assertEquals("The JWT argument is invalid", thrown.getMessage());
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() {
    String loginId = TestUtils.getRandomName("u-") + "@descope.com";
    userService.createTestUser(loginId, UserRequest.builder().email(loginId).verifiedEmail(true).build());
    OTPTestUserResponse code = userService.generateOtpForTestUser(loginId, DeliveryMethod.EMAIL);
    AuthenticationInfo authInfo = otpService.verifyCode(DeliveryMethod.EMAIL, loginId, code.getCode());
    assertNotNull(authInfo.getToken());
    Assertions.assertThat(authInfo.getToken().getJwt()).isNotBlank();
    Token newJwt = jwtService.updateJWTWithCustomClaims(authInfo.getToken().getJwt(), mockCustomClaims);
    assertNotNull(newJwt.getClaims());
    assertEquals("claim", newJwt.getClaims().get("test"));
    userService.delete(loginId);

    AuthenticationInfo anonyUser = jwtService.anonymous(
            AnonymousUserRequest.builder().customClaims(mockCustomClaims).build());
    assertNotNull(anonyUser.getToken());
    assertNull(anonyUser.getUser());
  }

  @Test
  void testGenerateClientAssertionJwtWithUnsupportedAlgorithm() {
    assertThatThrownBy(() -> jwtService.generateClientAssertionJwt(
            "issuer",
            "subject",
            java.util.Arrays.asList("https://example.com"),
            3600,
            false,
            "HS256"
        ))
        .isInstanceOf(ServerCommonException.class)
        .hasMessage("The algorithm argument is invalid");
  }

  @Test
  void testGenerateClientAssertionJwtWithValidAlgorithm() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new ClientAssertionResponse("mock.jwt.token"))
        .when(apiProxy).post(any(), any(), eq(ClientAssertionResponse.class));
    try (MockedStatic<ApiProxyBuilder> mockedBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      JwtService service = new JwtServiceImpl(
          Client.builder().projectId("test-project").managementKey("test-key").build());
      service.generateClientAssertionJwt("issuer", "subject",
          java.util.Arrays.asList("https://example.com"), 3600, false, "RS256");
      ArgumentCaptor<ClientAssertionRequest> body = ArgumentCaptor.forClass(ClientAssertionRequest.class);
      verify(apiProxy).post(any(), body.capture(), eq(ClientAssertionResponse.class));
      assertEquals("RS256", body.getValue().getAlgorithm());
    }
  }

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static Client mgmtKeyClient() {
    return Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
  }

  private static JwtService mgmtKeyService() {
    return ManagementServiceBuilder.buildServices(mgmtKeyClient()).getJwtService();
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
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      call.run();
    }
    ClassicHttpRequest request = captor.getValue();
    assertEquals("Bearer " + MGMT_PROJECT_ID + ":" + MGMT_KEY, request.getFirstHeader("Authorization").getValue());
    return request;
  }

  private static Map<?, ?> requestBody(ClassicHttpRequest request) throws IOException {
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new ObjectMapper().readValue(bs.toByteArray(), Map.class);
  }

  private static void assertPost(ClassicHttpRequest request, String path) {
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith(path));
  }

  private static void assertInvalid(String name, Executable call) {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, call);
    assertEquals("The " + name + " argument is invalid", thrown.getMessage());
  }

  private static final String TEMPLATE_FIELDS_JSON = "\"id\":\"tid\",\"name\":\"n\",\"description\":\"d\","
      + "\"template\":{\"k\":\"v\"},\"tags\":[\"t1\"],\"authSchema\":\"tenantOnly\",\"type\":\"user\","
      + "\"conformanceIssuer\":true,\"autoDCT\":true,\"enforceIssuer\":true,\"emptyClaimPolicy\":\"delete\","
      + "\"overrideSubject\":true,\"issuerType\":\"federated\",\"omitCustomClaimsFromDSR\":true,\"addJti\":true,"
      + "\"excludePermissions\":true";

  private static final String TEMPLATE_JSON = "{" + TEMPLATE_FIELDS_JSON + ",\"source\":\"s\",\"unknownField\":1}";

  private static final String ENTRY_JSON = "{" + TEMPLATE_FIELDS_JSON
      + ",\"experimental\":true,\"logoLight\":\"ll\",\"logoDark\":\"ld\",\"unknownField\":1}";

  private static JwtTemplate fullTemplate() {
    return JwtTemplate.builder()
        .id("tid")
        .name("n")
        .description("d")
        .template(mapOf("k", "v"))
        .source("s")
        .tags(Arrays.asList("t1"))
        .authSchema(JwtTemplateAuthSchema.TENANT_ONLY)
        .type(JwtTemplateType.USER)
        .conformanceIssuer(true)
        .autoDCT(true)
        .enforceIssuer(true)
        .emptyClaimPolicy(JwtTemplateEmptyClaimPolicy.DELETE)
        .overrideSubject(true)
        .issuerType(JwtTemplateIssuerType.FEDERATED)
        .omitCustomClaimsFromDSR(true)
        .addJti(true)
        .excludePermissions(true)
        .build();
  }

  private static void assertFullTemplate(JwtTemplate t) {
    assertEquals("tid", t.getId());
    assertEquals("n", t.getName());
    assertEquals("d", t.getDescription());
    assertEquals(mapOf("k", "v"), t.getTemplate());
    assertEquals("s", t.getSource());
    assertEquals(Arrays.asList("t1"), t.getTags());
    assertEquals(JwtTemplateAuthSchema.TENANT_ONLY, t.getAuthSchema());
    assertEquals(JwtTemplateType.USER, t.getType());
    assertEquals(true, t.getConformanceIssuer());
    assertEquals(true, t.getAutoDCT());
    assertEquals(true, t.getEnforceIssuer());
    assertEquals(JwtTemplateEmptyClaimPolicy.DELETE, t.getEmptyClaimPolicy());
    assertEquals(true, t.getOverrideSubject());
    assertEquals(JwtTemplateIssuerType.FEDERATED, t.getIssuerType());
    assertEquals(true, t.getOmitCustomClaimsFromDSR());
    assertEquals(true, t.getAddJti());
    assertEquals(true, t.getExcludePermissions());
  }

  private static void assertFullEntry(JwtTemplateLibraryEntry e) {
    assertEquals("tid", e.getId());
    assertEquals("n", e.getName());
    assertEquals("d", e.getDescription());
    assertEquals(mapOf("k", "v"), e.getTemplate());
    assertEquals(Arrays.asList("t1"), e.getTags());
    assertEquals(JwtTemplateAuthSchema.TENANT_ONLY, e.getAuthSchema());
    assertEquals(JwtTemplateType.USER, e.getType());
    assertEquals(true, e.getConformanceIssuer());
    assertEquals(true, e.getAutoDCT());
    assertEquals(true, e.getEnforceIssuer());
    assertEquals(JwtTemplateEmptyClaimPolicy.DELETE, e.getEmptyClaimPolicy());
    assertEquals(true, e.getOverrideSubject());
    assertEquals(JwtTemplateIssuerType.FEDERATED, e.getIssuerType());
    assertEquals(true, e.getOmitCustomClaimsFromDSR());
    assertEquals(true, e.getAddJti());
    assertEquals(true, e.getExcludePermissions());
    assertEquals(true, e.getExperimental());
    assertEquals("ll", e.getLogoLight());
    assertEquals("ld", e.getLogoDark());
  }

  // Skips signature validation of the returned JWT.
  private static JwtService noValidationService() {
    return new JwtServiceImpl(mgmtKeyClient()) {
      @Override
      protected Token validateAndCreateToken(String jwt) {
        return Token.builder().jwt(jwt).build();
      }
    };
  }

  @Test
  void testUpdateJWTWithRefreshDuration() throws Exception {
    JwtService service = noValidationService();
    AtomicReference<Token> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"jwt\":\"newjwt\"}",
        () -> res.set(service.updateJWTWithCustomClaims("oldjwt", mapOf("k", "v"), 3)));
    assertPost(request, "/v1/mgmt/jwt/update");
    assertEquals(mapOf("jwt", "oldjwt", "customClaims", mapOf("k", "v"), "refreshDuration", 3),
        requestBody(request));
    assertEquals("newjwt", res.get().getJwt());
    assertInvalid("JWT", () -> service.updateJWTWithCustomClaims("", null, 3));
  }

  @Test
  void testUpdateJWTWithoutRefreshDurationOmitsIt() throws Exception {
    JwtService service = noValidationService();
    ClassicHttpRequest request = captureRequest("{\"jwt\":\"newjwt\"}",
        () -> service.updateJWTWithCustomClaims("oldjwt", null));
    assertEquals(mapOf("jwt", "oldjwt"), requestBody(request));
  }

  @Test
  void testCreateJwtTemplate() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<JwtTemplate> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"template\":" + TEMPLATE_JSON + "}",
        () -> res.set(service.createJwtTemplate(fullTemplate())));
    assertPost(request, "/v1/mgmt/jwt/templates/create");
    Map<?, ?> body = requestBody(request);
    assertEquals(1, body.size());
    Map<?, ?> sent = (Map<?, ?>) body.get("template");
    assertEquals(17, sent.size());
    assertEquals("n", sent.get("name"));
    assertEquals("user", sent.get("type"));
    assertEquals("tenantOnly", sent.get("authSchema"));
    assertEquals("delete", sent.get("emptyClaimPolicy"));
    assertEquals("federated", sent.get("issuerType"));
    assertEquals(mapOf("k", "v"), sent.get("template"));
    assertEquals(Arrays.asList("t1"), sent.get("tags"));
    assertEquals(true, sent.get("excludePermissions"));
    assertFullTemplate(res.get());
  }

  @Test
  void testCreateJwtTemplateOmitsUnsetFields() throws Exception {
    JwtService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{}", () -> service.createJwtTemplate(
        JwtTemplate.builder().name("n").type(JwtTemplateType.KEY).build()));
    assertEquals(mapOf("template", mapOf("name", "n", "type", "key")), requestBody(request));
  }

  @Test
  void testCreateJwtTemplateInvalidArguments() {
    JwtService service = mgmtKeyService();
    assertInvalid("template", () -> service.createJwtTemplate(null));
    assertInvalid("template.name",
        () -> service.createJwtTemplate(JwtTemplate.builder().type(JwtTemplateType.KEY).build()));
    assertInvalid("template.type", () -> service.createJwtTemplate(JwtTemplate.builder().name("n").build()));
  }

  @Test
  void testUpdateJwtTemplate() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<JwtTemplate> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"template\":" + TEMPLATE_JSON + "}",
        () -> res.set(service.updateJwtTemplate(fullTemplate())));
    assertPost(request, "/v1/mgmt/jwt/templates/update");
    Map<?, ?> sent = (Map<?, ?>) requestBody(request).get("template");
    assertEquals("tid", sent.get("id"));
    assertEquals(17, sent.size());
    assertFullTemplate(res.get());
  }

  @Test
  void testUpdateJwtTemplateInvalidArguments() {
    JwtService service = mgmtKeyService();
    assertInvalid("template", () -> service.updateJwtTemplate(null));
    assertInvalid("template.name",
        () -> service.updateJwtTemplate(JwtTemplate.builder().id("tid").type(JwtTemplateType.KEY).build()));
    assertInvalid("template.type",
        () -> service.updateJwtTemplate(JwtTemplate.builder().id("tid").name("n").build()));
    assertInvalid("template.id",
        () -> service.updateJwtTemplate(JwtTemplate.builder().name("n").type(JwtTemplateType.KEY).build()));
  }

  @Test
  void testDeleteJwtTemplate() throws Exception {
    JwtService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteJwtTemplate("tid"));
    assertPost(request, "/v1/mgmt/jwt/templates/delete");
    assertEquals(mapOf("id", "tid"), requestBody(request));
    assertInvalid("id", () -> service.deleteJwtTemplate(""));
  }

  @Test
  void testLoadJwtTemplate() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<JwtTemplate> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"template\":" + TEMPLATE_JSON + "}",
        () -> res.set(service.loadJwtTemplate("tid")));
    assertPost(request, "/v1/mgmt/jwt/templates/load");
    assertEquals(mapOf("id", "tid"), requestBody(request));
    assertFullTemplate(res.get());
    assertInvalid("id", () -> service.loadJwtTemplate(" "));
  }

  @Test
  void testListJwtTemplates() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<List<JwtTemplate>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"templates\":[" + TEMPLATE_JSON + "]}",
        () -> res.set(service.listJwtTemplates()));
    assertPost(request, "/v1/mgmt/jwt/templates/list");
    assertEquals(0, requestBody(request).size());
    assertEquals(1, res.get().size());
    assertFullTemplate(res.get().get(0));
  }

  @Test
  void testListJwtTemplatesEmptyResponse() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<List<JwtTemplate>> res = new AtomicReference<>();
    captureRequest("{}", () -> res.set(service.listJwtTemplates()));
    assertTrue(res.get().isEmpty());
  }

  @Test
  void testValidateJwtTemplate() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<ValidateJwtTemplateResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"valid\":false,\"issues\":[{\"field\":\"name\","
        + "\"code\":\"NAME_MISSING\",\"message\":\"m\",\"hint\":\"h\",\"unknownField\":1}]}",
        () -> res.set(service.validateJwtTemplate("tid", fullTemplate())));
    assertPost(request, "/v1/mgmt/jwt/templates/validate");
    Map<?, ?> body = requestBody(request);
    assertEquals(2, body.size());
    assertEquals("tid", body.get("id"));
    assertEquals(17, ((Map<?, ?>) body.get("template")).size());
    assertEquals(false, res.get().getValid());
    JwtTemplateValidationIssue issue = res.get().getIssues().get(0);
    assertEquals("name", issue.getField());
    assertEquals("NAME_MISSING", issue.getCode());
    assertEquals("m", issue.getMessage());
    assertEquals("h", issue.getHint());
  }

  @Test
  void testValidateJwtTemplateOmitsUnsetFields() throws Exception {
    JwtService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{\"valid\":true}",
        () -> service.validateJwtTemplate("tid", null));
    assertEquals(mapOf("id", "tid"), requestBody(request));
    request = captureRequest("{\"valid\":true}",
        () -> service.validateJwtTemplate("", JwtTemplate.builder().name("n").build()));
    assertEquals(mapOf("template", mapOf("name", "n")), requestBody(request));
    assertInvalid("template", () -> service.validateJwtTemplate(null, null));
    assertInvalid("template", () -> service.validateJwtTemplate(" ", null));
  }

  @Test
  void testListJwtTemplateLibrary() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<List<JwtTemplateLibraryEntry>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"entries\":[" + ENTRY_JSON + "]}",
        () -> res.set(service.listJwtTemplateLibrary()));
    assertPost(request, "/v1/mgmt/jwt/templates/library/list");
    assertEquals(0, requestBody(request).size());
    assertEquals(1, res.get().size());
    assertFullEntry(res.get().get(0));
  }

  @Test
  void testLoadJwtTemplateLibraryEntry() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<JwtTemplateLibraryEntry> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"entry\":" + ENTRY_JSON + "}",
        () -> res.set(service.loadJwtTemplateLibraryEntry("lid")));
    assertPost(request, "/v1/mgmt/jwt/templates/library/load");
    assertEquals(mapOf("id", "lid"), requestBody(request));
    assertFullEntry(res.get());
    assertInvalid("id", () -> service.loadJwtTemplateLibraryEntry(null));
  }

  @Test
  void testApplyJwtTemplateFromLibrary() throws Exception {
    JwtService service = mgmtKeyService();
    AtomicReference<JwtTemplate> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"template\":" + TEMPLATE_JSON + "}",
        () -> res.set(service.applyJwtTemplateFromLibrary(ApplyJwtTemplateFromLibraryRequest.builder()
            .libraryEntryId("lid")
            .nameOverride("n2")
            .descriptionOverride("d2")
            .tagsOverride(Arrays.asList("t2"))
            .templateOverride(mapOf("k2", "v2"))
            .build())));
    assertPost(request, "/v1/mgmt/jwt/templates/library/apply");
    assertEquals(mapOf("libraryEntryId", "lid", "nameOverride", "n2", "descriptionOverride", "d2",
        "tagsOverride", Arrays.asList("t2"), "templateOverride", mapOf("k2", "v2")), requestBody(request));
    assertFullTemplate(res.get());
    assertInvalid("request", () -> service.applyJwtTemplateFromLibrary(null));
    assertInvalid("request.libraryEntryId",
        () -> service.applyJwtTemplateFromLibrary(ApplyJwtTemplateFromLibraryRequest.builder().build()));
  }
}
