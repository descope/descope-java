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

import com.descope.enums.PolicyRuleDefaultAction;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.policy.PolicyRule;
import com.descope.model.policy.PolicyRuleCondition;
import com.descope.model.policy.PolicyRuleGrant;
import com.descope.model.policy.PolicyRuleSearchOptions;
import com.descope.model.policy.PolicyRuleSettings;
import com.descope.model.policy.PolicyRulesResponse;
import com.descope.model.policy.RuleResourceTarget;
import com.descope.model.policy.SearchField;
import com.descope.model.policy.SortField;
import com.descope.sdk.mgmt.PolicyService;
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
import java.util.function.Consumer;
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

class PolicyServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  // version arrives as a quoted int64
  private static final String RULE_JSON = "{\"id\":\"r1\",\"version\":\"7\",\"name\":\"n\",\"description\":\"d\","
      + "\"enabled\":true,\"ruleFamily\":\"f\",\"actionKinds\":[\"a\"],\"effect\":\"allow\",\"principalType\":\"user\","
      + "\"principalSelector\":[\"u1\"],\"resourceTargets\":[{\"type\":\"doc\",\"allOfType\":false,\"ids\":[\"x\"]}],"
      + "\"grants\":[{\"scopes\":[\"s\"],\"allowedAudiences\":[\"aud\"],\"allScopes\":true}],"
      + "\"conditions\":[{\"key\":\"k\",\"operator\":\"in\",\"value\":[\"v1\",\"v2\"]}],"
      + "\"createdTime\":1,\"modifiedTime\":2,\"evaluationOrder\":3,\"expireTime\":4,\"unknownField\":1}";

  private static PolicyService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getPolicyService();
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
    assertEquals("POST", request.getMethod());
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

  private static PolicyRule rule(String id) {
    return PolicyRule.builder()
        .id(id)
        .version(7L)
        .name("n")
        .description("d")
        .enabled(true)
        .ruleFamily("f")
        .actionKinds(Arrays.asList("a"))
        .effect("allow")
        .principalType("user")
        .principalSelector(Arrays.asList("u1"))
        .resourceTargets(Collections.singletonList(
            RuleResourceTarget.builder().type("doc").allOfType(false).ids(Arrays.asList("x")).build()))
        .grants(Collections.singletonList(PolicyRuleGrant.builder()
            .scopes(Arrays.asList("s")).allowedAudiences(Arrays.asList("aud")).allScopes(true).build()))
        .conditions(Collections.singletonList(
            PolicyRuleCondition.builder().key("k").operator("in").value(Arrays.asList("v1", "v2")).build()))
        .expireTime(4L)
        .build();
  }

  private static Map<String, Object> ruleJson(String id) {
    Map<String, Object> m = new HashMap<>();
    if (id != null) {
      m.put("id", id);
    }
    m.put("version", "7");
    m.put("name", "n");
    m.put("description", "d");
    m.put("enabled", true);
    m.put("ruleFamily", "f");
    m.put("actionKinds", Arrays.asList("a"));
    m.put("effect", "allow");
    m.put("principalType", "user");
    m.put("principalSelector", Arrays.asList("u1"));
    m.put("resourceTargets", Collections.singletonList(
        mapOf("type", "doc", "allOfType", false, "ids", Arrays.asList("x"))));
    m.put("grants", Collections.singletonList(
        mapOf("scopes", Arrays.asList("s"), "allowedAudiences", Arrays.asList("aud"), "allScopes", true)));
    m.put("conditions", Collections.singletonList(
        mapOf("key", "k", "operator", "in", "value", Arrays.asList("v1", "v2"))));
    m.put("expireTime", 4);
    return m;
  }

  private static void assertRule(PolicyRule r) {
    assertEquals("r1", r.getId());
    assertEquals(7L, r.getVersion());
    assertEquals("n", r.getName());
    assertEquals("d", r.getDescription());
    assertEquals(true, r.getEnabled());
    assertEquals("f", r.getRuleFamily());
    assertEquals(Arrays.asList("a"), r.getActionKinds());
    assertEquals("allow", r.getEffect());
    assertEquals("user", r.getPrincipalType());
    assertEquals(Arrays.asList("u1"), r.getPrincipalSelector());
    assertEquals("doc", r.getResourceTargets().get(0).getType());
    assertEquals(false, r.getResourceTargets().get(0).getAllOfType());
    assertEquals(Arrays.asList("x"), r.getResourceTargets().get(0).getIds());
    assertEquals(Arrays.asList("s"), r.getGrants().get(0).getScopes());
    assertEquals(Arrays.asList("aud"), r.getGrants().get(0).getAllowedAudiences());
    assertEquals(true, r.getGrants().get(0).getAllScopes());
    assertEquals("k", r.getConditions().get(0).getKey());
    assertEquals("in", r.getConditions().get(0).getOperator());
    assertEquals(Arrays.asList("v1", "v2"), r.getConditions().get(0).getValue());
    assertEquals(1L, r.getCreatedTime());
    assertEquals(2L, r.getModifiedTime());
    assertEquals(3, r.getEvaluationOrder());
    assertEquals(4L, r.getExpireTime());
  }

  private static void assertInvalidRule(Consumer<PolicyRule> call) {
    assertInvalid("policyRule", () -> call.accept(null));
    assertInvalid("name", () -> call.accept(PolicyRule.builder().id("r1").name(" ").build()));
    assertInvalid("type", () -> call.accept(PolicyRule.builder().id("r1").name("n")
        .resourceTargets(Collections.singletonList(RuleResourceTarget.builder().build())).build()));
    assertInvalid("key", () -> call.accept(PolicyRule.builder().id("r1").name("n")
        .conditions(Collections.singletonList(PolicyRuleCondition.builder().operator("equal").build())).build()));
  }

  @Test
  void testCreatePolicyRule() throws Exception {
    PolicyService service = service();
    assertInvalidRule(service::createPolicyRule);
    AtomicReference<PolicyRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"policyRule\":" + RULE_JSON + "}",
        () -> res.set(service.createPolicyRule(rule(null))));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/policies/rule/create"));
    assertEquals(mapOf("policyRule", ruleJson(null)), requestBody(request));
    assertRule(res.get());
    // unset fields are left out
    request = captureRequest("{}", () -> res.set(service.createPolicyRule(PolicyRule.builder().name("n").build())));
    assertEquals(mapOf("policyRule", mapOf("name", "n")), requestBody(request));
    assertNull(res.get());
  }

  @Test
  void testUpdatePolicyRule() throws Exception {
    PolicyService service = service();
    assertInvalidRule(service::updatePolicyRule);
    assertInvalid("id", () -> service.updatePolicyRule(PolicyRule.builder().name("n").build()));
    AtomicReference<PolicyRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"policyRule\":" + RULE_JSON + "}",
        () -> res.set(service.updatePolicyRule(rule("r1"))));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/policies/rule/update"));
    assertEquals(mapOf("policyRule", ruleJson("r1")), requestBody(request));
    assertRule(res.get());
  }

  @Test
  void testDeletePolicyRule() throws Exception {
    PolicyService service = service();
    assertInvalid("id", () -> service.deletePolicyRule(null));
    ClassicHttpRequest request = captureRequest("{\"id\":\"r1\"}", () -> service.deletePolicyRule("r1"));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/policies/rule/delete"));
    assertEquals(mapOf("id", "r1"), requestBody(request));
  }

  @Test
  void testLoadPolicyRule() throws Exception {
    PolicyService service = service();
    assertInvalid("id", () -> service.loadPolicyRule(""));
    AtomicReference<PolicyRule> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"policyRule\":" + RULE_JSON + "}",
        () -> res.set(service.loadPolicyRule("r1")));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/policies/rule/load"));
    assertEquals(mapOf("id", "r1"), requestBody(request));
    assertRule(res.get());
    // a numeric version is accepted too
    captureRequest("{\"policyRule\":{\"version\":8}}", () -> res.set(service.loadPolicyRule("r1")));
    assertEquals(8L, res.get().getVersion());
  }

  @Test
  void testSearchPolicyRules() throws Exception {
    PolicyService service = service();
    assertInvalid("field", () -> service.searchPolicyRules(PolicyRuleSearchOptions.builder()
        .sort(Collections.singletonList(SortField.builder().desc(true).build())).build()));
    AtomicReference<PolicyRulesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"policyRules\":[" + RULE_JSON + "],\"total\":1}",
        () -> res.set(service.searchPolicyRules(PolicyRuleSearchOptions.builder()
            .searchFields(Collections.singletonList(SearchField.builder().field("name").valArr(Arrays.asList("a"))
                .valStr("b").negative(true).valType("string").build()))
            .batchSize(10)
            .page(2)
            .text("t")
            .sort(Collections.singletonList(SortField.builder().field("name").desc(true).build()))
            .ruleFamily(Arrays.asList("f"))
            .actionKind(Arrays.asList("a"))
            .effect(Arrays.asList("allow"))
            .principalType(Arrays.asList("user"))
            .resourceType(Arrays.asList("doc"))
            .enabled(false)
            .build())));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/policies/rule/search"));
    Map<String, Object> expected = new HashMap<>();
    expected.put("searchFields", Collections.singletonList(mapOf("field", "name", "valArr", Arrays.asList("a"),
        "valStr", "b", "negative", true, "valType", "string")));
    expected.put("batchSize", 10);
    expected.put("page", 2);
    expected.put("text", "t");
    expected.put("sort", Collections.singletonList(mapOf("field", "name", "desc", true)));
    expected.put("ruleFamily", Arrays.asList("f"));
    expected.put("actionKind", Arrays.asList("a"));
    expected.put("effect", Arrays.asList("allow"));
    expected.put("principalType", Arrays.asList("user"));
    expected.put("resourceType", Arrays.asList("doc"));
    expected.put("enabled", false);
    assertEquals(expected, requestBody(request));
    assertEquals(1, res.get().getTotal());
    assertRule(res.get().getPolicyRules().get(0));
    // no options sends an empty request
    request = captureRequest("{}", () -> res.set(service.searchPolicyRules(null)));
    assertEquals(Collections.emptyMap(), requestBody(request));
  }

  @Test
  void testReorderPolicyRule() throws Exception {
    PolicyService service = service();
    assertInvalid("ruleId", () -> service.reorderPolicyRule(" ", 1));
    AtomicReference<List<PolicyRule>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"policyRules\":[" + RULE_JSON + "]}",
        () -> res.set(service.reorderPolicyRule("r1", 2)));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/policies/rule/reorder"));
    assertEquals(mapOf("ruleId", "r1", "position", 2), requestBody(request));
    assertRule(res.get().get(0));
  }

  @Test
  void testLoadPolicyRuleSettings() throws Exception {
    PolicyService service = service();
    AtomicReference<PolicyRuleSettings> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"settings\":{\"defaultAction\":\"block\",\"version\":\"3\"}}",
        () -> res.set(service.loadPolicyRuleSettings()));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/policies/settings/load"));
    assertEquals(Collections.emptyMap(), requestBody(request));
    assertEquals(PolicyRuleDefaultAction.BLOCK, res.get().getDefaultAction());
    assertEquals(3L, res.get().getVersion());
    // unconfigured is "", unknown values pass through
    captureRequest("{\"settings\":{\"defaultAction\":\"\"}}", () -> res.set(service.loadPolicyRuleSettings()));
    assertNull(res.get().getDefaultAction());
    captureRequest("{\"settings\":{\"defaultAction\":\"audit\"}}", () -> res.set(service.loadPolicyRuleSettings()));
    assertEquals("audit", res.get().getDefaultAction().getValue());
  }

  @Test
  void testUpdatePolicyRuleSettings() throws Exception {
    PolicyService service = service();
    assertInvalid("settings", () -> service.updatePolicyRuleSettings(null));
    assertInvalid("defaultAction", () -> service.updatePolicyRuleSettings(PolicyRuleSettings.builder().build()));
    AtomicReference<PolicyRuleSettings> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"settings\":{\"defaultAction\":\"allow\",\"version\":\"4\"}}",
        () -> res.set(service.updatePolicyRuleSettings(
            PolicyRuleSettings.builder().defaultAction(PolicyRuleDefaultAction.ALLOW).version(3L).build())));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/policies/settings/update"));
    assertEquals(mapOf("settings", mapOf("defaultAction", "allow", "version", "3")), requestBody(request));
    assertEquals(PolicyRuleDefaultAction.ALLOW, res.get().getDefaultAction());
    assertEquals(4L, res.get().getVersion());
  }
}
