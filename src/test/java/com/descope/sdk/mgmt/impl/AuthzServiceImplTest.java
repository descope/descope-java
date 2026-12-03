package com.descope.sdk.mgmt.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.authz.HasRelationsResponse;
import com.descope.model.authz.LoadSchemaResponse;
import com.descope.model.authz.Modified;
import com.descope.model.authz.Namespace;
import com.descope.model.authz.Relation;
import com.descope.model.authz.RelationDefinition;
import com.descope.model.authz.RelationQuery;
import com.descope.model.authz.RelationsResponse;
import com.descope.model.authz.ResourcesResponse;
import com.descope.model.authz.Schema;
import com.descope.model.authz.WhoCanAccessResponse;
import com.descope.model.client.Client;
import com.descope.model.mgmt.ManagementServices;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.AuthzService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.Period;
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
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class AuthzServiceImplTest {
  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private AuthzService authzService;

  private static AuthzService httpAuthzService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .build();
    return ManagementServiceBuilder.buildServices(client).getAuthzService();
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
    assertEquals("POST", request.getMethod());
    assertEquals("Bearer " + MGMT_PROJECT_ID + ":" + MGMT_KEY, request.getFirstHeader("Authorization").getValue());
    return request;
  }

  private static Map<?, ?> requestBody(ClassicHttpRequest request) throws IOException {
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new ObjectMapper().readValue(bs.toByteArray(), Map.class);
  }

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    ManagementServices mgmtServices = ManagementServiceBuilder.buildServices(client);
    this.authzService = mgmtServices.getAuthzService();
  }

  @Test
  void testSaveSchemaForNoSchema() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.saveSchema(null, false));
    assertNotNull(thrown);
    assertEquals("The schema argument is invalid", thrown.getMessage());
  }

  @Test
  void testSaveSchemaForEmptySchema() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.saveSchema(new Schema(), false));
    assertNotNull(thrown);
    assertEquals("The schema argument is invalid", thrown.getMessage());
  }

  @Test
  void testSaveSchemaForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.saveSchema(Schema.builder().namespaces(Arrays.asList(new Namespace())).build(), false);
    }
  }

  @Test
  void testDeleteSchemaForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.deleteSchema();
    }
  }

  @Test
  void testLoadSchemaForSuccess() {
    LoadSchemaResponse schemaResponse = new LoadSchemaResponse(new Schema("kuku", null));
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(schemaResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      Schema schema = authzService.loadSchema();
      assertNotNull(schema);
      assertEquals("kuku", schema.getName());
    }
  }

  @Test
  void testSaveNamespaceForInvalidNamespace() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.saveNamespace(null, null, null));
    assertNotNull(thrown);
    assertEquals("The namespace argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.saveNamespace(new Namespace(), null, null));
    assertNotNull(thrown);
    assertEquals("The namespace argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.saveNamespace(Namespace.builder().name("kuku").build(), null, null));
    assertNotNull(thrown);
    assertEquals("The namespace argument is invalid", thrown.getMessage());
  }

  @Test
  void testSaveNamespaceForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.saveNamespace(new Namespace("kuku", Arrays.asList(new RelationDefinition())), null, null);
    }
  }

  @Test
  void testDeleteNamespaceForNoName() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.deleteNamespace(null, null));
    assertNotNull(thrown);
    assertEquals("The name argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteNamespaceForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.deleteNamespace("kuku", null);
    }
  }

  @Test
  void testSaveRelationDefinitionForInvalidRD() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.saveRelationDefinition(null, null, null, null));
    assertNotNull(thrown);
    assertEquals("The relationDefinition argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.saveRelationDefinition(new RelationDefinition(), null, null, null));
    assertNotNull(thrown);
    assertEquals("The relationDefinition argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.saveRelationDefinition(RelationDefinition.builder().name("kuku").build(),
              null, null, null));
    assertNotNull(thrown);
    assertEquals("The namespace argument is invalid", thrown.getMessage());
  }

  @Test
  void testSaveRelationDefinitionForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.saveRelationDefinition(new RelationDefinition("kuku", null), "kiki", null, null);
    }
  }

  @Test
  void testDeleteRelationDefinitionForNoName() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.deleteRelationDefinition(null, null, null));
    assertNotNull(thrown);
    assertEquals("The name argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.deleteRelationDefinition("kuku", null, null));
    assertNotNull(thrown);
    assertEquals("The namespace argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteRelationDefinitionForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.deleteRelationDefinition("kuku", "kiki", null);
    }
  }

  @Test
  void testCreateRelationsForNoRelations() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.createRelations(null));
    assertNotNull(thrown);
    assertEquals("The relations argument is invalid", thrown.getMessage());
  }

  @Test
  void testCreateRelationsForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.createRelations(Arrays.asList(new Relation()));
    }
  }

  @Test
  void testDeleteRelationsForNoRelations() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.deleteRelations(null));
    assertNotNull(thrown);
    assertEquals("The relations argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteRelationsForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.deleteRelations(Arrays.asList(new Relation()));
    }
  }

  @Test
  void testDeleteRelationsForResourcesForNoResources() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.deleteRelationsForResources(null));
    assertNotNull(thrown);
    assertEquals("The resources argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteRelationsForResourcesForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(null).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.deleteRelationsForResources(Arrays.asList("kuku"));
    }
  }

  @Test
  void testHasRelationsForNoQueries() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.hasRelations(null));
    assertNotNull(thrown);
    assertEquals("The relationQueries argument is invalid", thrown.getMessage());
  }

  @Test
  void testHasRelationsForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new HasRelationsResponse(Arrays.asList(new RelationQuery()))).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.hasRelations(Arrays.asList(new RelationQuery()));
    }
  }

  @Test
  void testWhoCanAccessForInvalidInputs() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whoCanAccess(null, null, null));
    assertNotNull(thrown);
    assertEquals("The resource argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whoCanAccess("kuku", null, null));
    assertNotNull(thrown);
    assertEquals("The relationDefinition argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whoCanAccess("kuku", "kiki", null));
    assertNotNull(thrown);
    assertEquals("The namespace argument is invalid", thrown.getMessage());
  }

  @Test
  void testWhoCanAccessForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new WhoCanAccessResponse(Arrays.asList("kuku"))).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.whoCanAccess("kiki", "kuku", "kaka");
    }
  }

  @SuppressWarnings("unchecked")
  @Test
  void testWhoCanAccessWithContext() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new WhoCanAccessResponse(Arrays.asList("kuku"))).when(apiProxy).post(any(), any(), any());
    Map<String, Object> context = new HashMap<>();
    context.put("role", "admin");
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.whoCanAccess("kiki", "kuku", "kaka", context);

      ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(any(), bodyCaptor.capture(), any());
      assertEquals(context, bodyCaptor.getValue().get("context"));
    }
  }

  @SuppressWarnings("unchecked")
  @Test
  void testWhoCanAccessWithEmptyContext() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new WhoCanAccessResponse(Arrays.asList("kuku"))).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.whoCanAccess("kiki", "kuku", "kaka", new HashMap<>());

      ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(any(), bodyCaptor.capture(), any());
      assertFalse(bodyCaptor.getValue().containsKey("context"));
    }
  }

  @Test
  void testResourceRelationsForNoResource() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.resourceRelations(null));
    assertNotNull(thrown);
    assertEquals("The resource argument is invalid", thrown.getMessage());
  }

  @Test
  void testResourceRelationsForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new RelationsResponse(Arrays.asList(new Relation()))).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.resourceRelations("kiki");
    }
  }

  @Test
  void testUsersRelationsForNoUsers() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.targetsRelations(null));
    assertNotNull(thrown);
    assertEquals("The targets argument is invalid", thrown.getMessage());
  }

  @Test
  void testUsersRelationsForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new RelationsResponse(Arrays.asList(new Relation()))).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.targetsRelations(Arrays.asList("kiki"));
    }
  }

  @Test
  void testWhatCanTargetAccessForNoTarget() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whatCanTargetAccess(null));
    assertNotNull(thrown);
    assertEquals("The target argument is invalid", thrown.getMessage());
  }

  @Test
  void testWhatCanTargetAccessForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new RelationsResponse(Arrays.asList(new Relation()))).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.whatCanTargetAccess("kiki");
    }
  }

  @Test
  void testFgaCacheRouting() {
    Client client = Client.builder().uri("https://api.descope.com").fgaCacheUri("https://cache.example.com/")
        .projectId("someProjectId").managementKey("someManagementKey").build();
    AuthzService cachedAuthzService = ManagementServiceBuilder.buildServices(client).getAuthzService();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new RelationsResponse(Arrays.asList(new Relation()))).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      cachedAuthzService.whatCanTargetAccess("kiki");
      cachedAuthzService.resourceRelations("kuku");

      ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
      verify(apiProxy, times(2)).post(uriCaptor.capture(), any(), any());
      assertEquals("https://cache.example.com/v1/mgmt/authz/re/targetall",
          uriCaptor.getAllValues().get(0).toString());
      assertEquals("https://api.descope.com/v1/mgmt/authz/re/resource",
          uriCaptor.getAllValues().get(1).toString());
    }
  }

  @SuppressWarnings("unchecked")
  @Test
  void testWhatCanTargetAccessWithContext() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new RelationsResponse(Arrays.asList(new Relation()))).when(apiProxy).post(any(), any(), any());
    Map<String, Object> context = new HashMap<>();
    context.put("role", "admin");
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.whatCanTargetAccess("kiki", context);

      ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(any(), bodyCaptor.capture(), any());
      assertEquals(context, bodyCaptor.getValue().get("context"));
    }
  }

  @Test
  void testWhatCanTargetAccessWithRelationForNoTarget() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whatCanTargetAccessWithRelation(null, null, null));
    assertNotNull(thrown);
    assertEquals("The target argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whatCanTargetAccessWithRelation("t", null, null));
    assertNotNull(thrown);
    assertEquals("The relationDefinition argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whatCanTargetAccessWithRelation("t", "rd", null));
    assertNotNull(thrown);
    assertEquals("The namespace argument is invalid", thrown.getMessage());
  }

  @Test
  void testWhatCanTargetAccessWithRelationForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new ResourcesResponse(Arrays.asList(""))).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      authzService.whatCanTargetAccessWithRelation("kiki", "rd", "ns");
    }
  }

  @Test
  void testDeleteResourceRelationsForResourcesForNoResources() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.deleteResourceRelationsForResources(null));
    assertEquals("The resources argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.deleteResourceRelationsForResources(Collections.emptyList()));
    assertEquals("The resources argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteResourceRelationsForResourcesForSuccess() throws IOException {
    AuthzService service = httpAuthzService();
    ClassicHttpRequest request = captureRequest("{}",
        () -> service.deleteResourceRelationsForResources(Arrays.asList("r1", "r2")));
    assertEquals("/v1/mgmt/authz/re/deleteresourcesrelations", request.getRequestUri());
    Map<String, Object> expected = new HashMap<>();
    expected.put("resources", Arrays.asList("r1", "r2"));
    assertEquals(expected, requestBody(request));
  }

  @Test
  void testWhoCanAccessWithTargetTypeForInvalidInputs() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whoCanAccess(null, "rd", "ns", "user", null));
    assertEquals("The resource argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whoCanAccess("r", null, "ns", "user", null));
    assertEquals("The relationDefinition argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whoCanAccess("r", "rd", null, "user", null));
    assertEquals("The namespace argument is invalid", thrown.getMessage());
  }

  @Test
  void testWhoCanAccessWithTargetType() throws IOException {
    AuthzService service = httpAuthzService();
    Map<String, Object> context = new HashMap<>();
    context.put("role", "admin");
    AtomicReference<List<String>> result = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"targets\":[\"u1\",\"u2\"],\"unknown\":1}",
        () -> result.set(service.whoCanAccess("doc1", "viewer", "doc", "user", context)));
    assertEquals("/v1/mgmt/authz/re/who", request.getRequestUri());
    Map<String, Object> expected = new HashMap<>();
    expected.put("resource", "doc1");
    expected.put("relationDefinition", "viewer");
    expected.put("namespace", "doc");
    expected.put("targetType", "user");
    expected.put("context", context);
    assertEquals(expected, requestBody(request));
    assertEquals(Arrays.asList("u1", "u2"), result.get());
  }

  @Test
  void testWhoCanAccessWithoutTargetType() throws IOException {
    AuthzService service = httpAuthzService();
    ClassicHttpRequest request = captureRequest("{}",
        () -> service.whoCanAccess("doc1", "viewer", "doc", "", null));
    Map<?, ?> body = requestBody(request);
    assertFalse(body.containsKey("targetType"));
    assertFalse(body.containsKey("context"));
  }

  @Test
  void testWhatCanTargetAccessReadsTargetNamespace() throws IOException {
    AuthzService service = httpAuthzService();
    AtomicReference<List<Relation>> result = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"relations\":[{\"resource\":\"doc1\","
        + "\"relationDefinition\":\"viewer\",\"namespace\":\"doc\",\"target\":\"u1\","
        + "\"targetNamespace\":\"user\",\"targetSetResource\":\"g1\",\"targetSetRelationDefinition\":\"member\","
        + "\"targetSetRelationDefinitionNamespace\":\"group\",\"unknown\":1}]}",
        () -> result.set(service.whatCanTargetAccess("u1")));
    assertEquals("/v1/mgmt/authz/re/targetall", request.getRequestUri());
    Relation relation = result.get().get(0);
    assertEquals("doc1", relation.getResource());
    assertEquals("viewer", relation.getRelationDefinition());
    assertEquals("doc", relation.getNamespace());
    assertEquals("u1", relation.getTarget());
    assertEquals("user", relation.getTargetNamespace());
    assertEquals("g1", relation.getTargetSetResource());
    assertEquals("member", relation.getTargetSetRelationDefinition());
    assertEquals("group", relation.getTargetSetRelationDefinitionNamespace());
  }

  @Test
  void testRelationOmitsUnsetTargetNamespace() throws IOException {
    AuthzService service = httpAuthzService();
    ClassicHttpRequest request = captureRequest("{}",
        () -> service.createRelations(Arrays.asList(new Relation("doc1", "viewer", "doc", "u1", null, null, null,
            null))));
    Map<?, ?> relation = (Map<?, ?>) ((List<?>) requestBody(request).get("relations")).get(0);
    assertFalse(relation.containsKey("targetNamespace"));
  }

  @Test
  void testWhatCanTargetAccessWithRelationWithContextForInvalidInputs() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whatCanTargetAccessWithRelation(null, "rd", "ns", null));
    assertEquals("The target argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whatCanTargetAccessWithRelation("t", null, "ns", null));
    assertEquals("The relationDefinition argument is invalid", thrown.getMessage());
    thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.whatCanTargetAccessWithRelation("t", "rd", null, null));
    assertEquals("The namespace argument is invalid", thrown.getMessage());
  }

  @Test
  void testWhatCanTargetAccessWithRelationWithContext() throws IOException {
    AuthzService service = httpAuthzService();
    Map<String, Object> context = new HashMap<>();
    context.put("role", "admin");
    AtomicReference<List<Relation>> result = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"resources\":[\"doc1\"],\"unknown\":1}",
        () -> result.set(service.whatCanTargetAccessWithRelation("u1", "viewer", "doc", context)));
    assertEquals("/v1/mgmt/authz/re/targetwithrelation", request.getRequestUri());
    Map<String, Object> expected = new HashMap<>();
    expected.put("target", "u1");
    expected.put("relationDefinition", "viewer");
    expected.put("namespace", "doc");
    expected.put("context", context);
    assertEquals(expected, requestBody(request));
    assertEquals(1, result.get().size());
    Relation relation = result.get().get(0);
    assertEquals("doc1", relation.getResource());
    assertEquals("u1", relation.getTarget());
    assertEquals("viewer", relation.getRelationDefinition());
    assertEquals("doc", relation.getNamespace());
  }

  @Test
  void testWhatCanTargetAccessWithRelationForMissingResources() throws IOException {
    AuthzService service = httpAuthzService();
    AtomicReference<List<Relation>> result = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{}",
        () -> result.set(service.whatCanTargetAccessWithRelation("u1", "viewer", "doc", new HashMap<>())));
    assertFalse(requestBody(request).containsKey("context"));
    assertTrue(result.get().isEmpty());
  }

  @Test
  void testGetModifiedForWrongSince() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> authzService.getModified(Instant.now().minus(Period.ofDays(2))));
    assertNotNull(thrown);
    assertEquals("The since argument is invalid", thrown.getMessage());
  }

  @Test
  void testGetModifiedForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new Modified(null, null, true)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      Modified modified = authzService.getModified(null);
      assertTrue(modified.isSchemaChanged());
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() throws Exception {
    ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
    mapper.findAndRegisterModules();
    Schema s = mapper.readValue(new File("src/test/data/files.yaml"), Schema.class);
    Schema existingSchema = authzService.loadSchema();
    if (!existingSchema.getName().equals(s.getName())) {
      authzService.deleteSchema();
      authzService.saveSchema(s, true);
      authzService.createRelations(Arrays.asList(
        new Relation("Dev", "parent", "org", "Descope", null, null, null, null),
        new Relation("Sales", "parent", "org", "Descope", null, null, null, null),
        new Relation("Dev", "member", "org", "u1", null, null, null, null),
        new Relation("Dev", "member", "org", "u3", null, null, null, null),
        new Relation("Sales", "member", "org", "u2", null, null, null, null),
        new Relation("Presentations", "parent", "folder", "Internal", null, null, null, null),
        new Relation("roadmap.ppt", "parent", "doc", "Presentations", null, null, null, null),
        new Relation("roadmap.ppt", "owner", "doc", "u1", null, null, null, null),
        new Relation("Internal", "viewer", "folder", null, "Descope", "member", "org", null),
        new Relation("Presentations", "editor", "folder", null, "Sales", "member", "org", null)
      ));
    }
    List<RelationQuery> resp = authzService.hasRelations(Arrays.asList(
      new RelationQuery("roadmap.ppt", "owner", "doc", "u1", false),
      new RelationQuery("roadmap.ppt", "editor", "doc", "u1", false),
      new RelationQuery("roadmap.ppt", "viewer", "doc", "u1", false),
      new RelationQuery("roadmap.ppt", "viewer", "doc", "u3", false),
      new RelationQuery("roadmap.ppt", "editor", "doc", "u3", false),
      new RelationQuery("roadmap.ppt", "editor", "doc", "u2", false)
    ));
    assertTrue(resp.get(0).isHasRelation());
    assertTrue(resp.get(1).isHasRelation());
    assertTrue(resp.get(2).isHasRelation());
    assertTrue(resp.get(3).isHasRelation());
    assertFalse(resp.get(4).isHasRelation());
    assertTrue(resp.get(5).isHasRelation());
    List<String> respWho = authzService.whoCanAccess("roadmap.ppt", "editor", "doc");
    assertThat(respWho).hasSameElementsAs(Arrays.asList("u1", "u2"));
    List<Relation> respResourceRelations = authzService.resourceRelations("roadmap.ppt");
    assertThat(respResourceRelations).size().isEqualTo(2);
    List<Relation> respUsersRelations = authzService.targetsRelations(Arrays.asList("u1"));
    assertThat(respUsersRelations).size().isEqualTo(2);
    List<Relation> respWhat = authzService.whatCanTargetAccess("u1");
    assertThat(respWhat).size().isEqualTo(7);
    respWhat = authzService.whatCanTargetAccessWithRelation("u1", "viewer", "doc");
    assertThat(respWhat).size().isEqualTo(1);
  }
}
