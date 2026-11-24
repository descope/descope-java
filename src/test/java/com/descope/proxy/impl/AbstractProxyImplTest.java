package com.descope.proxy.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import com.descope.exception.DescopeException;
import com.descope.exception.ErrorCode;
import com.descope.exception.UserConflictException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.util.Timeout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class AbstractProxyImplTest {

  private long[] originalDelays;

  @BeforeEach
  void setUp() {
    originalDelays = AbstractProxyImpl.retryDelaysMs;
    AbstractProxyImpl.retryDelaysMs = new long[] {0L, 0L, 0L};
  }

  @AfterEach
  void tearDown() {
    AbstractProxyImpl.retryDelaysMs = originalDelays;
  }

  @Test
  void testRetryDelayConfig() {
    assertEquals(3, originalDelays.length);
    assertEquals(100L, originalDelays[0]);
    assertEquals(5000L, originalDelays[1]);
    assertEquals(5000L, originalDelays[2]);
  }

  @Test
  void testRetryStatusCodesConfig() {
    assertTrue(AbstractProxyImpl.retryableStatusCodes.contains(503));
    assertTrue(AbstractProxyImpl.retryableStatusCodes.contains(520));
    assertTrue(AbstractProxyImpl.retryableStatusCodes.contains(521));
    assertTrue(AbstractProxyImpl.retryableStatusCodes.contains(522));
    assertTrue(AbstractProxyImpl.retryableStatusCodes.contains(524));
    assertTrue(AbstractProxyImpl.retryableStatusCodes.contains(530));
    assertEquals(6, AbstractProxyImpl.retryableStatusCodes.size());
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void testRetryOnRetryableStatusCodes() throws IOException {
    List<Integer> retryableCodes = Arrays.asList(503, 520, 521, 522, 524, 530);
    for (int statusCode : retryableCodes) {
      AtomicInteger callCount = new AtomicInteger(0);
      CloseableHttpClient mockClient = mock(CloseableHttpClient.class);
      doAnswer(inv -> {
        HttpClientResponseHandler handler = (HttpClientResponseHandler) inv.getArgument(1);
        if (callCount.getAndIncrement() == 0) {
          return handler.handleResponse(retryableResponse(statusCode));
        }
        return handler.handleResponse(successResponse("{}"));
      }).when(mockClient).execute(any(ClassicHttpRequest.class), any(HttpClientResponseHandler.class));

      try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
        HttpClientsStub.stub(mockedHttpClients, mockClient);
        ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
        Object result = proxy.get(URI.create("http://localhost/test"), Map.class);
        assertEquals(2, callCount.get(), "Expected retry for status " + statusCode);
        assertTrue(result instanceof Map);
      }
    }
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void testHttpTimeoutIsConfigurable() throws IOException {
    CloseableHttpClient mockClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> ((HttpClientResponseHandler) inv.getArgument(1))
        .handleResponse(successResponse("{}")))
        .when(mockClient).execute(any(ClassicHttpRequest.class), any(HttpClientResponseHandler.class));
    for (int[] c : new int[][] {{5, 5}, {0, 30}}) {
      try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
        HttpClientBuilder builder = HttpClientsStub.stub(mockedHttpClients, mockClient);
        Client client = Client.builder().httpTimeoutSeconds(c[0]).build();
        new ApiProxyImpl(() -> "", client).get(URI.create("http://localhost/test"), Map.class);
        ArgumentCaptor<RequestConfig> captor = ArgumentCaptor.forClass(RequestConfig.class);
        verify(builder).setDefaultRequestConfig(captor.capture());
        assertEquals(Timeout.ofSeconds(c[1]), captor.getValue().getResponseTimeout());
        assertEquals(Timeout.ofSeconds(c[1]), captor.getValue().getConnectionRequestTimeout());
      }
    }
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void testRetryUpToThreeTimes() throws IOException {
    AtomicInteger callCount = new AtomicInteger(0);
    CloseableHttpClient mockClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> {
      HttpClientResponseHandler handler = (HttpClientResponseHandler) inv.getArgument(1);
      callCount.getAndIncrement();
      // Use errorResponse so the entity is available when retries are exhausted on the 4th call
      return handler.handleResponse(errorResponse(503,
          "{\"errorCode\":\"E503\",\"errorDescription\":\"service unavailable\"}"));
    }).when(mockClient).execute(any(ClassicHttpRequest.class), any(HttpClientResponseHandler.class));

    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, mockClient);
      ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      assertThrows(DescopeException.class,
          () -> proxy.get(URI.create("http://localhost/test"), Map.class));
      // 1 original + 3 retries = 4 total calls
      assertEquals(4, callCount.get());
    }
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void testNoRetryOnNonRetryableStatusCodes() throws IOException {
    List<Integer> nonRetryableCodes = Arrays.asList(400, 401, 403, 404, 500, 502);
    for (int statusCode : nonRetryableCodes) {
      AtomicInteger callCount = new AtomicInteger(0);
      CloseableHttpClient mockClient = mock(CloseableHttpClient.class);
      doAnswer(inv -> {
        HttpClientResponseHandler handler = (HttpClientResponseHandler) inv.getArgument(1);
        callCount.getAndIncrement();
        return handler.handleResponse(errorResponse(statusCode,
            "{\"errorCode\":\"E0\",\"errorDescription\":\"error\"}"));
      }).when(mockClient).execute(any(ClassicHttpRequest.class), any(HttpClientResponseHandler.class));

      try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
        HttpClientsStub.stub(mockedHttpClients, mockClient);
        ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
        assertThrows(DescopeException.class,
            () -> proxy.get(URI.create("http://localhost/test"), Map.class));
        assertEquals(1, callCount.get(), "Should not retry on status " + statusCode);
      }
    }
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void testSuccessOnThirdRetry() throws IOException {
    AtomicInteger callCount = new AtomicInteger(0);
    CloseableHttpClient mockClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> {
      HttpClientResponseHandler handler = (HttpClientResponseHandler) inv.getArgument(1);
      int call = callCount.getAndIncrement();
      if (call < 3) {
        return handler.handleResponse(retryableResponse(503));
      }
      return handler.handleResponse(successResponse("{}"));
    }).when(mockClient).execute(any(ClassicHttpRequest.class), any(HttpClientResponseHandler.class));

    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, mockClient);
      ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      Object result = proxy.get(URI.create("http://localhost/test"), Map.class);
      assertEquals(4, callCount.get());
      assertTrue(result instanceof Map);
    }
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void testConflictErrorCodesThrowUserConflictException() throws IOException {
    Map<String, Integer> conflictResponses = new java.util.LinkedHashMap<>();
    conflictResponses.put(ErrorCode.USER_UPDATE_CONFLICT, 409);
    conflictResponses.put(ErrorCode.AUTH_USER_UPDATE_CONFLICT, 400);
    for (Map.Entry<String, Integer> entry : conflictResponses.entrySet()) {
      CloseableHttpClient mockClient = mock(CloseableHttpClient.class);
      doAnswer(inv -> {
        HttpClientResponseHandler handler = (HttpClientResponseHandler) inv.getArgument(1);
        return handler.handleResponse(errorResponse(entry.getValue(),
            "{\"errorCode\":\"" + entry.getKey() + "\",\"errorDescription\":\"conflict\"}"));
      }).when(mockClient).execute(any(ClassicHttpRequest.class), any(HttpClientResponseHandler.class));

      try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
        HttpClientsStub.stub(mockedHttpClients, mockClient);
        ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
        UserConflictException thrown = assertThrows(UserConflictException.class,
            () -> proxy.get(URI.create("http://localhost/test"), Map.class));
        assertEquals(entry.getKey(), thrown.getCode());
        assertEquals("conflict", thrown.getMessage());
      }
    }
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void testGenericErrorCodesDoNotThrowUserConflictException() throws IOException {
    // These are generic bad request / validation codes reused all over the API, mapping them to a
    // conflict would misreport unrelated failures (descope/etc#18009)
    List<String> genericCodes = Arrays.asList(
        ErrorCode.BAD_REQUEST, ErrorCode.VALIDATION_FAILURE, ErrorCode.USER_NOT_FOUND,
        ErrorCode.USER_ALREADY_EXISTS);
    for (String errorCode : genericCodes) {
      CloseableHttpClient mockClient = mock(CloseableHttpClient.class);
      doAnswer(inv -> {
        HttpClientResponseHandler handler = (HttpClientResponseHandler) inv.getArgument(1);
        return handler.handleResponse(errorResponse(400,
            "{\"errorCode\":\"" + errorCode + "\",\"errorDescription\":\"error\"}"));
      }).when(mockClient).execute(any(ClassicHttpRequest.class), any(HttpClientResponseHandler.class));

      try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
        HttpClientsStub.stub(mockedHttpClients, mockClient);
        ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
        DescopeException thrown = assertThrows(DescopeException.class,
            () -> proxy.get(URI.create("http://localhost/test"), Map.class));
        assertFalse(thrown instanceof UserConflictException, "Unexpected conflict for " + errorCode);
        assertEquals(errorCode, thrown.getCode());
      }
    }
  }

  @Test
  void testVoidReturnAcceptsEmptyBody() throws IOException {
    final CloseableHttpClient mockClient = clientReturning(successResponse(""), null);
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(mockClient);
      final ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      assertNull(proxy.post(URI.create("http://localhost/test"), null, Void.class));
    }
  }

  @Test
  void testVoidReturnAcceptsEmptyObjectBody() throws IOException {
    final CloseableHttpClient mockClient = clientReturning(successResponse("{}"), null);
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(mockClient);
      final ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      assertNull(proxy.post(URI.create("http://localhost/test"), null, Void.class));
    }
  }

  @Test
  void testVoidReturnAcceptsMissingEntity() throws IOException {
    final ClassicHttpResponse response = mock(ClassicHttpResponse.class);
    org.mockito.Mockito.when(response.getCode()).thenReturn(200);
    // getEntity() unstubbed returns null, like a 204 with no body
    final CloseableHttpClient mockClient = clientReturning(response, null);
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(mockClient);
      final ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      assertNull(proxy.post(URI.create("http://localhost/test"), null, Void.class));
    }
  }

  @Test
  void testVoidReturnStillThrowsOnErrorStatus() throws IOException {
    final ClassicHttpResponse response = mock(ClassicHttpResponse.class);
    org.mockito.Mockito.when(response.getCode()).thenReturn(500);
    final CloseableHttpClient mockClient = clientReturning(response, null);
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(mockClient);
      final ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      assertThrows(DescopeException.class,
          () -> proxy.post(URI.create("http://localhost/test"), null, Void.class));
    }
  }

  @Test
  void testNonVoidReturnRejectsEmptyBody() throws IOException {
    final CloseableHttpClient mockClient = clientReturning(successResponse(""), null);
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(mockClient);
      final ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      // Non-Void return type, so an empty body must still fail
      assertThrows(DescopeException.class,
          () -> proxy.post(URI.create("http://localhost/test"), null, Map.class));
    }
  }

  @Test
  void testPutSendsBodyAndParsesResponse() throws Exception {
    final AtomicReference<ClassicHttpRequest> captured = new AtomicReference<>();
    final CloseableHttpClient mockClient = clientReturning(successResponse("{\"id\":\"r1\"}"), captured);
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(mockClient);
      final ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      final Map<?, ?> result = proxy.put(URI.create("http://localhost/v1/mgmt/test"),
          Collections.singletonMap("name", "n1"), Map.class);
      assertEquals("r1", result.get("id"));
    }
    assertEquals("PUT", captured.get().getMethod());
    assertEquals("{\"name\":\"n1\"}", EntityUtils.toString(captured.get().getEntity()));
  }

  @Test
  void testPutAcceptsEmptyBodyForVoid() throws IOException {
    final CloseableHttpClient mockClient = clientReturning(successResponse(""), null);
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(mockClient);
      final ApiProxyImpl proxy = new ApiProxyImpl((SdkInfo) null);
      assertNull(proxy.put(URI.create("http://localhost/test"), null, Void.class));
    }
  }

  // --- helpers ---

  @SuppressWarnings({"unchecked", "rawtypes"})
  private CloseableHttpClient clientReturning(ClassicHttpResponse response,
      AtomicReference<ClassicHttpRequest> captured) throws IOException {
    final CloseableHttpClient mockClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> {
      if (captured != null) {
        captured.set(inv.getArgument(0));
      }
      HttpClientResponseHandler handler = (HttpClientResponseHandler) inv.getArgument(1);
      return handler.handleResponse(response);
    }).when(mockClient).execute(any(ClassicHttpRequest.class), any(HttpClientResponseHandler.class));
    return mockClient;
  }

  private ClassicHttpResponse retryableResponse(int statusCode) {
    ClassicHttpResponse response = mock(ClassicHttpResponse.class);
    org.mockito.Mockito.when(response.getCode()).thenReturn(statusCode);
    return response;
  }

  private ClassicHttpResponse successResponse(String body) throws IOException {
    ClassicHttpResponse response = mock(ClassicHttpResponse.class);
    org.mockito.Mockito.when(response.getCode()).thenReturn(200);
    HttpEntity entity = mock(HttpEntity.class);
    org.mockito.Mockito.when(entity.getContent())
        .thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    org.mockito.Mockito.when(response.getEntity()).thenReturn(entity);
    return response;
  }

  private ClassicHttpResponse errorResponse(int statusCode, String body) throws IOException {
    ClassicHttpResponse response = mock(ClassicHttpResponse.class);
    org.mockito.Mockito.when(response.getCode()).thenReturn(statusCode);
    HttpEntity entity = mock(HttpEntity.class);
    org.mockito.Mockito.when(entity.getContent())
        .thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    org.mockito.Mockito.when(response.getEntity()).thenReturn(entity);
    return response;
  }
}
