package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.enums.AnalyticsGroupByCreated;
import com.descope.model.analytics.AnalyticRecord;
import com.descope.model.analytics.AnalyticsSearchRequest;
import com.descope.model.analytics.AnalyticsSearchResponse;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.AnalyticsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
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
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class AnalyticsServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static AnalyticsService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getAnalyticsService();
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

  @Test
  void testSearch() throws Exception {
    AnalyticsService service = service();
    AtomicReference<AnalyticsSearchResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"analytics\":[{\"projectId\":\"p1\",\"action\":\"LoginSucceed\","
        + "\"created\":\"1700000000000\",\"device\":\"Desktop\",\"method\":\"otp\",\"geo\":\"US\",\"tenant\":\"t1\","
        + "\"referrer\":\"r1\",\"cnt\":\"42\",\"unknownField\":1},{\"created\":1700000000001,\"cnt\":7}]}",
        () -> res.set(service.search(AnalyticsSearchRequest.builder()
            .from(Instant.ofEpochMilli(1690000000000L))
            .to(Instant.ofEpochMilli(1700000000000L))
            .actions(Arrays.asList("LoginSucceed"))
            .excludedActions(Arrays.asList("LoginFailed"))
            .devices(Arrays.asList("Desktop"))
            .methods(Arrays.asList("otp"))
            .geos(Arrays.asList("US"))
            .tenants(Arrays.asList("t1"))
            .groupByAction(true)
            .groupByDevice(true)
            .groupByMethod(true)
            .groupByGeo(true)
            .groupByTenant(true)
            .groupByReferrer(false)
            .groupByCreated(AnalyticsGroupByCreated.DAY)
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/analytics/search"));
    Map<String, Object> expected = new HashMap<>();
    expected.put("from", "1690000000000");
    expected.put("to", "1700000000000");
    expected.put("actions", Arrays.asList("LoginSucceed"));
    expected.put("excludedActions", Arrays.asList("LoginFailed"));
    expected.put("devices", Arrays.asList("Desktop"));
    expected.put("methods", Arrays.asList("otp"));
    expected.put("geos", Arrays.asList("US"));
    expected.put("tenants", Arrays.asList("t1"));
    expected.put("groupByAction", true);
    expected.put("groupByDevice", true);
    expected.put("groupByMethod", true);
    expected.put("groupByGeo", true);
    expected.put("groupByTenant", true);
    expected.put("groupByReferrer", false);
    expected.put("groupByCreated", "d");
    assertEquals(expected, requestBody(request));

    AnalyticRecord r = res.get().getAnalytics().get(0);
    assertEquals("p1", r.getProjectId());
    assertEquals("LoginSucceed", r.getAction());
    assertEquals(Instant.ofEpochMilli(1700000000000L), r.getCreated());
    assertEquals("Desktop", r.getDevice());
    assertEquals("otp", r.getMethod());
    assertEquals("US", r.getGeo());
    assertEquals("t1", r.getTenant());
    assertEquals("r1", r.getReferrer());
    assertEquals(42L, r.getCnt());
    AnalyticRecord numeric = res.get().getAnalytics().get(1);
    assertEquals(Instant.ofEpochMilli(1700000000001L), numeric.getCreated());
    assertEquals(7L, numeric.getCnt());
  }

  @Test
  void testSearchOmitsUnsetFields() throws Exception {
    AnalyticsService service = service();
    AtomicReference<AnalyticsSearchResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{}", () -> res.set(service.search(null)));
    assertEquals(Collections.emptyMap(), requestBody(request));
    assertEquals(Collections.emptyList(), res.get().getAnalytics());

    request = captureRequest("{\"analytics\":[{}]}", () -> res.set(service.search(
        AnalyticsSearchRequest.builder().groupByCreated(AnalyticsGroupByCreated.of("x")).build())));
    assertEquals(mapOf("groupByCreated", "x"), requestBody(request));
    assertNull(res.get().getAnalytics().get(0).getCreated());
    assertNull(res.get().getAnalytics().get(0).getCnt());
  }
}
