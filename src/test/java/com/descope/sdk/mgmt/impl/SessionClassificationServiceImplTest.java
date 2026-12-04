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

import com.descope.enums.SessionTimeLimitRule;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.sessionclassification.SessionClassification;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.SessionClassificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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

class SessionClassificationServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String CLASSIFICATION_JSON = "{\"name\":\"c1\",\"description\":\"d\","
      + "\"sessionTimeLimitRule\":\"SESSION_TIME_LIMIT_RULE_MIN_OF_TENANTS\",\"accessAllTenants\":true,"
      + "\"maxConcurrentSessions\":3,\"createdTime\":100,\"modifiedTime\":200,\"version\":4,\"unknownField\":1}";

  private static SessionClassificationService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getSessionClassificationService();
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

  private static void assertClassification(SessionClassification c) {
    assertEquals("c1", c.getName());
    assertEquals("d", c.getDescription());
    assertEquals(SessionTimeLimitRule.MIN_OF_TENANTS, c.getSessionTimeLimitRule());
    assertEquals(true, c.getAccessAllTenants());
    assertEquals(3, c.getMaxConcurrentSessions());
    assertEquals(100, c.getCreatedTime());
    assertEquals(200, c.getModifiedTime());
    assertEquals(4, c.getVersion());
  }

  @Test
  void testGetSessionClassification() throws Exception {
    SessionClassificationService service = service();
    assertInvalid("name", () -> service.getSessionClassification(null));
    assertInvalid("name", () -> service.getSessionClassification(" "));
    AtomicReference<SessionClassification> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(CLASSIFICATION_JSON,
        () -> res.set(service.getSessionClassification("c1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sessionclassification?name=c1"));
    assertClassification(res.get());
  }

  @Test
  void testSetSessionClassification() throws Exception {
    SessionClassificationService service = service();
    assertInvalid("classification", () -> service.setSessionClassification(null));
    assertInvalid("name", () -> service.setSessionClassification(
        SessionClassification.builder().description("d").build()));
    AtomicReference<SessionClassification> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(CLASSIFICATION_JSON,
        () -> res.set(service.setSessionClassification(SessionClassification.builder()
            .name("c1")
            .description("d")
            .sessionTimeLimitRule(SessionTimeLimitRule.CURRENT_TENANT)
            .accessAllTenants(false)
            .maxConcurrentSessions(0)
            .version(4)
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sessionclassification"));
    assertEquals(mapOf("name", "c1", "description", "d",
        "sessionTimeLimitRule", "SESSION_TIME_LIMIT_RULE_CURRENT_TENANT", "accessAllTenants", false,
        "maxConcurrentSessions", 0, "version", 4), requestBody(request));
    assertClassification(res.get());
    // unset fields are left out
    request = captureRequest(CLASSIFICATION_JSON,
        () -> service.setSessionClassification(SessionClassification.builder().name("c1").build()));
    assertEquals(mapOf("name", "c1"), requestBody(request));
  }

  @Test
  void testDeleteSessionClassification() throws Exception {
    SessionClassificationService service = service();
    assertInvalid("name", () -> service.deleteSessionClassification(""));
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteSessionClassification("c1"));
    assertEquals("DELETE", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sessionclassification?name=c1"));
  }

  @Test
  void testLoadAllSessionClassifications() throws Exception {
    SessionClassificationService service = service();
    AtomicReference<List<SessionClassification>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"classifications\":[" + CLASSIFICATION_JSON + "]}",
        () -> res.set(service.loadAllSessionClassifications()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sessionclassification/all"));
    assertEquals(1, res.get().size());
    assertClassification(res.get().get(0));
    captureRequest("{}", () -> res.set(service.loadAllSessionClassifications()));
    assertNull(res.get());
  }

  @Test
  void testUnknownRulePassesThrough() throws Exception {
    AtomicReference<SessionClassification> res = new AtomicReference<>();
    captureRequest("{\"name\":\"c1\",\"sessionTimeLimitRule\":\"SESSION_TIME_LIMIT_RULE_NEW\"}",
        () -> res.set(service().getSessionClassification("c1")));
    assertEquals("SESSION_TIME_LIMIT_RULE_NEW", res.get().getSessionTimeLimitRule().getValue());
    captureRequest("{\"name\":\"c1\",\"sessionTimeLimitRule\":\"\"}",
        () -> res.set(service().getSessionClassification("c1")));
    assertNull(res.get().getSessionTimeLimitRule());
  }
}
