package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.enums.ScimKeyRevokeMode;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.mgmt.AccessKeyResponseDetails;
import com.descope.model.scim.SCIMAccessKey;
import com.descope.model.scim.SCIMAccessKeyCreateRequest;
import com.descope.model.scim.SCIMAccessKeyResponse;
import com.descope.model.scim.SCIMAccessKeyRotateRequest;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.ScimService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class ScimServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String KEY_JSON = "{\"id\":\"k1\",\"name\":\"n\",\"description\":\"d\","
      + "\"roleNames\":[\"r1\"],\"keyTenants\":[{\"tenantId\":\"t1\",\"roleNames\":[\"r2\"]}],"
      + "\"status\":\"active\",\"createdTime\":10,\"expireTime\":20,\"createdBy\":\"c\","
      + "\"clientId\":\"cl\",\"permittedIps\":[\"1.1.1.1\"],\"unknownField\":1}";

  private static final String KEY_RESPONSE_JSON = "{\"cleartext\":\"secret\",\"key\":" + KEY_JSON
      + ",\"scimUrl\":\"https://api.descope.com/scim\",\"revokedKeyIds\":[\"k0\"]}";

  private static ScimService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getScimService();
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

  private static void assertInvalid(String name, Executable call) {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, call);
    assertEquals("The " + name + " argument is invalid", thrown.getMessage());
  }

  private static void assertKey(AccessKeyResponseDetails k) {
    assertEquals("k1", k.getId());
    assertEquals("n", k.getName());
    assertEquals("d", k.getDescription());
    assertEquals(Arrays.asList("r1"), k.getRoleNames());
    assertEquals("t1", k.getKeyTenants().get(0).getTenantId());
    assertEquals(Arrays.asList("r2"), k.getKeyTenants().get(0).getRoleNames());
    assertEquals("active", k.getStatus());
    assertEquals(10, k.getCreatedTime());
    assertEquals(20, k.getExpireTime());
    assertEquals("c", k.getCreatedBy());
    assertEquals("cl", k.getClientId());
    assertEquals(Arrays.asList("1.1.1.1"), k.getPermittedIps());
  }

  private static void assertKeyResponse(SCIMAccessKeyResponse res) {
    assertEquals("secret", res.getCleartext());
    assertEquals("https://api.descope.com/scim", res.getScimUrl());
    assertEquals(Arrays.asList("k0"), res.getRevokedKeyIds());
    assertKey(res.getKey());
  }

  @Test
  void testCreateKey() throws Exception {
    ScimService service = service();
    assertInvalid("tenantId", () -> service.createKey(null));
    assertInvalid("tenantId", () -> service.createKey(SCIMAccessKeyCreateRequest.builder().tenantId(" ").build()));
    AtomicReference<SCIMAccessKeyResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(KEY_RESPONSE_JSON,
        () -> res.set(service.createKey(SCIMAccessKeyCreateRequest.builder()
            .tenantId("t1").ssoId("s1").name("n").description("d").expireTime(1700000000L).build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scim/key/create"));
    assertEquals(mapOf("tenantId", "t1", "ssoId", "s1", "name", "n", "description", "d",
        "expireTime", "1700000000"), requestBody(request));
    assertKeyResponse(res.get());
    // unset fields and a 0 expireTime are left out
    request = captureRequest("{}",
        () -> res.set(service.createKey(SCIMAccessKeyCreateRequest.builder().tenantId("t1").expireTime(0L).build())));
    assertEquals(mapOf("tenantId", "t1"), requestBody(request));
  }

  @Test
  void testRotateKey() throws Exception {
    ScimService service = service();
    assertInvalid("tenantId", () -> service.rotateKey(null));
    assertInvalid("tenantId", () -> service.rotateKey(SCIMAccessKeyRotateRequest.builder().build()));
    AtomicReference<SCIMAccessKeyResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(KEY_RESPONSE_JSON,
        () -> res.set(service.rotateKey(SCIMAccessKeyRotateRequest.builder()
            .tenantId("t1").ssoId("s1").name("n").description("d").expireTime(1700000000L)
            .revokeMode(ScimKeyRevokeMode.DEACTIVATE).build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scim/key/rotate"));
    assertEquals(mapOf("tenantId", "t1", "ssoId", "s1", "name", "n", "description", "d",
        "expireTime", "1700000000", "revokeMode", "SCIM_KEY_REVOKE_MODE_DEACTIVATE"), requestBody(request));
    assertKeyResponse(res.get());
    request = captureRequest("{}",
        () -> res.set(service.rotateKey(SCIMAccessKeyRotateRequest.builder().tenantId("t1").build())));
    assertEquals(mapOf("tenantId", "t1"), requestBody(request));
  }

  @Test
  void testLoadKeys() throws Exception {
    ScimService service = service();
    assertInvalid("tenantId", () -> service.loadKeys("", "s1"));
    AtomicReference<List<SCIMAccessKey>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"keys\":[{\"key\":" + KEY_JSON + ",\"ssoId\":\"s1\"}]}",
        () -> res.set(service.loadKeys("t1", "s1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scim/key?tenantId=t1&ssoId=s1"));
    assertEquals("s1", res.get().get(0).getSsoId());
    assertKey(res.get().get(0).getKey());
    request = captureRequest("{}", () -> res.set(service.loadKeys("t1", null)));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scim/key?tenantId=t1"));
    assertNull(res.get());
  }

  @Test
  void testRevokeKeys() throws Exception {
    ScimService service = service();
    assertInvalid("tenantId", () -> service.revokeKeys(null, null, null));
    AtomicReference<List<String>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"revokedKeyIds\":[\"k1\"]}",
        () -> res.set(service.revokeKeys("t1", "s1", ScimKeyRevokeMode.DELETE)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scim/key/revoke"));
    assertEquals(mapOf("tenantId", "t1", "ssoId", "s1", "revokeMode", "SCIM_KEY_REVOKE_MODE_DELETE"),
        requestBody(request));
    assertEquals(Arrays.asList("k1"), res.get());
    request = captureRequest("{}", () -> res.set(service.revokeKeys("t1", null, null)));
    assertEquals(mapOf("tenantId", "t1"), requestBody(request));
    assertNull(res.get());
  }

  @Test
  void testActivateKeys() throws Exception {
    ScimService service = service();
    assertInvalid("tenantId", () -> service.activateKeys(" ", null, Arrays.asList("k1")));
    assertInvalid("keyIds", () -> service.activateKeys("t1", null, null));
    assertInvalid("keyIds", () -> service.activateKeys("t1", null, Collections.emptyList()));
    assertInvalid("keyIds", () -> service.activateKeys("t1", null, Arrays.asList("k1", "")));
    AtomicReference<List<String>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"activatedKeyIds\":[\"k1\"]}",
        () -> res.set(service.activateKeys("t1", "s1", Arrays.asList("k1"))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scim/key/activate"));
    assertEquals(mapOf("tenantId", "t1", "ssoId", "s1", "keyIds", Arrays.asList("k1")), requestBody(request));
    assertEquals(Arrays.asList("k1"), res.get());
  }

  @Test
  void testUnknownRevokeModePassesThrough() {
    assertEquals("SCIM_KEY_REVOKE_MODE_ARCHIVE", ScimKeyRevokeMode.of("SCIM_KEY_REVOKE_MODE_ARCHIVE").getValue());
    assertEquals(ScimKeyRevokeMode.DELETE, ScimKeyRevokeMode.of("SCIM_KEY_REVOKE_MODE_DELETE"));
    assertNull(ScimKeyRevokeMode.of(""));
  }
}
