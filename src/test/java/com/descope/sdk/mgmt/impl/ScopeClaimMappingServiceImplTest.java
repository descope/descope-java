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

import com.descope.enums.ClaimTokenTarget;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.scopeclaimmapping.ClaimTokenTargets;
import com.descope.model.scopeclaimmapping.ScopeClaimMappingEntry;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.ScopeClaimMappingService;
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
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class ScopeClaimMappingServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static ScopeClaimMappingService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getScopeClaimMappingService();
  }

  // Runs the call against a mocked HTTP client and returns the request it sent.
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ClassicHttpRequest captureRequest(int code, String responseBody, Runnable call) throws IOException {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> {
      ClassicHttpResponse response = mock(ClassicHttpResponse.class);
      when(response.getCode()).thenReturn(code);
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

  private static ClassicHttpRequest captureRequest(String responseBody, Runnable call) throws IOException {
    return captureRequest(200, responseBody, call);
  }

  private static Map<?, ?> requestBody(ClassicHttpRequest request) throws IOException {
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new ObjectMapper().readValue(bs.toByteArray(), Map.class);
  }

  @Test
  void testGetScopeClaimMapping() throws Exception {
    AtomicReference<List<ScopeClaimMappingEntry>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"mappings\":[{\"scope\":\"email\","
        + "\"claims\":{\"email\":\"{{user.email}}\"},\"description\":\"d\","
        + "\"claimTargets\":{\"email\":{\"tokens\":[\"idToken\",\"userInfo\",\"futureToken\"]}},"
        + "\"addToNewApplications\":true,\"unknownField\":1},{\"scope\":\"profile\"}]}",
        () -> res.set(service().getScopeClaimMapping()));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scopeClaimMapping/get"));
    assertEquals(Collections.emptyMap(), requestBody(request));
    assertEquals(2, res.get().size());
    ScopeClaimMappingEntry entry = res.get().get(0);
    assertEquals("email", entry.getScope());
    assertEquals(mapOf("email", "{{user.email}}"), entry.getClaims());
    assertEquals("d", entry.getDescription());
    assertEquals(
        Arrays.asList(ClaimTokenTarget.ID_TOKEN, ClaimTokenTarget.USER_INFO, ClaimTokenTarget.of("futureToken")),
        entry.getClaimTargets().get("email").getTokens());
    assertEquals(true, entry.getAddToNewApplications());
    assertEquals("profile", res.get().get(1).getScope());
    assertNull(res.get().get(1).getDescription());
  }

  @Test
  void testGetScopeClaimMappingEmpty() throws Exception {
    AtomicReference<List<ScopeClaimMappingEntry>> res = new AtomicReference<>();
    captureRequest("{}", () -> res.set(service().getScopeClaimMapping()));
    assertEquals(Collections.emptyList(), res.get());
  }

  @Test
  void testSetScopeClaimMapping() throws Exception {
    ScopeClaimMappingEntry entry = ScopeClaimMappingEntry.builder()
        .scope("email")
        .claims(mapOf("email", "{{user.email}}"))
        .description("d")
        .claimTargets(mapOf("email", ClaimTokenTargets.builder()
            .tokens(Arrays.asList(ClaimTokenTarget.ACCESS_TOKEN, ClaimTokenTarget.ID_TOKEN)).build()))
        .addToNewApplications(false)
        .build();
    ScopeClaimMappingEntry minimal = ScopeClaimMappingEntry.builder().scope("profile").build();
    ClassicHttpRequest request = captureRequest("{}",
        () -> service().setScopeClaimMapping(Arrays.asList(entry, minimal)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scopeClaimMapping/set"));
    assertEquals(mapOf("mappings", Arrays.asList(
        mapOf("scope", "email", "claims", mapOf("email", "{{user.email}}"), "description", "d",
            "claimTargets", mapOf("email", mapOf("tokens", Arrays.asList("accessToken", "idToken"))),
            "addToNewApplications", false),
        mapOf("scope", "profile"))), requestBody(request));
  }

  @Test
  void testSetScopeClaimMappingNullClears() throws Exception {
    ClassicHttpRequest request = captureRequest("{}", () -> service().setScopeClaimMapping(null));
    assertEquals(mapOf("mappings", Collections.emptyList()), requestBody(request));
  }

  @Test
  void testDeleteScopeClaimMapping() throws Exception {
    ClassicHttpRequest request = captureRequest("{}", () -> service().deleteScopeClaimMapping());
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/scopeClaimMapping/delete"));
    assertEquals(Collections.emptyMap(), requestBody(request));
  }

  @Test
  void testScopeClaimMappingServerError() throws Exception {
    assertThrows(ServerCommonException.class, () -> captureRequest(400,
        "{\"errorCode\":\"E011001\",\"errorDescription\":\"bad request\"}",
        () -> service().deleteScopeClaimMapping()));
  }
}
