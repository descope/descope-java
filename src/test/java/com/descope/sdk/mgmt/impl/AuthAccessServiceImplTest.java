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

import com.descope.enums.AuthAccessDefaultAction;
import com.descope.enums.AuthAccessRuleEffect;
import com.descope.exception.ServerCommonException;
import com.descope.model.authaccess.AuthAccessCondition;
import com.descope.model.authaccess.AuthAccessConditionList;
import com.descope.model.authaccess.AuthAccessRule;
import com.descope.model.authaccess.AuthAccessSettings;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.AuthAccessService;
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

class AuthAccessServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String RULE_JSON = "{\"id\":\"r1\",\"name\":\"n\",\"description\":\"d\",\"enabled\":true,"
      + "\"effect\":\"block\",\"createdTime\":10,\"modifiedTime\":11,\"evaluationOrder\":2,\"expireTime\":12,"
      + "\"conditionsList\":{\"items\":[{\"key\":\"request.country\",\"operator\":\"in\","
      + "\"values\":[\"US\",\"CA\"]}]},\"unknownField\":1}";

  private static final String SETTINGS_JSON = "{\"defaultAction\":\"allow\",\"ruleIds\":[\"r1\",\"r2\"]}";

  private static AuthAccessService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getAuthAccessService();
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

  private static void assertRule(AuthAccessRule r) {
    assertEquals("r1", r.getId());
    assertEquals("n", r.getName());
    assertEquals("d", r.getDescription());
    assertEquals(true, r.getEnabled());
    assertEquals(AuthAccessRuleEffect.BLOCK, r.getEffect());
    assertEquals(10L, r.getCreatedTime());
    assertEquals(11L, r.getModifiedTime());
    assertEquals(2, r.getEvaluationOrder());
    assertEquals(12L, r.getExpireTime());
    AuthAccessCondition c = r.getConditionsList().getItems().get(0);
    assertEquals("request.country", c.getKey());
    assertEquals("in", c.getOperator());
    assertEquals(Arrays.asList("US", "CA"), c.getValues());
  }

  private static void assertSettings(AuthAccessSettings s) {
    assertEquals(AuthAccessDefaultAction.ALLOW, s.getDefaultAction());
    assertEquals(Arrays.asList("r1", "r2"), s.getRuleIds());
  }

  private static AuthAccessRule rule() {
    return AuthAccessRule.builder()
        .name("n")
        .description("d")
        .enabled(true)
        .effect(AuthAccessRuleEffect.BLOCK)
        .expireTime(12L)
        .conditionsList(AuthAccessConditionList.builder().items(Collections.singletonList(
            AuthAccessCondition.builder().key("request.country").operator("in").values(Arrays.asList("US", "CA"))
                .build())).build())
        .build();
  }

  private static Map<String, Object> ruleJson() {
    return mapOf("name", "n", "description", "d", "enabled", true, "effect", "block", "expireTime", 12,
        "conditionsList", mapOf("items", Collections.singletonList(
            mapOf("key", "request.country", "operator", "in", "values", Arrays.asList("US", "CA")))));
  }

  @Test
  void testLoadRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("id", () -> service.loadRule(""));
    AtomicReference<AuthAccessRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(RULE_JSON, () -> res.set(service.loadRule("r1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule?id=r1"));
    assertRule(res.get());
  }

  @Test
  void testLoadTenantRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("tenantId", () -> service.loadTenantRule(" ", "r1"));
    assertInvalid("id", () -> service.loadTenantRule("t1", null));
    AtomicReference<AuthAccessRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(RULE_JSON, () -> res.set(service.loadTenantRule("t 1", "r1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule/tenant/t%201?id=r1"));
    assertRule(res.get());
  }

  @Test
  void testLoadAllRules() throws Exception {
    AuthAccessService service = service();
    AtomicReference<List<AuthAccessRule>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"rules\":[" + RULE_JSON + "]}",
        () -> res.set(service.loadAllRules()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule/all"));
    assertEquals(1, res.get().size());
    assertRule(res.get().get(0));
    captureRequest("{}", () -> res.set(service.loadAllRules()));
    assertTrue(res.get().isEmpty());
  }

  @Test
  void testLoadAllTenantRules() throws Exception {
    AuthAccessService service = service();
    assertInvalid("tenantId", () -> service.loadAllTenantRules(null));
    AtomicReference<List<AuthAccessRule>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"rules\":[" + RULE_JSON + "]}",
        () -> res.set(service.loadAllTenantRules("t1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule/all/tenant/t1"));
    assertRule(res.get().get(0));
  }

  @Test
  void testCreateRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("rule", () -> service.createRule(null));
    assertInvalid("effect", () -> service.createRule(AuthAccessRule.builder().name("n").build()));
    AtomicReference<AuthAccessRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(RULE_JSON, () -> res.set(service.createRule(rule())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule"));
    assertEquals(ruleJson(), requestBody(request));
    assertRule(res.get());
  }

  @Test
  void testCreateTenantRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("tenantId", () -> service.createTenantRule("", rule()));
    assertInvalid("rule", () -> service.createTenantRule("t1", null));
    assertInvalid("effect", () -> service.createTenantRule("t1", AuthAccessRule.builder().build()));
    AtomicReference<AuthAccessRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(RULE_JSON, () -> res.set(service.createTenantRule("t1", rule())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule/tenant/t1"));
    assertEquals(ruleJson(), requestBody(request));
    assertRule(res.get());
  }

  @Test
  void testUpdateRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("rule", () -> service.updateRule(null));
    assertInvalid("id", () -> service.updateRule(rule()));
    AtomicReference<AuthAccessRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(RULE_JSON, () -> res.set(service.updateRule(
        AuthAccessRule.builder().id("r1").enabled(false).conditionsList(new AuthAccessConditionList()).build())));
    assertEquals("PUT", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule"));
    // unset fields are left out; an empty conditions list clears the conditions
    assertEquals(mapOf("id", "r1", "enabled", false, "conditionsList", Collections.emptyMap()),
        requestBody(request));
    assertRule(res.get());
  }

  @Test
  void testUpdateTenantRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("tenantId", () -> service.updateTenantRule(null, rule()));
    assertInvalid("rule", () -> service.updateTenantRule("t1", null));
    assertInvalid("id", () -> service.updateTenantRule("t1", rule()));
    AtomicReference<AuthAccessRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(RULE_JSON,
        () -> res.set(service.updateTenantRule("t1", AuthAccessRule.builder().id("r1").name("n").build())));
    assertEquals("PUT", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule/tenant/t1"));
    assertEquals(mapOf("id", "r1", "name", "n"), requestBody(request));
    assertRule(res.get());
  }

  @Test
  void testDeleteRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("id", () -> service.deleteRule(null));
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteRule("r1"));
    assertEquals("DELETE", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule?id=r1"));
  }

  @Test
  void testDeleteTenantRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("tenantId", () -> service.deleteTenantRule("", "r1"));
    assertInvalid("id", () -> service.deleteTenantRule("t1", ""));
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteTenantRule("t1", "r1"));
    assertEquals("DELETE", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule/tenant/t1?id=r1"));
  }

  @Test
  void testReorderRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("id", () -> service.reorderRule(null, 1));
    AtomicReference<List<AuthAccessRule>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"rules\":[" + RULE_JSON + "]}",
        () -> res.set(service.reorderRule("r1", 2)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule/reorder"));
    assertEquals(mapOf("id", "r1", "position", 2), requestBody(request));
    assertRule(res.get().get(0));
  }

  @Test
  void testReorderTenantRule() throws Exception {
    AuthAccessService service = service();
    assertInvalid("tenantId", () -> service.reorderTenantRule(null, "r1", 1));
    assertInvalid("id", () -> service.reorderTenantRule("t1", " ", 1));
    AtomicReference<List<AuthAccessRule>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"rules\":[" + RULE_JSON + "]}",
        () -> res.set(service.reorderTenantRule("t1", "r1", 2)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/rule/reorder/tenant/t1"));
    assertEquals(mapOf("tenantId", "t1", "id", "r1", "position", 2), requestBody(request));
    assertRule(res.get().get(0));
  }

  @Test
  void testLoadSettings() throws Exception {
    AuthAccessService service = service();
    AtomicReference<AuthAccessSettings> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(SETTINGS_JSON, () -> res.set(service.loadSettings()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/settings"));
    assertSettings(res.get());
  }

  @Test
  void testLoadTenantSettings() throws Exception {
    AuthAccessService service = service();
    assertInvalid("tenantId", () -> service.loadTenantSettings(""));
    AtomicReference<AuthAccessSettings> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(SETTINGS_JSON, () -> res.set(service.loadTenantSettings("t1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/settings/tenant/t1"));
    assertSettings(res.get());
  }

  @Test
  void testConfigureSettings() throws Exception {
    AuthAccessService service = service();
    assertInvalid("settings", () -> service.configureSettings(null));
    AtomicReference<AuthAccessSettings> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(SETTINGS_JSON, () -> res.set(service.configureSettings(
        AuthAccessSettings.builder().defaultAction(AuthAccessDefaultAction.ALLOW)
            .ruleIds(Arrays.asList("r1", "r2")).build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/settings"));
    assertEquals(mapOf("defaultAction", "allow", "ruleIds", Arrays.asList("r1", "r2")), requestBody(request));
    assertSettings(res.get());
  }

  @Test
  void testConfigureTenantSettings() throws Exception {
    AuthAccessService service = service();
    assertInvalid("tenantId", () -> service.configureTenantSettings(null, new AuthAccessSettings()));
    assertInvalid("settings", () -> service.configureTenantSettings("t1", null));
    AtomicReference<AuthAccessSettings> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(SETTINGS_JSON, () -> res.set(service.configureTenantSettings("t1",
        AuthAccessSettings.builder().defaultAction(AuthAccessDefaultAction.BLOCK).build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/authaccess/settings/tenant/t1"));
    assertEquals(mapOf("defaultAction", "block"), requestBody(request));
    assertSettings(res.get());
  }

  @Test
  void testUnknownAndEmptyEnumValues() throws Exception {
    AtomicReference<AuthAccessRule> rule = new AtomicReference<>();
    captureRequest("{\"effect\":\"challenge\",\"conditionsList\":null}", () -> rule.set(service().loadRule("r1")));
    assertEquals("challenge", rule.get().getEffect().getValue());
    assertNull(rule.get().getConditionsList());
    AtomicReference<AuthAccessSettings> settings = new AtomicReference<>();
    captureRequest("{\"defaultAction\":\"\"}", () -> settings.set(service().loadSettings()));
    assertNull(settings.get().getDefaultAction());
  }
}
