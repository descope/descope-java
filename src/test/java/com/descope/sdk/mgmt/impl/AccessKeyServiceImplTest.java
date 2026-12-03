package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.descope.model.auth.AssociatedTenant;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.mgmt.AccessKeyRequest;
import com.descope.model.mgmt.AccessKeyResponse;
import com.descope.model.mgmt.AccessKeyResponseDetails;
import com.descope.model.mgmt.AccessKeyResponseList;
import com.descope.model.mgmt.AccessKeySearchRequest;
import com.descope.model.mgmt.AccessKeyUpdateRequest;
import com.descope.model.mgmt.AssociatedTenantList;
import com.descope.model.mgmt.SortField;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.AccessKeyService;
import com.descope.utils.MgmtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class AccessKeyServiceImplTest {
  private final List<String> mockRoles = Arrays.asList("Test");
  private final AssociatedTenant associatedTenant = new AssociatedTenant("test", "", mockRoles);
  private final List<AssociatedTenant> mockKeyTenants = Arrays.asList(associatedTenant);
  private final AccessKeyResponseDetails mockResponse =
      AccessKeyResponseDetails.builder()
          .keyTenants(mockKeyTenants)
          .name("name")
          .roleNames(mockRoles)
          .id("id")
          .createdBy("TestUser")
          .createdTime(123456789023L)
          .build();
  private final AccessKeyResponse mockAccessResponse = new AccessKeyResponse(mockResponse, "text");
  private AccessKeyService accessKeyService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.accessKeyService =
        ManagementServiceBuilder.buildServices(client).getAccessKeyService();
  }

  @Test
  void testCreateForEmptyName() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> accessKeyService.create("", 10, mockRoles, mockKeyTenants));
    assertNotNull(thrown);
    assertEquals("The req.Name argument is invalid", thrown.getMessage());
  }

  @Test
  void testCreateForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockAccessResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      AccessKeyResponse response = accessKeyService.create("Test", 10, mockRoles, mockKeyTenants);
      assertNotNull(response);
    }
  }

  @Test
  void testLoadForEmptyId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> accessKeyService.load(""));
    assertNotNull(thrown);
    assertEquals("The Id argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockAccessResponse).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      AccessKeyResponse response = accessKeyService.load("Id");
      Assertions.assertThat(response.getKey().getId()).isNotBlank();
    }
  }

  @Test
  void testUpdateForEmptyName() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> accessKeyService.update("Id", ""));
    assertNotNull(thrown);
    assertEquals("The req.Name argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockAccessResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      AccessKeyResponse response = accessKeyService.update("Test", "name");
      Assertions.assertThat(response.getKey().getId()).isNotBlank();
    }
  }

  @Test
  void testUpdateForEmptyId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> accessKeyService.update("", "Krishna"));
    assertNotNull(thrown);
    assertEquals("The req.Id argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeactivateForEmptyId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> accessKeyService.deactivate(""));
    assertNotNull(thrown);
    assertEquals("The Id argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeactivateForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockAccessResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      AccessKeyResponse response = accessKeyService.deactivate("Test");
      Assertions.assertThat(response.getKey().getId()).isNotBlank();
    }
  }

  @Test
  void testActivateForEmptyId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> accessKeyService.activate(""));
    assertNotNull(thrown);
    assertEquals("The Id argument is invalid", thrown.getMessage());
  }

  @Test
  void testActivateForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockAccessResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      AccessKeyResponse response = accessKeyService.activate("Test");
      Assertions.assertThat(response.getKey().getId()).isNotBlank();
    }
  }

  @Test
  void testDeleteForEmptyId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> accessKeyService.delete(""));
    assertNotNull(thrown);
    assertEquals("The Id argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      accessKeyService.delete("Test");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";
  private static final String KEY_JSON = "{\"id\":\"k1\",\"name\":\"n\",\"boundUserId\":\"u1\","
      + "\"customClaims\":{\"c1\":\"v1\"},\"customAttributes\":{\"a1\":\"v1\"},\"unknownField\":1}";

  private static AccessKeyService httpService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getAccessKeyService();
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

  private static void assertKey(AccessKeyResponseDetails key) {
    assertEquals("k1", key.getId());
    assertEquals("n", key.getName());
    assertEquals("u1", key.getBoundUserId());
    assertEquals(mapOf("c1", "v1"), key.getCustomClaims());
    assertEquals(mapOf("a1", "v1"), key.getCustomAttributes());
  }

  @Test
  void testLoadReadsKeyFields() throws Exception {
    AccessKeyService service = httpService();
    AtomicReference<AccessKeyResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"key\":" + KEY_JSON + "}", () -> res.set(service.load("k1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/accesskey?id=k1"));
    assertKey(res.get().getKey());
  }

  @Test
  void testCreateWithCustomAttributes() throws Exception {
    AccessKeyService service = httpService();
    AtomicReference<AccessKeyResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"cleartext\":\"ct\",\"key\":" + KEY_JSON + "}",
        () -> res.set(service.create(AccessKeyRequest.builder()
            .name("n")
            .customAttributes(mapOf("a1", "v1"))
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/accesskey/create"));
    assertEquals(mapOf("name", "n", "expireTime", 0, "customAttributes", mapOf("a1", "v1")), requestBody(request));
    assertEquals("ct", res.get().getCleartext());
    assertKey(res.get().getKey());
  }

  @Test
  void testRotateReadsKeyFields() throws Exception {
    AccessKeyService service = httpService();
    AtomicReference<AccessKeyResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"cleartext\":\"ct\",\"key\":" + KEY_JSON + "}",
        () -> res.set(service.rotate("k1")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/accesskey/rotate"));
    assertEquals(mapOf("id", "k1"), requestBody(request));
    assertEquals("ct", res.get().getCleartext());
    assertKey(res.get().getKey());
  }

  @Test
  void testSearch() throws Exception {
    AccessKeyService service = httpService();
    AtomicReference<AccessKeyResponseList> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"keys\":[" + KEY_JSON + "]}",
        () -> res.set(service.search(AccessKeySearchRequest.builder()
            .tenantIds(Arrays.asList("t1"))
            .text("txt")
            .sort(Collections.singletonList(SortField.builder().field("name").desc(true).build()))
            .boundUserId("u1")
            .creatingUser("u2")
            .customAttributes(mapOf("a1", "v1"))
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/accesskey/search"));
    Map<String, Object> expected = new HashMap<>();
    expected.put("tenantIds", Arrays.asList("t1"));
    expected.put("text", "txt");
    expected.put("sort", Collections.singletonList(mapOf("field", "name", "desc", true)));
    expected.put("boundUserId", "u1");
    expected.put("creatingUser", "u2");
    expected.put("customAttributes", mapOf("a1", "v1"));
    assertEquals(expected, requestBody(request));
    assertEquals(1, res.get().getKeys().size());
    assertKey(res.get().getKeys().get(0));

    request = captureRequest("{}", () -> res.set(service.search(null)));
    assertEquals(Collections.emptyMap(), requestBody(request));
    assertNull(res.get().getKeys());
  }

  @Test
  void testUpdateWithTenantsListAndCustomAttributes() throws Exception {
    AccessKeyService service = httpService();
    List<Map<String, Object>> tenants = MgmtUtils.createAssociatedTenantList(mockKeyTenants);
    AtomicReference<AccessKeyResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"key\":" + KEY_JSON + "}",
        () -> res.set(service.update(AccessKeyUpdateRequest.builder()
            .id("k1")
            .name("n")
            .customAttributes(mapOf("a1", "v1"))
            .keyTenantsList(AssociatedTenantList.builder().items(tenants).build())
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/accesskey/update"));
    assertEquals(mapOf("id", "k1", "name", "n", "customAttributes", mapOf("a1", "v1"),
        "keyTenantsList", mapOf("items", Collections.singletonList(mapOf("tenantId", "test", "roleNames", mockRoles)))),
        requestBody(request));
    assertFalse(requestBody(request).containsKey("keyTenants"));
    assertKey(res.get().getKey());

    request = captureRequest("{\"key\":" + KEY_JSON + "}",
        () -> res.set(service.update(AccessKeyUpdateRequest.builder()
            .id("k1")
            .name("n")
            .keyTenantsList(new AssociatedTenantList(Collections.emptyList()))
            .build())));
    assertEquals(mapOf("id", "k1", "name", "n", "keyTenantsList", mapOf("items", Collections.emptyList())),
        requestBody(request));
  }

  @Test
  void testUpdateWithLegacyKeyTenantsSendsTenantsList() throws Exception {
    AccessKeyService service = httpService();
    List<Map<String, Object>> tenants = MgmtUtils.createAssociatedTenantList(mockKeyTenants);
    AccessKeyUpdateRequest req = AccessKeyUpdateRequest.builder().id("k1").name("n").keyTenants(tenants).build();
    assertEquals(tenants, req.getKeyTenants());
    ClassicHttpRequest request = captureRequest("{\"key\":" + KEY_JSON + "}", () -> service.update(req));
    Map<?, ?> body = requestBody(request);
    assertEquals(mapOf("items", Collections.singletonList(mapOf("tenantId", "test", "roleNames", mockRoles))),
        body.get("keyTenantsList"));
    assertFalse(body.containsKey("keyTenants"));

    req.setKeyTenants(null);
    request = captureRequest("{\"key\":" + KEY_JSON + "}", () -> service.update(req));
    assertEquals(mapOf("id", "k1", "name", "n"), requestBody(request));
  }

  @Test
  void testUpdateForRoleNamesWithTenantsList() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> accessKeyService.update(AccessKeyUpdateRequest.builder()
            .id("k1")
            .name("n")
            .roleNames(mockRoles)
            .keyTenantsList(AssociatedTenantList.builder()
                .items(MgmtUtils.createAssociatedTenantList(mockKeyTenants)).build())
            .build()));
    assertEquals("The req.KeyTenantsList argument is invalid", thrown.getMessage());
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() {
    String name = TestUtils.getRandomName("ak-");
    AccessKeyResponse createResult = accessKeyService.create(name, 0, null, null);
    Assertions.assertThat(createResult).isNotNull();
    Assertions.assertThat(createResult.getCleartext()).isNotBlank();
    Assertions.assertThat(createResult.getKey()).isNotNull();
    Assertions.assertThat(createResult.getKey().getId()).isNotBlank();
    Assertions.assertThat(createResult.getKey().getName()).isEqualTo(name);
    Assertions.assertThat(createResult.getKey().getStatus()).isEqualTo("active");
    Assertions.assertThat(createResult.getKey().getCreatedBy()).isNotBlank();
    AccessKeyResponse loadResult = accessKeyService.load(createResult.getKey().getId());
    Assertions.assertThat(loadResult).isNotNull();
    Assertions.assertThat(loadResult.getKey()).isNotNull();
    Assertions.assertThat(loadResult.getKey().getId()).isNotBlank();
    Assertions.assertThat(loadResult.getKey().getName()).isEqualTo(name);
    Assertions.assertThat(loadResult.getKey().getStatus()).isEqualTo("active");
    Assertions.assertThat(loadResult.getKey().getCreatedBy()).isNotBlank();
    AccessKeyResponseList searchResult = accessKeyService.searchAll(null);
    Assertions.assertThat(searchResult).isNotNull();
    Assertions.assertThat(searchResult.getKeys()).isNotEmpty();
    accessKeyService.deactivate(createResult.getKey().getId());
    AccessKeyResponse deactivateResult = accessKeyService.load(createResult.getKey().getId());
    Assertions.assertThat(deactivateResult).isNotNull();
    Assertions.assertThat(deactivateResult.getKey()).isNotNull();
    Assertions.assertThat(deactivateResult.getKey().getId()).isNotBlank();
    Assertions.assertThat(deactivateResult.getKey().getName()).isEqualTo(name);
    Assertions.assertThat(deactivateResult.getKey().getStatus()).isEqualTo("inactive");
    Assertions.assertThat(deactivateResult.getKey().getCreatedBy()).isNotBlank();
    assertDoesNotThrow(() -> accessKeyService.delete(createResult.getKey().getId()));
  }
}
