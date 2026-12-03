package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.enums.AuditType;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.audit.AuditCreateRequest;
import com.descope.model.audit.AuditSearchRequest;
import com.descope.model.audit.AuditSearchResponse;
import com.descope.model.audit.AuditWebhook;
import com.descope.model.audit.AuditWebhookApiKeyAuthentication;
import com.descope.model.audit.AuditWebhookAuthentication;
import com.descope.model.audit.AuditWebhookBasicAuthentication;
import com.descope.model.audit.AuditWebhookFilter;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.mgmt.ManagementServices;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.AuditService;
import com.descope.sdk.mgmt.impl.AuditServiceImpl.ActualAuditRecord;
import com.descope.sdk.mgmt.impl.AuditServiceImpl.ActualAuditSearchResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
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

public class AuditServiceImplTest {
  private AuditService auditService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    ManagementServices mgmtServices = ManagementServiceBuilder.buildServices(client);
    this.auditService = mgmtServices.getAuditService();
  }

  @Test
  void testSearchForSuccess() {
    ActualAuditRecord auditRecord = mock(AuditServiceImpl.ActualAuditRecord.class);
    ActualAuditSearchResponse auditResponse =
        new AuditServiceImpl.ActualAuditSearchResponse(Arrays.asList(auditRecord));
    Instant now = Instant.now();
    auditRecord.occurred = String.valueOf(now.toEpochMilli());
    auditRecord.externalIds = Arrays.asList("id1", "id2");
    AuditSearchRequest auditSearchRequest = new AuditSearchRequest();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(auditResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      AuditSearchResponse response = auditService.search(auditSearchRequest);
      assertThat(response.getAudits().size()).isEqualTo(1);
      assertThat(response.getAudits().get(0).getOccurred().toEpochMilli())
          .isEqualTo(now.toEpochMilli());
      assertThat(response.getAudits().get(0).getLoginIds().size()).isEqualTo(2);
    }
  }

  @Test
  void testSearchAllForInvalidFrom() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                auditService.search(
                    AuditSearchRequest.builder()
                        .from(Instant.now().minus(Duration.ofDays(31)))
                        .build()));
    assertNotNull(thrown);
    assertEquals("The from argument is invalid", thrown.getMessage());
  }

  @Test
  void testSearchAllForInvalidTo() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                auditService.search(
                    AuditSearchRequest.builder()
                        .to(Instant.now().plus(Duration.ofDays(1)))
                        .build()));
    assertNotNull(thrown);
    assertEquals("The to argument is invalid", thrown.getMessage());
  }

  @Test
  void testSetAuditWebhookForInvalidArguments() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> auditService.setAuditWebhook(null));
    assertEquals("The AuditWebhook argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> auditService.setAuditWebhook(AuditWebhook.builder().url("https://example.com").build()));
    assertEquals("The AuditWebhook.Name argument is invalid", thrown.getMessage());
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void testSetAuditWebhookForSuccess() throws Exception {
    String projectId = "P123456789012345678901234567";
    String managementKey = "some-management-key";
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(projectId)
        .managementKey(managementKey)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    AuditService service = ManagementServiceBuilder.buildServices(client).getAuditService();
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> {
      ClassicHttpResponse response = mock(ClassicHttpResponse.class);
      when(response.getCode()).thenReturn(200);
      HttpEntity entity = mock(HttpEntity.class);
      when(entity.getContent()).thenReturn(new ByteArrayInputStream("{}".getBytes(StandardCharsets.UTF_8)));
      when(response.getEntity()).thenReturn(entity);
      return ((HttpClientResponseHandler) inv.getArgument(1)).handleResponse(response);
    }).when(httpClient).execute(captor.capture(), any(HttpClientResponseHandler.class));
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      service.setAuditWebhook(AuditWebhook.builder()
          .name("hook")
          .description("desc")
          .url("https://example.com/hook")
          .authentication(AuditWebhookAuthentication.builder()
              .bearerToken("bt")
              .basic(AuditWebhookBasicAuthentication.builder().username("u").password("p").build())
              .apiKey(AuditWebhookApiKeyAuthentication.builder().key("k").token("t").build())
              .build())
          .hmacSecret("secret")
          .headers(mapOf("h1", "v1"))
          .insecure(true)
          .filters(Arrays.asList(
              AuditWebhookFilter.builder().filterType("actions").operator("includes")
                  .values(Arrays.asList("action1", "action2")).build(),
              AuditWebhookFilter.builder().filterType("tenants").operator("excludes")
                  .values(Arrays.asList("tenant1")).build()))
          .build());
    }
    ClassicHttpRequest request = captor.getValue();
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/connector/audit/web/set"));
    assertEquals("Bearer " + projectId + ":" + managementKey, request.getFirstHeader("Authorization").getValue());
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    Map<?, ?> body = new ObjectMapper().readValue(bs.toByteArray(), Map.class);
    Map<String, Object> expected = new HashMap<>(mapOf(
        "name", "hook",
        "description", "desc",
        "url", "https://example.com/hook",
        "hmacSecret", "secret",
        "headers", mapOf("h1", "v1"),
        "insecure", true));
    expected.put("authentication", mapOf(
        "bearerToken", "bt",
        "basic", mapOf("username", "u", "password", "p"),
        "apiKey", mapOf("key", "k", "token", "t")));
    expected.put("filters", Arrays.asList(
        mapOf("filterType", "actions", "operator", "includes", "values", Arrays.asList("action1", "action2")),
        mapOf("filterType", "tenants", "operator", "excludes", "values", Arrays.asList("tenant1"))));
    assertEquals(expected, body);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() throws Exception {
    String actor = TestUtils.getRandomName("act-");
    auditService.createEvent(
      new AuditCreateRequest("123456789012345678901234567890", "kiki", AuditType.INFO, actor, "t", mapOf("a", "b")));
    Thread.sleep(60000);
    AuditSearchResponse searchRes = auditService.search(
        AuditSearchRequest.builder()
          .actorIds(Arrays.asList(actor))
          .tenants(Arrays.asList("t"))
          .build());
    assertThat(searchRes.getAudits()).isNotEmpty();
    assertThat(searchRes.getAudits().get(0).getAction()).isEqualTo("kiki");
    assertThat(searchRes.getAudits().get(0).getActorId()).isEqualTo(actor);
    assertThat(searchRes.getAudits().get(0).getUserId()).isEqualTo("123456789012345678901234567890");
    assertThat(searchRes.getAudits().get(0).getType()).isEqualTo(AuditType.INFO);
    assertThat(searchRes.getAudits().get(0).getTenants()).isNotEmpty();
  }
}
