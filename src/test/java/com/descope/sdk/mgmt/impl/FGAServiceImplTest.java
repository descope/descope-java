package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.descope.enums.FGACheckPathStepType;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.fga.FGACheckInfo;
import com.descope.model.fga.FGACheckOptions;
import com.descope.model.fga.FGACheckPathStep;
import com.descope.model.fga.FGACheckResponse;
import com.descope.model.fga.FGACheckResponse.FGACheckResponseTuple;
import com.descope.model.fga.FGACheckResult;
import com.descope.model.fga.FGACheckTuple;
import com.descope.model.fga.FGACondition;
import com.descope.model.fga.FGAConditionParam;
import com.descope.model.fga.FGALoadSchemaResponse;
import com.descope.model.fga.FGALoadSchemaResponse.FGALoadSchemaConditions;
import com.descope.model.fga.FGAMappableResource;
import com.descope.model.fga.FGAMappableResourceQuery;
import com.descope.model.fga.FGAMappableResources;
import com.descope.model.fga.FGAMappableSchema;
import com.descope.model.fga.FGANode;
import com.descope.model.fga.FGANodeExpression;
import com.descope.model.fga.FGARelation;
import com.descope.model.fga.FGARelationDefinition;
import com.descope.model.fga.FGAResourceDetails;
import com.descope.model.fga.FGAResourceIdentifier;
import com.descope.model.fga.FGASchema;
import com.descope.model.fga.FGASchemaDefinition;
import com.descope.model.fga.FGASchemaDryDeletes;
import com.descope.model.fga.FGASchemaDryRunResponse;
import com.descope.model.mgmt.ManagementServices;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.FGAService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FGAServiceImplTest {

  @Mock
  private ApiProxy apiProxy;
  @Mock
  private Client client;
  private FGAServiceImpl fgaService;
  private FGAService integrationFgaService;

  @BeforeEach
  void setUp() {
    lenient().when(client.getProjectId()).thenReturn("test-project");
    lenient().when(client.getManagementKey()).thenReturn("test-key");
    fgaService = new FGAServiceImpl(client);
    
    // Setup integration test service with real client
    Client realClient = TestUtils.getClient();
    ManagementServices mgmtServices = ManagementServiceBuilder.buildServices(realClient);
    integrationFgaService = mgmtServices.getFgaService();
  }

  @Test
  void testSaveSchema_Success() throws Exception {
    FGASchema schema = new FGASchema("model AuthZ 1.0\ntype user\ntype doc\n  relation owner: user");
    
    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      fgaService.saveSchema(schema);

      verify(apiProxy).post(any(), any(), eq(Void.class));
    }
  }

  @Test
  void testSaveSchema_NullSchema() {
    assertThrows(ServerCommonException.class, () -> fgaService.saveSchema(null));
  }

  @Test
  void testSaveSchema_EmptyDSL() {
    FGASchema schema = new FGASchema("");
    assertThrows(ServerCommonException.class, () -> fgaService.saveSchema(schema));
  }

  @Test
  void testDryRunSchema_Success() throws Exception {
    FGASchema schema = new FGASchema("model AuthZ 1.0\ntype user");
    FGASchemaDryRunResponse response = new FGASchemaDryRunResponse(
        new FGASchemaDryDeletes(true, Arrays.asList("doc#viewer"), Arrays.asList("doc")));

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      when(apiProxy.post(any(), any(), eq(FGASchemaDryRunResponse.class))).thenReturn(response);

      FGASchemaDryRunResponse result = fgaService.dryRunSchema(schema);

      assertNotNull(result);
      assertTrue(result.getDeletesPreview().isHasDeletes());
      assertEquals(Arrays.asList("doc#viewer"), result.getDeletesPreview().getRelations());
      assertEquals(Arrays.asList("doc"), result.getDeletesPreview().getTypes());
    }
  }

  @Test
  void testDryRunSchema_NullSchema() {
    assertThrows(ServerCommonException.class, () -> fgaService.dryRunSchema(null));
  }

  @Test
  void testDryRunSchema_EmptyDSL() {
    assertThrows(ServerCommonException.class, () -> fgaService.dryRunSchema(new FGASchema("")));
  }

  @Test
  void testLoadSchema_Success() throws Exception {
    FGACondition condition = new FGACondition("IsAdmin",
        Arrays.asList(new FGAConditionParam("role", "string")), "role == \"admin\"");
    FGALoadSchemaResponse response = new FGALoadSchemaResponse("model AuthZ 1.0\ntype user", "v1",
        new FGALoadSchemaConditions(Arrays.asList(condition)));

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      when(apiProxy.get(any(), eq(FGALoadSchemaResponse.class))).thenReturn(response);

      FGASchema result = fgaService.loadSchema();

      assertNotNull(result);
      assertEquals("model AuthZ 1.0\ntype user", result.getDsl());
      assertEquals("v1", result.getVersion());
      assertEquals(1, result.getConditions().size());
      assertEquals("IsAdmin", result.getConditions().get(0).getName());
      assertEquals("role", result.getConditions().get(0).getParams().get(0).getName());
    }
  }

  @Test
  void testLoadSchema_ConditionsAreNeverNull() throws Exception {
    FGALoadSchemaResponse response = new FGALoadSchemaResponse("model AuthZ 1.0\ntype user", "v1", null);

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      when(apiProxy.get(any(), eq(FGALoadSchemaResponse.class))).thenReturn(response);

      assertTrue(fgaService.loadSchema().getConditions().isEmpty());
    }
  }

  @Test
  void testCreateRelations_Success() throws Exception {
    List<FGARelation> relations = Arrays.asList(
        new FGARelation("doc1", "document", "owner", "user1", "user")
    );

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      fgaService.createRelations(relations);

      verify(apiProxy).post(any(), any(), eq(Void.class));
    }
  }

  @Test
  void testCreateRelations_EmptyList() {
    assertThrows(ServerCommonException.class, () -> fgaService.createRelations(Arrays.asList()));
  }

  @Test
  void testDeleteRelations_Success() throws Exception {
    List<FGARelation> relations = Arrays.asList(
        new FGARelation("doc1", "document", "owner", "user1", "user")
    );

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      fgaService.deleteRelations(relations);

      verify(apiProxy).post(any(), any(), eq(Void.class));
    }
  }

  @Test
  void testCheck_Success() throws Exception {
    List<FGARelation> relations = Arrays.asList(
        new FGARelation("doc1", "document", "owner", "user1", "user")
    );

    FGACheckResponse response = new FGACheckResponse(Arrays.asList(
        new FGACheckResponseTuple(true, relations.get(0), FGACheckInfo.builder().direct(true).build())));

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      when(apiProxy.post(any(), any(), eq(FGACheckResponse.class))).thenReturn(response);

      List<FGACheckResult> results = fgaService.check(relations);

      assertNotNull(results);
      assertEquals(1, results.size());
      assertTrue(results.get(0).isAllowed());
      assertEquals(relations.get(0), results.get(0).getRelation());
      assertTrue(results.get(0).getInfo().isDirect());
    }
  }

  @SuppressWarnings("unchecked")
  @Test
  void testCheck_WithContext() throws Exception {
    List<FGARelation> relations = Arrays.asList(
        new FGARelation("doc1", "doc", "viewer", "user1", "user")
    );
    Map<String, Object> context = new HashMap<>();
    context.put("role", "admin");

    FGACheckInfo info = FGACheckInfo.builder().conditional(true).conditionalErr("bad type")
        .missingContext(Arrays.asList("action")).factUsed(true).build();
    FGACheckResponse response = new FGACheckResponse(Arrays.asList(
        new FGACheckResponseTuple(false, relations.get(0), info)));

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      when(apiProxy.post(any(), any(), eq(FGACheckResponse.class))).thenReturn(response);

      List<FGACheckResult> results = fgaService.check(relations, context);

      ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(any(), bodyCaptor.capture(), eq(FGACheckResponse.class));
      assertEquals(context, bodyCaptor.getValue().get("context"));

      FGACheckInfo resultInfo = results.get(0).getInfo();
      assertTrue(resultInfo.isConditional());
      assertTrue(resultInfo.isFactUsed());
      assertEquals("bad type", resultInfo.getConditionalErr());
      assertEquals(Arrays.asList("action"), resultInfo.getMissingContext());
    }
  }

  @SuppressWarnings("unchecked")
  @Test
  void testCheck_EmptyContextIsNotSent() throws Exception {
    List<FGARelation> relations = Arrays.asList(
        new FGARelation("doc1", "doc", "viewer", "user1", "user")
    );

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      when(apiProxy.post(any(), any(), eq(FGACheckResponse.class)))
          .thenReturn(new FGACheckResponse(Arrays.asList()));

      fgaService.check(relations, new HashMap<>());

      ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(any(), bodyCaptor.capture(), eq(FGACheckResponse.class));
      assertFalse(bodyCaptor.getValue().containsKey("context"));
    }
  }

  @Test
  void testCheck_MissingInfoIsNotNull() throws Exception {
    List<FGARelation> relations = Arrays.asList(
        new FGARelation("doc1", "doc", "viewer", "user1", "user")
    );
    FGACheckResponse response = new FGACheckResponse(Arrays.asList(
        new FGACheckResponseTuple(true, relations.get(0), null)));

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      when(apiProxy.post(any(), any(), eq(FGACheckResponse.class))).thenReturn(response);

      List<FGACheckResult> results = fgaService.check(relations);

      assertNotNull(results.get(0).getInfo());
      assertFalse(results.get(0).getInfo().isConditional());
      assertTrue(results.get(0).getInfo().getMissingContext().isEmpty());
    }
  }

  @SuppressWarnings("unchecked")
  @Test
  void testLoadResourcesDetails_Success() throws Exception {
    List<FGAResourceIdentifier> identifiers = Arrays.asList(
        new FGAResourceIdentifier("doc1", "document")
    );

    Map<String, Object> detailsMap = new HashMap<>();
    detailsMap.put("resourceId", "doc1");
    detailsMap.put("resourceType", "document");
    detailsMap.put("displayName", "Document 1");
    
    Map<String, Object> response = new HashMap<>();
    response.put("resourcesDetails", Arrays.asList(detailsMap));

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      when(apiProxy.postAndGetArray(any(), any(), any(TypeReference.class))).thenReturn(response);

      List<FGAResourceDetails> results = fgaService.loadResourcesDetails(identifiers);

      assertNotNull(results);
      assertEquals(1, results.size());
      assertEquals("doc1", results.get(0).getResourceId());
      assertEquals("document", results.get(0).getResourceType());
      assertEquals("Document 1", results.get(0).getDisplayName());
    }
  }

  @Test
  void testFgaCacheRouting() throws Exception {
    when(client.getUri()).thenReturn("https://api.descope.com");
    when(client.getFgaCacheUri()).thenReturn("https://cache.example.com/");

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      fgaService.check(Arrays.asList(new FGARelation("doc1", "doc", "viewer", "user1", "user")));
      fgaService.dryRunSchema(new FGASchema("model AuthZ 1.0\ntype user"));

      ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
      verify(apiProxy, times(2)).post(uriCaptor.capture(), any(), any());
      assertEquals("https://cache.example.com/v1/mgmt/fga/check", uriCaptor.getAllValues().get(0).toString());
      assertEquals("https://api.descope.com/v1/mgmt/fga/schema/dryrun",
          uriCaptor.getAllValues().get(1).toString());
    }
  }

  @Test
  void testFgaCacheRoutingUsesBaseUrlWhenNotConfigured() throws Exception {
    when(client.getUri()).thenReturn("https://api.descope.com");

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      fgaService.check(Arrays.asList(new FGARelation("doc1", "doc", "viewer", "user1", "user")));

      ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
      verify(apiProxy).post(uriCaptor.capture(), any(), any());
      assertEquals("https://api.descope.com/v1/mgmt/fga/check", uriCaptor.getValue().toString());
    }
  }

  @Test
  void testSaveResourcesDetails_Success() throws Exception {
    List<FGAResourceDetails> details = Arrays.asList(
        new FGAResourceDetails("doc1", "document", "Document 1")
    );

    try (MockedStatic<ApiProxyBuilder> mockedStatic = Mockito.mockStatic(ApiProxyBuilder.class)) {
      mockedStatic.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);

      fgaService.saveResourcesDetails(details);

      verify(apiProxy).post(any(), any(), eq(Void.class));
    }
  }

  private static final String HTTP_PROJECT_ID = "P123456789012345678901234567";
  private static final String HTTP_MGMT_KEY = "some-management-key";

  private static FGAService httpService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(HTTP_PROJECT_ID)
        .managementKey(HTTP_MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getFgaService();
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
      // Void calls never read the body
      lenient().when(entity.getContent())
          .thenReturn(new ByteArrayInputStream(responseBody.getBytes(StandardCharsets.UTF_8)));
      lenient().when(response.getEntity()).thenReturn(entity);
      return ((HttpClientResponseHandler) inv.getArgument(1)).handleResponse(response);
    }).when(httpClient).execute(captor.capture(), any(HttpClientResponseHandler.class));
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      call.run();
    }
    ClassicHttpRequest request = captor.getValue();
    assertEquals("Bearer " + HTTP_PROJECT_ID + ":" + HTTP_MGMT_KEY,
        request.getFirstHeader("Authorization").getValue());
    return request;
  }

  private static Map<?, ?> requestBody(ClassicHttpRequest request) throws IOException {
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new ObjectMapper().readValue(bs.toByteArray(), Map.class);
  }

  private static void assertInvalid(String name, Executable call) {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, call);
    assertEquals("The " + name + " argument is invalid", thrown.getMessage());
  }

  private static final String CHECK_RESPONSE_JSON = "{\"schemaVersion\":\"v-abc-123\",\"tuples\":[{\"allowed\":true,"
      + "\"tuple\":{\"resource\":\"doc1\",\"resourceType\":\"doc\",\"relation\":\"viewer\",\"target\":\"user1\","
      + "\"targetType\":\"user\"},\"info\":{\"direct\":true,\"conditional\":true,\"missingContext\":[\"ip\"],"
      + "\"conditionalErr\":\"err\",\"factUsed\":true,\"trueConditions\":[1,2],\"falseConditions\":[3],"
      + "\"error\":{\"status\":400,\"message\":\"m\"},"
      + "\"path\":{\"steps\":[{\"stepType\":\"RELATION\",\"permission\":\"view\",\"tuple\":{\"resource\":\"doc1\","
      + "\"resourceType\":\"doc\",\"relation\":\"owner\",\"target\":\"user1\",\"targetType\":\"user\"},"
      + "\"subPaths\":[{\"steps\":[{\"stepType\":\"SOMETHING_NEW\"}]}]}]}}}],\"unknownField\":1}";

  @Test
  void testCheckWithOptions() throws Exception {
    FGARelation relation = new FGARelation("doc1", "doc", "viewer", "user1", "user");
    Map<String, Object> context = new HashMap<>();
    context.put("ip", "1.2.3.4");
    FGACheckOptions options = FGACheckOptions.builder().computePaths(true).listConditions(true).build();
    AtomicReference<List<FGACheckResult>> results = new AtomicReference<>();

    ClassicHttpRequest request = captureRequest(CHECK_RESPONSE_JSON,
        () -> results.set(httpService().check(Arrays.asList(relation), context, options)));

    assertEquals("POST", request.getMethod());
    assertEquals("https://api.descope.com/v1/mgmt/fga/check", request.getUri().toString());
    Map<?, ?> body = requestBody(request);
    assertEquals(Arrays.asList(mapOf("resource", "doc1", "resourceType", "doc", "relation", "viewer",
        "target", "user1", "targetType", "user")), body.get("tuples"));
    assertEquals(context, body.get("context"));
    assertEquals(true, body.get("computePaths"));
    assertEquals(true, body.get("listConditions"));
    assertFalse(body.containsKey("checkTuples"));

    FGACheckResult result = results.get().get(0);
    assertTrue(result.isAllowed());
    assertEquals(relation, result.getRelation());
    FGACheckInfo info = result.getInfo();
    assertTrue(info.isDirect());
    assertTrue(info.isConditional());
    assertTrue(info.isFactUsed());
    assertEquals(Arrays.asList("ip"), info.getMissingContext());
    assertEquals("err", info.getConditionalErr());
    assertEquals(Arrays.asList(1, 2), info.getTrueConditions());
    assertEquals(Arrays.asList(3), info.getFalseConditions());
    assertEquals("v-abc-123", info.getSchemaVersion());
    FGACheckPathStep step = info.getPath().getSteps().get(0);
    assertEquals(FGACheckPathStepType.RELATION, step.getStepType());
    assertEquals("view", step.getPermission());
    assertEquals(new FGARelation("doc1", "doc", "owner", "user1", "user"), step.getTuple());
    assertEquals("SOMETHING_NEW", step.getSubPaths().get(0).getSteps().get(0).getStepType().getValue());
  }

  @Test
  void testCheck_OptionsNotSentWhenOff() throws Exception {
    FGARelation relation = new FGARelation("doc1", "doc", "viewer", "user1", "user");
    ClassicHttpRequest request = captureRequest("{\"tuples\":[{\"allowed\":true}]}",
        () -> httpService().check(Arrays.asList(relation), null, new FGACheckOptions()));
    Map<?, ?> body = requestBody(request);
    assertEquals(Collections.singleton("tuples"), body.keySet());

    AtomicReference<List<FGACheckResult>> results = new AtomicReference<>();
    request = captureRequest("{\"tuples\":[{\"allowed\":true}]}",
        () -> results.set(httpService().check(Arrays.asList(relation))));
    assertEquals(Collections.singleton("tuples"), requestBody(request).keySet());
    assertNull(results.get().get(0).getInfo().getSchemaVersion());
  }

  @Test
  void testCheckTuples() throws Exception {
    FGAService service = httpService();
    assertInvalid("check tuples list", () -> service.checkTuples(null, null, null));
    assertInvalid("check tuples list", () -> service.checkTuples(Collections.emptyList(), null, null));

    FGARelation relation = new FGARelation("doc1", "doc", "viewer", "user1", "user");
    Map<String, Object> tupleContext = new HashMap<>();
    tupleContext.put("ip", "5.6.7.8");
    Map<String, Object> context = new HashMap<>();
    context.put("ip", "1.2.3.4");
    List<FGACheckTuple> checkTuples = Arrays.asList(new FGACheckTuple(relation, tupleContext));
    AtomicReference<List<FGACheckResult>> results = new AtomicReference<>();

    ClassicHttpRequest request = captureRequest(CHECK_RESPONSE_JSON, () -> results.set(service.checkTuples(
        checkTuples, context, FGACheckOptions.builder().listConditions(true).build())));

    assertEquals("POST", request.getMethod());
    assertEquals("https://api.descope.com/v1/mgmt/fga/check", request.getUri().toString());
    Map<?, ?> body = requestBody(request);
    assertEquals(Arrays.asList(mapOf("tuple", mapOf("resource", "doc1", "resourceType", "doc",
        "relation", "viewer", "target", "user1", "targetType", "user"), "context", tupleContext)),
        body.get("checkTuples"));
    assertEquals(context, body.get("context"));
    assertEquals(true, body.get("listConditions"));
    assertFalse(body.containsKey("tuples"));
    assertFalse(body.containsKey("computePaths"));

    assertTrue(results.get().get(0).isAllowed());
    assertEquals("v-abc-123", results.get().get(0).getInfo().getSchemaVersion());
  }

  @Test
  void testDeleteAllRelations() throws Exception {
    ClassicHttpRequest request = captureRequest("{}", () -> httpService().deleteAllRelations());
    assertEquals("DELETE", request.getMethod());
    assertEquals("https://api.descope.com/v1/mgmt/fga/relations", request.getUri().toString());
  }

  private static final String MAPPABLE_RESOURCES_JSON = "[{\"type\":\"doc\",\"resources\":[{\"resource\":\"doc1\","
      + "\"displayName\":\"Doc 1\"}]}]";

  private static void assertMappableResources(List<FGAMappableResources> resources) {
    assertEquals(1, resources.size());
    assertEquals("doc", resources.get(0).getType());
    assertEquals(new FGAMappableResource("doc1", "Doc 1"), resources.get(0).getResources().get(0));
  }

  @Test
  void testLoadMappableSchema() throws Exception {
    FGAService service = httpService();
    assertInvalid("tenantId", () -> service.loadMappableSchema(null));
    assertInvalid("tenantId", () -> service.loadMappableSchema("", 10L));

    String json = "{\"schema\":{\"name\":\"s\",\"namespaces\":[{\"name\":\"doc\",\"relationDefinitions\":[{"
        + "\"name\":\"viewer\",\"complexDefinition\":{\"nType\":\"union\",\"children\":[{\"nType\":\"child\","
        + "\"expression\":{\"neType\":\"self\",\"relationDefinition\":\"rd\",\"relationDefinitionNamespace\":\"rdn\","
        + "\"targetRelationDefinition\":\"trd\",\"targetRelationDefinitionNamespace\":\"trdn\"}}]}}]}],"
        + "\"conditions\":[{\"name\":\"c\",\"params\":[{\"name\":\"ip\",\"type\":\"string\"}],\"expression\":\"e\","
        + "\"builtin\":true,\"checkedExpr\":\"ce\",\"id\":7}]},\"mappableResources\":" + MAPPABLE_RESOURCES_JSON + "}";
    AtomicReference<FGAMappableSchema> result = new AtomicReference<>();

    ClassicHttpRequest request = captureRequest(json, () -> result.set(service.loadMappableSchema("t1", 10L)));

    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/fga/mappable/schema", request.getUri().getPath());
    String query = request.getUri().getRawQuery();
    assertTrue(query.contains("tenantId=t1"));
    assertTrue(query.contains("resourcesLimit=10"));

    FGASchemaDefinition schema = result.get().getSchema();
    assertEquals("s", schema.getName());
    FGARelationDefinition rd = schema.getNamespaces().get(0).getRelationDefinitions().get(0);
    assertEquals("doc", schema.getNamespaces().get(0).getName());
    assertEquals("viewer", rd.getName());
    assertEquals("union", rd.getComplexDefinition().getNType());
    FGANode child = rd.getComplexDefinition().getChildren().get(0);
    assertEquals("child", child.getNType());
    assertEquals(new FGANodeExpression("self", "rd", "rdn", "trd", "trdn"), child.getExpression());
    FGACondition condition = schema.getConditions().get(0);
    assertEquals("c", condition.getName());
    assertEquals(new FGAConditionParam("ip", "string"), condition.getParams().get(0));
    assertEquals("e", condition.getExpression());
    assertTrue(condition.isBuiltin());
    assertEquals("ce", condition.getCheckedExpr());
    assertEquals(Integer.valueOf(7), condition.getId());
    assertMappableResources(result.get().getMappableResources());

    request = captureRequest("{}", () -> service.loadMappableSchema("t1"));
    assertEquals("tenantId=t1", request.getUri().getRawQuery());
  }

  @Test
  void testSearchMappableResources() throws Exception {
    FGAService service = httpService();
    assertInvalid("tenantId", () -> service.searchMappableResources(null, null, null));
    assertInvalid("tenantId", () -> service.searchMappableResources(" ", null, 5L));

    List<FGAMappableResourceQuery> queries = Arrays.asList(new FGAMappableResourceQuery("doc", Arrays.asList("do")));
    AtomicReference<List<FGAMappableResources>> result = new AtomicReference<>();

    ClassicHttpRequest request = captureRequest("{\"mappableResources\":" + MAPPABLE_RESOURCES_JSON + "}",
        () -> result.set(service.searchMappableResources("t1", queries, 5L)));

    assertEquals("POST", request.getMethod());
    assertEquals("https://api.descope.com/v1/mgmt/fga/mappable/resources", request.getUri().toString());
    assertEquals(mapOf("tenantId", "t1", "resourcesQueries",
        Arrays.asList(mapOf("type", "doc", "queries", Arrays.asList("do"))), "resourcesLimit", "5"),
        requestBody(request));
    assertMappableResources(result.get());

    request = captureRequest("{}", () -> result.set(service.searchMappableResources("t1", null, null)));
    assertEquals(mapOf("tenantId", "t1"), requestBody(request));
    assertTrue(result.get().isEmpty());
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() throws Exception {
    // Define test relations that will be used throughout the test
    List<FGARelation> relations = Arrays.asList(
        // Organization membership
        new FGARelation("org1", "organization", "member", "user1", "user"),
        new FGARelation("org1", "organization", "admin", "user2", "user"),
        
        // Document ownership and hierarchy
        new FGARelation("doc1", "document", "parent", "org1", "organization"),
        new FGARelation("doc1", "document", "owner", "user1", "user"),
        new FGARelation("doc1", "document", "editor", "user3", "user")
    );
    
    // Clean up any existing test relations from previous failed runs
    try {
      integrationFgaService.deleteRelations(relations);
    } catch (Exception e) {
      // Ignore errors - relations might not exist
    }
    
    // Load test schema from file
    String schemaContent = loadTestSchema();
    FGASchema testSchema = new FGASchema(schemaContent);
    
    // Save the test schema
    integrationFgaService.saveSchema(testSchema);
    
    integrationFgaService.createRelations(relations);
    
    // Perform authorization checks
    List<FGARelation> checkRelations = Arrays.asList(
        // Test direct relations
        new FGARelation("doc1", "document", "owner", "user1", "user"),
        new FGARelation("doc1", "document", "editor", "user3", "user"),
        new FGARelation("org1", "organization", "admin", "user2", "user"),
        
        // Test can_edit permission (combines editor, owner, and parent.admin)
        new FGARelation("doc1", "document", "can_edit", "user1", "user"), // owner
        new FGARelation("doc1", "document", "can_edit", "user3", "user"), // editor  
        new FGARelation("doc1", "document", "can_edit", "user2", "user"), // parent.admin
        
        // Test access that should fail
        new FGARelation("doc1", "document", "can_edit", "user4", "user"), // no access
        new FGARelation("doc1", "document", "owner", "user4", "user") // no ownership
    );
    
    List<FGACheckResult> results = integrationFgaService.check(checkRelations);
    
    // Validate authorization results
    assertNotNull(results);
    assertEquals(8, results.size());
    
    // Test direct relations should succeed
    assertEquals(true, results.get(0).isAllowed()); // user1 is owner of doc1
    assertEquals(true, results.get(1).isAllowed()); // user3 is editor of doc1
    assertEquals(true, results.get(2).isAllowed()); // user2 is admin of org1
    
    // Test can_edit permission should succeed
    assertEquals(true, results.get(3).isAllowed()); // user1 can_edit (owner)
    assertEquals(true, results.get(4).isAllowed()); // user3 can_edit (editor)
    assertEquals(true, results.get(5).isAllowed()); // user2 can_edit (parent.admin)
    
    // Test access that should fail
    assertEquals(false, results.get(6).isAllowed()); // user4 cannot edit (no access)
    assertEquals(false, results.get(7).isAllowed()); // user4 is not owner
    
    // Test resource details
    List<FGAResourceIdentifier> identifiers = Arrays.asList(
        new FGAResourceIdentifier("doc1", "document"),
        new FGAResourceIdentifier("org1", "organization")
    );
    
    List<FGAResourceDetails> resourceDetails = Arrays.asList(
        new FGAResourceDetails("doc1", "document", "Test Document 1"),
        new FGAResourceDetails("org1", "organization", "Test Organization 1")
    );
    
    // Save resource details
    integrationFgaService.saveResourcesDetails(resourceDetails);
    
    // Load and verify resource details
    List<FGAResourceDetails> loadedDetails = integrationFgaService.loadResourcesDetails(identifiers);
    assertNotNull(loadedDetails);
    assertEquals(2, loadedDetails.size());
    
    // Clean up - delete the test relations
    integrationFgaService.deleteRelations(relations);
  }
  
  private String loadTestSchema() throws IOException {
    return new String(Files.readAllBytes(Paths.get("src/test/data/fga-schema.txt")));
  }
}
