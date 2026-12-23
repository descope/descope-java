package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.enums.GovernanceGrantType;
import com.descope.exception.ServerCommonException;
import com.descope.model.agentic.AgenticGovernanceSettings;
import com.descope.model.agentic.AgenticIdentity;
import com.descope.model.agentic.AgenticIdentityConsent;
import com.descope.model.agentic.CreateGovernanceAccessRequestRequest;
import com.descope.model.agentic.GovernanceAccessRequest;
import com.descope.model.agentic.GovernanceAccessRequestTarget;
import com.descope.model.agentic.GovernanceSearchField;
import com.descope.model.agentic.GovernanceSortField;
import com.descope.model.agentic.RevokeAgenticIdentitiesRequest;
import com.descope.model.agentic.RevokeAgenticIdentitiesResponse;
import com.descope.model.agentic.SearchAgenticIdentitiesRequest;
import com.descope.model.agentic.SearchAgenticIdentitiesResponse;
import com.descope.model.agentic.SearchGovernanceAccessRequestsRequest;
import com.descope.model.agentic.SearchGovernanceAccessRequestsResponse;
import com.descope.model.agentic.XaaAgenticIdentitiesResponse;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.AgenticService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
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

class AgenticServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String TARGET_JSON =
      "{\"name\":\"api\",\"kind\":\"resource\",\"targetId\":\"r1\",\"scopes\":[\"read\"],\"allScopes\":false}";
  private static final String REQUEST_JSON = "{\"id\":\"ar1\",\"requestorUserId\":\"u1\",\"requestorName\":\"Dev\","
      + "\"clientType\":\"agent\",\"grantTypes\":[\"authCode\"],\"targets\":[" + TARGET_JSON + "],"
      + "\"scopes\":[\"s1\"],\"justification\":\"why\",\"status\":\"approved\",\"resolvedByUserId\":\"\","
      + "\"resolvedByName\":\"Management API\",\"resolutionNote\":\"ok\",\"clientId\":\"c1\",\"clientAppId\":\"a1\","
      + "\"createdTime\":\"1700000000123\",\"modifiedTime\":1700000000456,\"clientName\":\"bot\","
      + "\"clientDeleted\":false,\"unknownField\":1}";
  private static final String IDENTITY_JSON = "{\"consent\":{\"id\":\"cs1\",\"appId\":\"app1\",\"userId\":\"u1\","
      + "\"scopes\":[\"s1\"],\"grantedBy\":\"u1\",\"createdTime\":10,\"tenantId\":\"t1\",\"ExpireTime\":20,"
      + "\"modifiedTime\":30,\"authMethod\":\"idJag\",\"blocked\":true},\"agentName\":\"agent\","
      + "\"resourceId\":\"r1\",\"clientId\":\"c1\",\"createdBy\":\"u1\",\"resourceIds\":[\"r1\",\"r2\"]}";
  private static final String SETTINGS_JSON = "{\"configured\":true,\"autoApproval\":false,\"suiteDisabled\":true}";

  private static AgenticService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getAgenticService();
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

  private static void assertPost(ClassicHttpRequest request, String path) {
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith(path));
  }

  private static void assertAccessRequest(GovernanceAccessRequest r) {
    assertEquals("ar1", r.getId());
    assertEquals("u1", r.getRequestorUserId());
    assertEquals("Dev", r.getRequestorName());
    assertEquals("agent", r.getClientType());
    assertEquals(Arrays.asList("authCode"), r.getGrantTypes());
    GovernanceAccessRequestTarget target = r.getTargets().get(0);
    assertEquals("api", target.getName());
    assertEquals("resource", target.getKind());
    assertEquals("r1", target.getTargetId());
    assertEquals(Arrays.asList("read"), target.getScopes());
    assertEquals(false, target.getAllScopes());
    assertEquals(Arrays.asList("s1"), r.getScopes());
    assertEquals("why", r.getJustification());
    assertEquals("approved", r.getStatus());
    assertEquals("", r.getResolvedByUserId());
    assertEquals("Management API", r.getResolvedByName());
    assertEquals("ok", r.getResolutionNote());
    assertEquals("c1", r.getClientId());
    assertEquals("a1", r.getClientAppId());
    assertEquals(1700000000123L, r.getCreatedTime());
    assertEquals(1700000000456L, r.getModifiedTime());
    assertEquals("bot", r.getClientName());
    assertEquals(false, r.getClientDeleted());
  }

  private static void assertIdentity(AgenticIdentity identity) {
    AgenticIdentityConsent c = identity.getConsent();
    assertEquals("cs1", c.getId());
    assertEquals("app1", c.getAppId());
    assertEquals("u1", c.getUserId());
    assertEquals(Arrays.asList("s1"), c.getScopes());
    assertEquals("u1", c.getGrantedBy());
    assertEquals(10, c.getCreatedTime());
    assertEquals("t1", c.getTenantId());
    assertEquals(20, c.getExpireTime());
    assertEquals(30, c.getModifiedTime());
    assertEquals("idJag", c.getAuthMethod());
    assertEquals(true, c.getBlocked());
    assertEquals("agent", identity.getAgentName());
    assertEquals("r1", identity.getResourceId());
    assertEquals("c1", identity.getClientId());
    assertEquals("u1", identity.getCreatedBy());
    assertEquals(Arrays.asList("r1", "r2"), identity.getResourceIds());
  }

  private static void assertSettings(AgenticGovernanceSettings s) {
    assertEquals(true, s.getConfigured());
    assertEquals(false, s.getAutoApproval());
    assertEquals(true, s.getSuiteDisabled());
  }

  @Test
  void testCreateGovernanceAccessRequest() throws Exception {
    AgenticService service = service();
    assertInvalid("request", () -> service.createGovernanceAccessRequest(null));
    assertInvalid("requestorUserId", () -> service.createGovernanceAccessRequest(
        CreateGovernanceAccessRequestRequest.builder().clientName("bot").build()));

    AtomicReference<GovernanceAccessRequest> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(REQUEST_JSON,
        () -> res.set(service.createGovernanceAccessRequest(CreateGovernanceAccessRequestRequest.builder()
            .requestorUserId("u1")
            .clientName("bot")
            .clientType("agent")
            .grantTypes(Arrays.asList(GovernanceGrantType.AUTH_CODE, GovernanceGrantType.of("newGrant")))
            .targets(Collections.singletonList(GovernanceAccessRequestTarget.builder()
                .name("api").kind("resource").scopes(Arrays.asList("read")).allScopes(false).build()))
            .scopes(Arrays.asList("s1"))
            .justification("why")
            .build())));
    assertPost(request, "/v1/mgmt/agentic/governance/requests/create");
    Map<String, Object> expected = new HashMap<>(mapOf("requestorUserId", "u1", "clientName", "bot",
        "clientType", "agent", "scopes", Arrays.asList("s1"), "justification", "why"));
    expected.put("grantTypes", Arrays.asList("authCode", "newGrant"));
    expected.put("targets", Collections.singletonList(mapOf("name", "api", "kind", "resource",
        "scopes", Arrays.asList("read"), "allScopes", false)));
    assertEquals(expected, requestBody(request));
    assertAccessRequest(res.get());

    // unset fields are left out
    request = captureRequest(REQUEST_JSON, () -> service.createGovernanceAccessRequest(
        CreateGovernanceAccessRequestRequest.builder().requestorUserId("u1").build()));
    assertEquals(mapOf("requestorUserId", "u1"), requestBody(request));
  }

  @Test
  void testGetGovernanceAccessRequest() throws Exception {
    AgenticService service = service();
    assertInvalid("id", () -> service.getGovernanceAccessRequest(" "));
    AtomicReference<GovernanceAccessRequest> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(REQUEST_JSON,
        () -> res.set(service.getGovernanceAccessRequest("ar1")));
    assertPost(request, "/v1/mgmt/agentic/governance/requests/get");
    assertEquals(mapOf("id", "ar1"), requestBody(request));
    assertAccessRequest(res.get());
  }

  @Test
  void testResolveGovernanceAccessRequest() throws Exception {
    AgenticService service = service();
    assertInvalid("id", () -> service.resolveGovernanceAccessRequest(null, "approve", null));
    assertInvalid("action", () -> service.resolveGovernanceAccessRequest("ar1", "", null));
    AtomicReference<GovernanceAccessRequest> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(REQUEST_JSON,
        () -> res.set(service.resolveGovernanceAccessRequest("ar1", "approve", "ok")));
    assertPost(request, "/v1/mgmt/agentic/governance/requests/resolve");
    assertEquals(mapOf("id", "ar1", "action", "approve", "resolutionNote", "ok"), requestBody(request));
    assertAccessRequest(res.get());

    request = captureRequest(REQUEST_JSON, () -> service.resolveGovernanceAccessRequest("ar1", "deny", null));
    assertEquals(mapOf("id", "ar1", "action", "deny"), requestBody(request));
  }

  @Test
  void testSearchGovernanceAccessRequests() throws Exception {
    AgenticService service = service();
    AtomicReference<SearchGovernanceAccessRequestsResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"requests\":[" + REQUEST_JSON + "],\"total\":1}",
        () -> res.set(service.searchGovernanceAccessRequests(SearchGovernanceAccessRequestsRequest.builder()
            .limit(10)
            .page(1)
            .searchFields(Collections.singletonList(GovernanceSearchField.builder()
                .field("status").valArr(Arrays.asList("pending")).valStr("x").negative(true).valType("string")
                .build()))
            .sort(Collections.singletonList(GovernanceSortField.builder().field("createdTime").desc(true).build()))
            .text("bot")
            .build())));
    assertPost(request, "/v1/mgmt/agentic/governance/requests/search");
    assertEquals(mapOf("limit", 10, "page", 1,
        "searchFields", Collections.singletonList(mapOf("field", "status", "valArr", Arrays.asList("pending"),
            "valStr", "x", "negative", true, "valType", "string")),
        "sort", Collections.singletonList(mapOf("field", "createdTime", "desc", true)),
        "text", "bot"), requestBody(request));
    assertEquals(1, res.get().getTotal());
    assertAccessRequest(res.get().getRequests().get(0));

    request = captureRequest("{}", () -> res.set(service.searchGovernanceAccessRequests(null)));
    assertEquals(Collections.emptyMap(), requestBody(request));
  }

  @Test
  void testLoadGovernanceSettings() throws Exception {
    AtomicReference<AgenticGovernanceSettings> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(SETTINGS_JSON, () -> res.set(service().loadGovernanceSettings()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/agentic/governance/settings"));
    assertSettings(res.get());
  }

  @Test
  void testUpdateGovernanceSettings() throws Exception {
    AgenticService service = service();
    assertInvalid("settings", () -> service.updateGovernanceSettings(null));
    AtomicReference<AgenticGovernanceSettings> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(SETTINGS_JSON,
        () -> res.set(service.updateGovernanceSettings(AgenticGovernanceSettings.builder()
            .configured(true).autoApproval(false).suiteDisabled(true).build())));
    assertPost(request, "/v1/mgmt/agentic/governance/settings");
    assertEquals(mapOf("configured", true, "autoApproval", false, "suiteDisabled", true), requestBody(request));
    assertSettings(res.get());

    // unset fields keep their stored values
    request = captureRequest(SETTINGS_JSON, () -> service.updateGovernanceSettings(
        AgenticGovernanceSettings.builder().autoApproval(true).build()));
    assertEquals(mapOf("autoApproval", true), requestBody(request));
  }

  @Test
  void testRevokeAgenticIdentities() throws Exception {
    AgenticService service = service();
    assertInvalid("request", () -> service.revokeAgenticIdentities(null));
    assertInvalid("request", () -> service.revokeAgenticIdentities(
        RevokeAgenticIdentitiesRequest.builder().userId(" ").build()));
    AtomicReference<RevokeAgenticIdentitiesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"revoked\":2}",
        () -> res.set(service.revokeAgenticIdentities(RevokeAgenticIdentitiesRequest.builder()
            .userId("u1").clientId("c1").resourceId("r1").consentId("cs1").build())));
    assertPost(request, "/v1/mgmt/agentic/identities/revoke");
    assertEquals(mapOf("userId", "u1", "clientId", "c1", "resourceId", "r1", "consentId", "cs1"),
        requestBody(request));
    assertEquals(2, res.get().getRevoked());

    request = captureRequest("{}", () -> service.revokeAgenticIdentities(
        RevokeAgenticIdentitiesRequest.builder().userId("u1").build()));
    assertEquals(mapOf("userId", "u1"), requestBody(request));
  }

  @Test
  void testSearchAgenticIdentities() throws Exception {
    AgenticService service = service();
    AtomicReference<SearchAgenticIdentitiesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"identities\":[" + IDENTITY_JSON + "],\"total\":1}",
        () -> res.set(service.searchAgenticIdentities(SearchAgenticIdentitiesRequest.builder()
            .userId("u1").clientId("c1").resourceId("r1").consentId("cs1").page(0).limit(5).build())));
    assertPost(request, "/v1/mgmt/agentic/identities/search");
    assertEquals(mapOf("userId", "u1", "clientId", "c1", "resourceId", "r1", "consentId", "cs1",
        "page", 0, "limit", 5), requestBody(request));
    assertEquals(1, res.get().getTotal());
    assertIdentity(res.get().getIdentities().get(0));

    request = captureRequest("{\"identities\":null}", () -> res.set(service.searchAgenticIdentities(null)));
    assertEquals(Collections.emptyMap(), requestBody(request));
  }

  @Test
  void testBlockXaaAgenticIdentities() throws Exception {
    AgenticService service = service();
    assertInvalid("consentIds", () -> service.blockXaaAgenticIdentities(null));
    assertInvalid("consentIds", () -> service.blockXaaAgenticIdentities(Collections.emptyList()));
    assertInvalid("consentIds", () -> service.blockXaaAgenticIdentities(Arrays.asList("cs1", "")));
    AtomicReference<XaaAgenticIdentitiesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(
        "{\"identities\":[" + IDENTITY_JSON + "],\"skippedConsentIds\":[\"cs2\"]}",
        () -> res.set(service.blockXaaAgenticIdentities(Arrays.asList("cs1", "cs2"))));
    assertPost(request, "/v1/mgmt/agentic/identities/xaa/block");
    assertEquals(mapOf("consentIds", Arrays.asList("cs1", "cs2")), requestBody(request));
    assertIdentity(res.get().getIdentities().get(0));
    assertEquals(Arrays.asList("cs2"), res.get().getSkippedConsentIds());
  }

  @Test
  void testUnblockXaaAgenticIdentities() throws Exception {
    AgenticService service = service();
    assertInvalid("consentIds", () -> service.unblockXaaAgenticIdentities(null));
    assertInvalid("consentIds", () -> service.unblockXaaAgenticIdentities(Collections.emptyList()));
    assertInvalid("consentIds", () -> service.unblockXaaAgenticIdentities(Arrays.asList(" ")));
    AtomicReference<XaaAgenticIdentitiesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(
        "{\"identities\":[" + IDENTITY_JSON + "],\"skippedConsentIds\":[\"cs2\"]}",
        () -> res.set(service.unblockXaaAgenticIdentities(Arrays.asList("cs1", "cs2"))));
    assertPost(request, "/v1/mgmt/agentic/identities/xaa/unblock");
    assertEquals(mapOf("consentIds", Arrays.asList("cs1", "cs2")), requestBody(request));
    assertIdentity(res.get().getIdentities().get(0));
    assertEquals(Arrays.asList("cs2"), res.get().getSkippedConsentIds());
  }
}
