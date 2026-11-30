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

import com.descope.enums.ManagementKeyStatus;
import com.descope.enums.TrustedIssuerExpireTimeUnit;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.managementkey.ManagementKey;
import com.descope.model.managementkey.ManagementKeyCreateOptions;
import com.descope.model.managementkey.ManagementKeyCreateResponse;
import com.descope.model.managementkey.ManagementKeyProjectRole;
import com.descope.model.managementkey.ManagementKeyReBac;
import com.descope.model.managementkey.ManagementKeyTagRole;
import com.descope.model.managementkey.ManagementKeyUpdateOptions;
import com.descope.model.managementkey.WIFTrustedIssuer;
import com.descope.sdk.mgmt.ManagementKeyService;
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

class ManagementKeyServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  // Numbers come both quoted and unquoted
  private static final String KEY_JSON = "{\"id\":\"mk1\",\"name\":\"n\",\"description\":\"d\","
      + "\"status\":\"active\",\"createdTime\":\"1700000000\",\"expireTime\":1800000000,"
      + "\"permittedIps\":[\"10.0.0.0/8\"],"
      + "\"reBac\":{\"companyRoles\":[\"c1\"],\"projectRoles\":[{\"projectIds\":[\"p1\"],\"roles\":[\"r1\"]}],"
      + "\"tagRoles\":[{\"tags\":[\"t1\"],\"roles\":[\"r2\"]}]},\"version\":\"3\",\"authzVersion\":4,"
      + "\"trustedIssuer\":{\"name\":\"in\",\"issuer\":\"https://issuer.example.com\",\"expireTime\":60,"
      + "\"audience\":\"aud\",\"claimFilters\":{\"sub\":\"x\"},\"expireTimeUnit\":\"minutes\"},\"unknownField\":1}";

  private static ManagementKeyService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getManagementKeyService();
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
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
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

  private static void assertKey(ManagementKey k) {
    assertEquals("mk1", k.getId());
    assertEquals("n", k.getName());
    assertEquals("d", k.getDescription());
    assertEquals(ManagementKeyStatus.ACTIVE, k.getStatus());
    assertEquals(1700000000L, k.getCreatedTime());
    assertEquals(1800000000L, k.getExpireTime());
    assertEquals(Arrays.asList("10.0.0.0/8"), k.getPermittedIps());
    assertEquals(Arrays.asList("c1"), k.getReBac().getCompanyRoles());
    assertEquals(Arrays.asList("p1"), k.getReBac().getProjectRoles().get(0).getProjectIds());
    assertEquals(Arrays.asList("r1"), k.getReBac().getProjectRoles().get(0).getRoles());
    assertEquals(Arrays.asList("t1"), k.getReBac().getTagRoles().get(0).getTags());
    assertEquals(Arrays.asList("r2"), k.getReBac().getTagRoles().get(0).getRoles());
    assertEquals(3L, k.getVersion());
    assertEquals(4L, k.getAuthzVersion());
    assertEquals("in", k.getTrustedIssuer().getName());
    assertEquals("https://issuer.example.com", k.getTrustedIssuer().getIssuer());
    assertEquals(60L, k.getTrustedIssuer().getExpireTime());
    assertEquals("aud", k.getTrustedIssuer().getAudience());
    assertEquals(mapOf("sub", "x"), k.getTrustedIssuer().getClaimFilters());
    assertEquals(TrustedIssuerExpireTimeUnit.MINUTES, k.getTrustedIssuer().getExpireTimeUnit());
  }

  private static ManagementKeyReBac reBac() {
    return ManagementKeyReBac.builder()
        .companyRoles(Arrays.asList("c1"))
        .projectRoles(Collections.singletonList(ManagementKeyProjectRole.builder()
            .projectIds(Arrays.asList("p1")).roles(Arrays.asList("r1")).build()))
        .tagRoles(Collections.singletonList(ManagementKeyTagRole.builder()
            .tags(Arrays.asList("t1")).roles(Arrays.asList("r2")).build()))
        .build();
  }

  private static Map<String, Object> reBacJson() {
    return mapOf("companyRoles", Arrays.asList("c1"),
        "projectRoles",
        Collections.singletonList(mapOf("projectIds", Arrays.asList("p1"), "roles", Arrays.asList("r1"))),
        "tagRoles", Collections.singletonList(mapOf("tags", Arrays.asList("t1"), "roles", Arrays.asList("r2"))));
  }

  private static WIFTrustedIssuer trustedIssuer() {
    return WIFTrustedIssuer.builder().name("in").issuer("https://issuer.example.com").expireTime(60L)
        .audience("aud").claimFilters(mapOf("sub", "x")).expireTimeUnit(TrustedIssuerExpireTimeUnit.MINUTES).build();
  }

  private static Map<String, Object> trustedIssuerJson() {
    return mapOf("name", "in", "issuer", "https://issuer.example.com", "expireTime", 60, "audience", "aud",
        "claimFilters", mapOf("sub", "x"), "expireTimeUnit", "minutes");
  }

  @Test
  void testCreateManagementKey() throws Exception {
    ManagementKeyService service = service();
    assertInvalid("name", () -> service.createManagementKey("", reBac(), null));
    assertInvalid("reBac", () -> service.createManagementKey("n", null, null));

    AtomicReference<ManagementKeyCreateResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"cleartext\":\"secret\",\"key\":" + KEY_JSON + "}",
        () -> res.set(service.createManagementKey("n", reBac(), ManagementKeyCreateOptions.builder()
            .description("d")
            .expiresIn(3600L)
            .expireTime(1800000000L)
            .permittedIps(Arrays.asList("10.0.0.0/8"))
            .trustedIssuer(trustedIssuer())
            .build())));
    assertEquals("PUT", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/managementkey"));
    Map<String, Object> expected = mapOf("name", "n", "reBac", reBacJson(), "description", "d",
        "expiresIn", "3600", "expireTime", "1800000000", "permittedIps", Arrays.asList("10.0.0.0/8"));
    expected.put("trustedIssuer", trustedIssuerJson());
    assertEquals(expected, requestBody(request));
    assertEquals("secret", res.get().getCleartext());
    assertKey(res.get().getKey());

    // unset options are left out
    request = captureRequest("{}", () -> res.set(service.createManagementKey("n",
        ManagementKeyReBac.builder().build(), null)));
    assertEquals(mapOf("name", "n", "reBac", Collections.emptyMap()), requestBody(request));
    assertNull(res.get().getKey());
  }

  @Test
  void testLoadManagementKey() throws Exception {
    ManagementKeyService service = service();
    assertInvalid("id", () -> service.loadManagementKey(""));
    AtomicReference<ManagementKey> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"key\":" + KEY_JSON + "}",
        () -> res.set(service.loadManagementKey("mk1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/managementkey?id=mk1"));
    assertKey(res.get());
    captureRequest("{\"key\":null}", () -> res.set(service.loadManagementKey("mk1")));
    assertNull(res.get());
  }

  @Test
  void testUpdateManagementKey() throws Exception {
    ManagementKeyService service = service();
    assertInvalid("id", () -> service.updateManagementKey(" ", "n", "d", ManagementKeyStatus.ACTIVE, null));
    assertInvalid("name", () -> service.updateManagementKey("mk1", "", "d", ManagementKeyStatus.ACTIVE, null));
    assertInvalid("description",
        () -> service.updateManagementKey("mk1", "n", null, ManagementKeyStatus.ACTIVE, null));
    assertInvalid("status", () -> service.updateManagementKey("mk1", "n", "d", null, null));

    AtomicReference<ManagementKey> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"key\":" + KEY_JSON + "}",
        () -> res.set(service.updateManagementKey("mk1", "n", "d", ManagementKeyStatus.INACTIVE,
            ManagementKeyUpdateOptions.builder()
                .permittedIps(Arrays.asList("10.0.0.0/8"))
                .reBac(reBac())
                .trustedIssuer(trustedIssuer())
                .build())));
    assertEquals("PATCH", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/managementkey"));
    Map<String, Object> expected = mapOf("id", "mk1", "name", "n", "description", "d", "status", "inactive",
        "permittedIps", Arrays.asList("10.0.0.0/8"), "reBac", reBacJson());
    expected.put("trustedIssuer", trustedIssuerJson());
    assertEquals(expected, requestBody(request));
    assertKey(res.get());

    // unset reBac is left out so the key keeps its roles
    request = captureRequest("{\"key\":" + KEY_JSON + "}",
        () -> res.set(service.updateManagementKey("mk1", "n", "d", ManagementKeyStatus.ACTIVE, null)));
    assertEquals(mapOf("id", "mk1", "name", "n", "description", "d", "status", "active"), requestBody(request));
  }

  @Test
  void testDeleteManagementKeys() throws Exception {
    ManagementKeyService service = service();
    assertInvalid("ids", () -> service.deleteManagementKeys(null));
    assertInvalid("ids", () -> service.deleteManagementKeys(Collections.emptyList()));
    assertInvalid("ids", () -> service.deleteManagementKeys(Arrays.asList("mk1", "")));
    AtomicReference<Integer> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"total\":2}",
        () -> res.set(service.deleteManagementKeys(Arrays.asList("mk1", "mk2"))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/managementkey/delete"));
    assertEquals(mapOf("ids", Arrays.asList("mk1", "mk2")), requestBody(request));
    assertEquals(2, res.get());
    captureRequest("{}", () -> res.set(service.deleteManagementKeys(Arrays.asList("mk1"))));
    assertEquals(0, res.get());
  }

  @Test
  void testSearchManagementKeys() throws Exception {
    ManagementKeyService service = service();
    AtomicReference<List<ManagementKey>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"keys\":[" + KEY_JSON + "]}",
        () -> res.set(service.searchManagementKeys()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/managementkey/search"));
    assertNull(request.getEntity());
    assertEquals(1, res.get().size());
    assertKey(res.get().get(0));
  }

  @Test
  void testUnknownEnumValuesPassThrough() throws Exception {
    AtomicReference<ManagementKey> res = new AtomicReference<>();
    captureRequest("{\"key\":{\"status\":\"suspended\",\"trustedIssuer\":{\"expireTimeUnit\":\"hours\"}}}",
        () -> res.set(service().loadManagementKey("mk1")));
    assertEquals("suspended", res.get().getStatus().getValue());
    assertEquals("hours", res.get().getTrustedIssuer().getExpireTimeUnit().getValue());
  }
}
