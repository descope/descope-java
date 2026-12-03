package com.descope.sdk.mgmt.impl;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.permission.Permission;
import com.descope.model.permission.PermissionResponse;
import com.descope.model.permission.PermissionUpdateRequest;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.PermissionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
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
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class PermissionServiceImplTest {

  private final Permission mockPermission =
      Permission.builder().name("someName").description("someDesc").build();
  private final List<Permission> mockPermissionList = Arrays.asList(mockPermission);
  private final PermissionResponse permissionResponse = new PermissionResponse(mockPermissionList);
  private PermissionService permissionService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.permissionService =
        ManagementServiceBuilder.buildServices(client).getPermissionService();
  }

  @Test
  void testPermissionForEmptyName() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> permissionService.create("", ""));
    assertNotNull(thrown);
    assertEquals("The Name argument is invalid", thrown.getMessage());
  }

  @Test
  void testPermissionCreateSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      permissionService.create("someName", "someDesc");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testUpdateForEmptyName() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> permissionService.update("", "", ""));
    assertNotNull(thrown);
    assertEquals("The Name argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      permissionService.update("Test", "name", "10");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testUpdateForEmptyNewName() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class, () -> permissionService.update("krishna", "", ""));
    assertNotNull(thrown);
    assertEquals("The NewName argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteForEmptyName() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> permissionService.delete(""));
    assertNotNull(thrown);
    assertEquals("The Name argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      permissionService.delete("someName");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testLoadAllForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(permissionResponse).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      PermissionResponse response = permissionService.loadAll();
      Assertions.assertThat(response.getPermissions().size()).isEqualTo(1);
      Assertions.assertThat(response.getPermissions().get(0).getName()).isEqualTo("someName");
      Assertions.assertThat(response.getPermissions().get(0).getDescription())
          .isEqualTo("someDesc");
    }
  }

  @Test
  void testLoadAllParsesFullResponse() throws Exception {
    PermissionService service = mgmtKeyService();
    AtomicReference<PermissionResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"permissions\":[{\"id\":\"PERM1\",\"name\":\"n\","
        + "\"description\":\"d\",\"systemDefault\":true,\"unknownField\":1},{\"name\":\"n2\"}]}",
        () -> res.set(service.loadAll()));
    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/permission/all", new URI(request.getRequestUri()).getPath());
    assertNull(request.getEntity());
    Permission p = res.get().getPermissions().get(0);
    assertEquals("PERM1", p.getId());
    assertEquals("n", p.getName());
    assertEquals("d", p.getDescription());
    assertTrue(p.isSystemDefault());
    assertNull(res.get().getPermissions().get(1).getId());
  }

  @Test
  void testCreateBatchOmitsId() throws Exception {
    PermissionService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{}", () -> service.createBatch(Arrays.asList(
        Permission.builder().id("PERM1").name("n").description("d").build())));
    assertEquals("/v1/mgmt/permission/create/batch", new URI(request.getRequestUri()).getPath());
    List<?> sent = (List<?>) requestBody(request).get("permissions");
    assertFalse(((Map<?, ?>) sent.get(0)).containsKey("id"));
  }

  @Test
  void testUpdateBatchForEmpty() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> permissionService.updateBatch(null));
    assertNotNull(thrown);
    assertEquals("The permissions argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateBatchForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      permissionService.updateBatch(Arrays.asList(
          PermissionUpdateRequest.builder().id("p1").newName("newName").build()));
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() {
    String p = TestUtils.getRandomName("p-").substring(0, 20);
    permissionService.create(p, "ttt");
    PermissionResponse permissions = permissionService.loadAll();
    assertThat(permissions.getPermissions()).isNotEmpty();
    boolean found = false;
    for (Permission perm : permissions.getPermissions()) {
      if (perm.getName().equals(p)) {
        found = true;
        assertEquals("ttt", perm.getDescription());
      }
    }
    assertTrue(found);
    permissionService.update(p, p + "1", "zzz");
    permissions = permissionService.loadAll();
    assertThat(permissions.getPermissions()).isNotEmpty();
    found = false;
    for (Permission perm : permissions.getPermissions()) {
      if (perm.getName().equals(p + "1")) {
        found = true;
        assertEquals("zzz", perm.getDescription());
      }
    }
    permissionService.delete(p + "1");
  }

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private PermissionService mgmtKeyService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getPermissionService();
  }

  // Runs the call against a mocked HTTP client and returns the request it sent.
  @SuppressWarnings({"unchecked", "rawtypes"})
  private ClassicHttpRequest captureRequest(String responseBody, Runnable call) throws IOException {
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
}
