package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.flow.ExportedTheme;
import com.descope.model.flow.Flow;
import com.descope.model.flow.FlowMetadata;
import com.descope.model.flow.FlowResponse;
import com.descope.model.flow.FlowsResponse;
import com.descope.model.flow.ManagementFlowOptions;
import com.descope.model.flow.ManagementFlowResponse;
import com.descope.model.flow.Screen;
import com.descope.model.flow.TenantTheme;
import com.descope.model.flow.Theme;
import com.descope.model.flow.ThemeReferences;
import com.descope.model.flow.ThemeResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.FlowService;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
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

class FlowServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private FlowService flowService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.flowService = ManagementServiceBuilder.buildServices(client).getFlowService();
  }

  @Test
  void testExportFlowForEmptyFlowID() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> flowService.exportFlow(""));
    assertNotNull(thrown);
    assertEquals("The FlowID argument is invalid", thrown.getMessage());
  }

  @Test
  void testExportFlowForSuccess() {
    FlowResponse flowResponse = mock(FlowResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(flowResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      FlowResponse response = flowService.exportFlow("someFlowID");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testImportFlowForEmptyFlowID() {
    Flow flow = mock(Flow.class);
    Screen screen = mock(Screen.class);
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class, () -> flowService.importFlow("", flow, Arrays.asList(screen)));
    assertNotNull(thrown);
    assertEquals("The FlowID argument is invalid", thrown.getMessage());
  }

  @Test
  void testImportFlowForSuccess() {
    FlowResponse flowResponse = mock(FlowResponse.class);
    Flow flow = mock(Flow.class);
    Screen screen = mock(Screen.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(flowResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      FlowResponse response = flowService.importFlow("someFlowID", flow, Arrays.asList(screen));
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testExportThemeForSuccess() {
    Theme theme = mock(Theme.class);
    ThemeResponse themeResponse = new ThemeResponse(theme);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(themeResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      Theme response = flowService.exportTheme();
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testImportThemeForEmptyTheme() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> flowService.importTheme(null));
    assertNotNull(thrown);
    assertEquals("The Theme argument is invalid", thrown.getMessage());
  }

  @Test
  void testImportThemeForSuccess() {
    Theme theme = mock(Theme.class);
    ThemeResponse themeResponse = new ThemeResponse(theme);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(themeResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      Theme response = flowService.importTheme(theme);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testExportProjectThemeForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor,
        "{\"theme\":{\"styles\":{\"light\":{\"color\":\"red\"}},\"componentsVersion\":\"1.2.3\","
            + "\"references\":{\"connectors\":{\"c1\":\"Connector 1\"},\"oauth\":[\"google\"],"
            + "\"omitted\":[\"o1\"],\"roles\":{\"r1\":\"Role 1\"},\"userAttributes\":[\"ua1\"],"
            + "\"tenantAttributes\":[\"ta1\"]},\"unknown\":true}}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      final ExportedTheme theme = keyedFlowService().exportProjectTheme();
      ClassicHttpRequest request = captor.getValue();
      assertEquals("POST", request.getMethod());
      assertTrue(request.getRequestUri().endsWith("/v2/mgmt/theme/export"));
      assertEquals("Bearer " + TestUtils.PROJECT_ID + ":test-key", request.getHeader("Authorization").getValue());
      assertEquals(Collections.singletonMap("light", Collections.singletonMap("color", "red")), theme.getStyles());
      assertEquals("1.2.3", theme.getComponentsVersion());
      ThemeReferences references = theme.getReferences();
      assertEquals(Collections.singletonMap("c1", "Connector 1"), references.getConnectors());
      assertEquals(Arrays.asList("google"), references.getOauth());
      assertEquals(Arrays.asList("o1"), references.getOmitted());
      assertEquals(Collections.singletonMap("r1", "Role 1"), references.getRoles());
      assertEquals(Arrays.asList("ua1"), references.getUserAttributes());
      assertEquals(Arrays.asList("ta1"), references.getTenantAttributes());
    }
  }

  @Test
  void testExportProjectThemeForNullTheme() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, "{\"theme\":null}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      assertNull(keyedFlowService().exportProjectTheme());
    }
  }

  @Test
  void testImportProjectThemeForNullTheme() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ServerCommonException thrown =
          assertThrows(ServerCommonException.class, () -> flowService.importProjectTheme(null));
      assertEquals("The Theme argument is invalid", thrown.getMessage());
      verify(apiProxy, never()).post(any(), any(), any());
    }
  }

  @Test
  void testImportProjectThemeForNullStyles() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ServerCommonException thrown = assertThrows(ServerCommonException.class,
          () -> flowService.importProjectTheme(ExportedTheme.builder().componentsVersion("1.2.3").build()));
      assertEquals("The Styles argument is invalid", thrown.getMessage());
      verify(apiProxy, never()).post(any(), any(), any());
    }
  }

  @Test
  void testImportProjectThemeForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, "{}");
    ExportedTheme theme = ExportedTheme.builder()
        .styles(Collections.singletonMap("light", Collections.singletonMap("color", "red")))
        .componentsVersion("1.2.3")
        .references(ThemeReferences.builder()
            .connectors(Collections.singletonMap("c1", "Connector 1"))
            .oauth(Arrays.asList("google"))
            .omitted(Arrays.asList("o1"))
            .roles(Collections.singletonMap("r1", "Role 1"))
            .userAttributes(Arrays.asList("ua1"))
            .tenantAttributes(Arrays.asList("ta1"))
            .build())
        .build();
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      keyedFlowService().importProjectTheme(theme);
    }
    ClassicHttpRequest request = captor.getValue();
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/theme/import"));
    assertEquals("Bearer " + TestUtils.PROJECT_ID + ":test-key", request.getHeader("Authorization").getValue());
    ObjectMapper objectMapper = new ObjectMapper();
    Map<?, ?> expected = objectMapper.readValue("{\"theme\":{\"styles\":{\"light\":{\"color\":\"red\"}},"
        + "\"componentsVersion\":\"1.2.3\",\"references\":{\"connectors\":{\"c1\":\"Connector 1\"},"
        + "\"oauth\":[\"google\"],\"omitted\":[\"o1\"],\"roles\":{\"r1\":\"Role 1\"},"
        + "\"userAttributes\":[\"ua1\"],\"tenantAttributes\":[\"ta1\"]}}}", Map.class);
    assertEquals(expected, objectMapper.readValue(requestBody(request), Map.class));
  }

  @Test
  void testImportProjectThemeOmitsUnsetFields() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, "{}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      keyedFlowService().importProjectTheme(ExportedTheme.builder().styles(Collections.emptyMap()).build());
    }
    assertEquals("{\"theme\":{\"styles\":{}}}", requestBody(captor.getValue()));
  }

  private static FlowService keyedFlowService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(TestUtils.PROJECT_ID)
        .managementKey("test-key")
        .build();
    return ManagementServiceBuilder.buildServices(client).getFlowService();
  }

  private static String requestBody(ClassicHttpRequest request) throws IOException {
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new String(bs.toByteArray(), StandardCharsets.UTF_8);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static CloseableHttpClient mockHttpClient(ArgumentCaptor<ClassicHttpRequest> captor, String responseBody)
      throws IOException {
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
    return httpClient;
  }

  private static final String PROJECT_ID = "P123456789012345678901234567";
  private static final String MANAGEMENT_KEY = "some-management-key";

  @Test
  void testListFlowsWithIds() {
    Call call = call("{\"flows\":[{\"id\":\"sign-up\",\"name\":\"Sign Up\",\"description\":\"desc\","
        + "\"disabled\":true}],\"total\":7}",
        fs -> fs.listFlows(Arrays.asList("sign-up", "sign-in")));
    assertEquals("https://api.descope.com/v1/mgmt/flow/list", call.uri.toString());
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, call.authHeader);
    assertEquals(Collections.singletonMap("ids", Arrays.asList("sign-up", "sign-in")), call.body);
    FlowsResponse response = (FlowsResponse) call.response;
    assertEquals(7, response.getTotal());
    Assertions.assertThat(response.getFlows()).hasSize(1);
    FlowMetadata flow = response.getFlows().get(0);
    assertEquals("sign-up", flow.getId());
    assertEquals("Sign Up", flow.getName());
    assertEquals("desc", flow.getDescription());
    assertEquals(true, flow.isDisabled());
  }

  @Test
  void testListFlowsWithoutIds() {
    Call call = call("{\"flows\":[]}", fs -> fs.listFlows(null));
    assertEquals("https://api.descope.com/v1/mgmt/flow/list", call.uri.toString());
    assertEquals(Collections.emptyMap(), call.body);
    assertEquals(0, ((FlowsResponse) call.response).getTotal());
  }

  @Test
  void testRunManagementFlow() {
    Map<String, Object> input = new HashMap<>();
    input.put("email", "test@example.com");
    ManagementFlowOptions options = ManagementFlowOptions.builder().input(input).preview(true).tenant("t1").build();
    Call call = call("{\"output\":{\"result\":\"ok\",\"count\":2}}",
        fs -> fs.runManagementFlow("management-flow", options));
    assertEquals("https://api.descope.com/v1/mgmt/flow/run", call.uri.toString());
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, call.authHeader);
    Map<String, Object> expected = new HashMap<>();
    expected.put("flowId", "management-flow");
    expected.put("options", options);
    assertEquals(expected, call.body);
    Map<String, Object> output = ((ManagementFlowResponse) call.response).getOutput();
    assertEquals("ok", output.get("result"));
    assertEquals(2, output.get("count"));
  }

  @Test
  void testRunManagementFlowWithoutOptions() {
    Call call = call("{\"output\":{}}", fs -> fs.runManagementFlow("management-flow", null));
    assertEquals(Collections.singletonMap("flowId", "management-flow"), call.body);
  }

  @Test
  void testRunManagementFlowForEmptyFlowID() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> flowService.runManagementFlow("", null));
    assertEquals("The FlowID argument is invalid", thrown.getMessage());
  }

  @Test
  void testRunManagementFlowAsync() {
    ManagementFlowOptions options = ManagementFlowOptions.builder().tenant("t1").build();
    Call call = call("{\"executionId\":\"exec-1\"}", fs -> fs.runManagementFlowAsync("management-flow", options));
    assertEquals("https://api.descope.com/v1/mgmt/flow/async/run", call.uri.toString());
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, call.authHeader);
    Map<String, Object> expected = new HashMap<>();
    expected.put("flowId", "management-flow");
    expected.put("options", options);
    assertEquals(expected, call.body);
    assertEquals("exec-1", call.response);
  }

  @Test
  void testRunManagementFlowAsyncForEmptyFlowID() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> flowService.runManagementFlowAsync(null, null));
    assertEquals("The FlowID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGetManagementFlowAsyncResult() {
    Call call = call("{\"output\":{\"result\":\"ok\"}}", fs -> fs.getManagementFlowAsyncResult("exec-1"));
    assertEquals("https://api.descope.com/v1/mgmt/flow/async/result", call.uri.toString());
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, call.authHeader);
    assertEquals(Collections.singletonMap("executionId", "exec-1"), call.body);
    assertEquals(Collections.singletonMap("result", "ok"), ((ManagementFlowResponse) call.response).getOutput());
  }

  @Test
  void testGetManagementFlowAsyncResultForEmptyExecutionID() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> flowService.getManagementFlowAsyncResult(""));
    assertEquals("The ExecutionID argument is invalid", thrown.getMessage());
  }

  @Test
  void testRunManagementFlowResponseWithNullOutput() {
    Call call = call("{\"output\":null}", fs -> fs.runManagementFlow("management-flow", null));
    assertNull(((ManagementFlowResponse) call.response).getOutput());
  }

  private static class Call {
    private String authHeader;
    private URI uri;
    private Object body;
    private Object response;
  }

  /** Runs the call against a proxy that answers with the given JSON, and records the request. */
  @SuppressWarnings("unchecked")
  private static Call call(String json, Function<FlowService, Object> fn) {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .managementKey(MANAGEMENT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    FlowService fs = ManagementServiceBuilder.buildServices(client).getFlowService();
    ObjectMapper objectMapper =
        new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doAnswer(inv -> objectMapper.readValue(json, (Class<?>) inv.getArgument(2)))
        .when(apiProxy).post(any(), any(), any());
    AtomicReference<String> authHeader = new AtomicReference<>();
    Call call = new Call();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      call.response = fn.apply(fs);
    }
    ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
    ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(uriCaptor.capture(), bodyCaptor.capture(), any());
    call.authHeader = authHeader.get();
    call.uri = uriCaptor.getValue();
    call.body = bodyCaptor.getValue();
    return call;
  }

  private static final String TENANT_THEME_URI = "https://api.descope.com/v1/mgmt/theme/tenant/";

  private static TenantTheme mockTenantTheme() {
    Map<String, Object> light = new LinkedHashMap<>();
    light.put("logo", "data:image/png;base64,AA==");
    Map<String, Map<String, Object>> styles = new LinkedHashMap<>();
    styles.put("light", light);
    styles.put("dark", Collections.emptyMap());
    return TenantTheme.builder().styles(styles).componentsVersion("1.2.3").build();
  }

  /** Runs the call against a mocked proxy and returns the Authorization header it was sent with. */
  @SuppressWarnings("unchecked")
  private static String runTenantThemeCall(ApiProxy apiProxy, Consumer<FlowService> call) {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(PROJECT_ID)
        .managementKey(MANAGEMENT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    FlowService service = ManagementServiceBuilder.buildServices(client).getFlowService();
    AtomicReference<String> captured = new AtomicReference<>();
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
        captured.set(((Supplier<String>) inv.getArgument(0)).get());
        return apiProxy;
      });
      call.accept(service);
    }
    return captured.get();
  }

  private static void assertInvalid(String argument, Executable call) {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, call);
    assertEquals("The " + argument + " argument is invalid", thrown.getMessage());
  }

  @Test
  void testGetTenantThemeForEmptyTenantID() {
    assertInvalid("TenantID", () -> flowService.getTenantTheme(""));
    assertInvalid("TenantID", () -> flowService.getTenantTheme(null));
  }

  @Test
  void testGetTenantThemeForSuccess() {
    TenantTheme theme = mockTenantTheme();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(theme).when(apiProxy).get(any(), eq(TenantTheme.class));
    AtomicReference<TenantTheme> result = new AtomicReference<>();
    String auth = runTenantThemeCall(apiProxy, s -> result.set(s.getTenantTheme("someTenantID")));
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, auth);
    verify(apiProxy).get(eq(URI.create(TENANT_THEME_URI + "someTenantID")), eq(TenantTheme.class));
    assertEquals(theme.getStyles(), result.get().getStyles());
    assertEquals("1.2.3", result.get().getComponentsVersion());
  }

  @Test
  void testGetTenantThemeEncodesTenantID() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    runTenantThemeCall(apiProxy, s -> s.getTenantTheme("a b/c?d"));
    verify(apiProxy).get(eq(URI.create(TENANT_THEME_URI + "a%20b%2Fc%3Fd")), eq(TenantTheme.class));
  }

  @Test
  void testSetTenantThemeForInvalidArguments() {
    TenantTheme theme = mockTenantTheme();
    assertInvalid("TenantID", () -> flowService.setTenantTheme("", theme));
    assertInvalid("Styles", () -> flowService.setTenantTheme("someTenantID", null));
    assertInvalid("Styles", () -> flowService.setTenantTheme("someTenantID", new TenantTheme()));
    assertInvalid("Styles",
        () -> flowService.setTenantTheme("someTenantID", TenantTheme.builder().styles(Collections.emptyMap()).build()));
  }

  @Test
  void testSetTenantThemeForSuccess() throws Exception {
    TenantTheme theme = mockTenantTheme();
    TenantTheme request = TenantTheme.builder().styles(theme.getStyles()).build();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(theme).when(apiProxy).post(any(), any(), eq(TenantTheme.class));
    AtomicReference<TenantTheme> result = new AtomicReference<>();
    String auth = runTenantThemeCall(apiProxy, s -> result.set(s.setTenantTheme("someTenantID", request)));
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, auth);
    ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
    verify(apiProxy).post(eq(URI.create(TENANT_THEME_URI + "someTenantID")), body.capture(), eq(TenantTheme.class));
    assertEquals("{\"styles\":{\"light\":{\"logo\":\"data:image/png;base64,AA==\"},\"dark\":{}}}",
        new ObjectMapper().setSerializationInclusion(Include.NON_NULL).writeValueAsString(body.getValue()));
    assertEquals(theme.getStyles(), result.get().getStyles());
    assertEquals("1.2.3", result.get().getComponentsVersion());
  }

  @Test
  void testDeleteTenantThemeForEmptyTenantID() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    runTenantThemeCall(apiProxy, s -> assertInvalid("TenantID", () -> s.deleteTenantTheme(" ")));
    verify(apiProxy, never()).delete(any(), any(), any());
  }

  @Test
  void testDeleteTenantThemeForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    String auth = runTenantThemeCall(apiProxy, s -> s.deleteTenantTheme("someTenantID"));
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, auth);
    verify(apiProxy).delete(eq(URI.create(TENANT_THEME_URI + "someTenantID")), isNull(), eq(Void.class));
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycleTheme() throws Exception {
    FlowsResponse flows = flowService.listFlows();
    assertNotNull(flows.getFlows());
    Assertions.assertThat(flows.getFlows().size()).isGreaterThan(0);
    for (FlowMetadata f : flows.getFlows()) {
      Assertions.assertThat(f.getId()).isNotBlank();
    }
    String flowId = "sign-up-or-in";
    FlowResponse flowResponse = flowService.exportFlow(flowId);
    Assertions.assertThat(flowResponse.getScreens().size()).isGreaterThan(0);
    assertNotNull(flowResponse.getFlow());
    // flowResponse = flowService.importFlow(flowId, flowResponse.getFlow(), flowResponse.getScreens());
    // Assertions.assertThat(flowResponse.getScreens().size()).isGreaterThan(0);
    // assertNotNull(flowResponse.getFlow());
    Theme theme = flowService.exportTheme();
    assertNotNull(theme);
    Assertions.assertThat(theme.getId()).isNotBlank();
    assertNotNull(theme.getCssTemplate());
    theme = flowService.importTheme(theme);
    assertNotNull(theme);
    Assertions.assertThat(theme.getId()).isNotBlank();
    assertNotNull(theme.getCssTemplate());
  }

  private static FlowService mgmtFlowService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getFlowService();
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

  @Test
  void testExportFlowV2() throws Exception {
    FlowService service = mgmtFlowService();
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> service.exportFlowV2(" "));
    assertEquals("The FlowID argument is invalid", thrown.getMessage());

    AtomicReference<Map<String, Object>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"flow\":{\"flowId\":\"f1\",\"metadata\":{\"name\":\"n\","
        + "\"disabled\":true},\"contents\":{\"a\":1},\"screens\":[{\"screenId\":\"s1\",\"contents\":{}}],"
        + "\"references\":{\"oauth\":[\"google\"]},\"unknownField\":\"u\"}}",
        () -> res.set(service.exportFlowV2("f1")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/flow/export"));
    assertEquals(mapOf("flowId", "f1"), requestBody(request));
    Map<String, Object> flow = res.get();
    assertEquals("f1", flow.get("flowId"));
    assertEquals(mapOf("name", "n", "disabled", true), flow.get("metadata"));
    assertEquals(mapOf("a", 1), flow.get("contents"));
    assertEquals(Collections.singletonList(mapOf("screenId", "s1", "contents", Collections.emptyMap())),
        flow.get("screens"));
    assertEquals(mapOf("oauth", Collections.singletonList("google")), flow.get("references"));
    assertEquals("u", flow.get("unknownField"));

    captureRequest("{}", () -> res.set(service.exportFlowV2("f1")));
    assertNull(res.get());
  }

  @Test
  void testImportFlowV2() throws Exception {
    FlowService service = mgmtFlowService();
    Map<String, Object> flow = new HashMap<>();
    flow.put("flowId", "xyz");
    flow.put("metadata", mapOf("name", "n"));
    flow.put("contents", mapOf("a", 1));
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> service.importFlowV2("", flow));
    assertEquals("The FlowID argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> service.importFlowV2("f1", null));
    assertEquals("The Flow argument is invalid", thrown.getMessage());

    ClassicHttpRequest request = captureRequest("{}", () -> service.importFlowV2("f1", flow, "c"));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/flow/import"));
    Map<String, Object> expectedFlow = mapOf("flowId", "f1", "metadata", mapOf("name", "n"), "contents", mapOf("a", 1));
    assertEquals(mapOf("flow", expectedFlow, "changelog", "c"), requestBody(request));
    assertEquals("xyz", flow.get("flowId"));

    request = captureRequest("", () -> service.importFlowV2("f1", flow));
    assertEquals(mapOf("flow", expectedFlow), requestBody(request));
  }
}
