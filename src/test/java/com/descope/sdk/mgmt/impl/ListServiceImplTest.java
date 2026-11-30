package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.enums.ListType;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.list.DescopeList;
import com.descope.sdk.mgmt.ListService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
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

class ListServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String LIST_JSON = "{\"id\":\"l1\",\"name\":\"n\",\"description\":\"d\",\"type\":\"ips\","
      + "\"data\":[\"1.1.1.1\"],\"unknownField\":1}";

  private static ListService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getListService();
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

  private static void assertList(DescopeList l) {
    assertEquals("l1", l.getId());
    assertEquals("n", l.getName());
    assertEquals("d", l.getDescription());
    assertEquals(ListType.IPS, l.getType());
    assertEquals(Arrays.asList("1.1.1.1"), l.getData());
  }

  @Test
  void testCreateList() throws Exception {
    ListService service = service();
    assertInvalid("name", () -> service.createList("", null, null, null));
    AtomicReference<DescopeList> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"list\":" + LIST_JSON + "}",
        () -> res.set(service.createList("n", "d", ListType.IPS, Arrays.asList("1.1.1.1"))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list"));
    assertEquals(mapOf("name", "n", "description", "d", "type", "ips", "data", Arrays.asList("1.1.1.1")),
        requestBody(request));
    assertList(res.get());
    // unset fields are left out, json data is an object
    request = captureRequest("{}", () -> res.set(service.createList("n", null, null, null)));
    assertEquals(mapOf("name", "n"), requestBody(request));
    assertNull(res.get());
    request = captureRequest("{}", () -> service.createList("n", null, ListType.JSON, mapOf("k", "v")));
    assertEquals(mapOf("name", "n", "type", "json", "data", mapOf("k", "v")), requestBody(request));
  }

  @Test
  void testUpdateList() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.updateList(" ", "n", null, null, null));
    AtomicReference<DescopeList> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"list\":" + LIST_JSON + "}",
        () -> res.set(service.updateList("l1", "n", "d", ListType.TEXTS, Arrays.asList("a"))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/update"));
    assertEquals(mapOf("id", "l1", "name", "n", "description", "d", "type", "texts", "data", Arrays.asList("a")),
        requestBody(request));
    assertList(res.get());
    request = captureRequest("{}", () -> service.updateList("l1", null, null, null, null));
    assertEquals(mapOf("id", "l1"), requestBody(request));
  }

  @Test
  void testDeleteList() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.deleteList(null));
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteList("l1"));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/delete"));
    assertEquals(mapOf("id", "l1"), requestBody(request));
  }

  @Test
  void testLoadList() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.loadList(""));
    AtomicReference<DescopeList> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"list\":" + LIST_JSON + "}",
        () -> res.set(service.loadList("l1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/l1"));
    assertList(res.get());
    captureRequest("{}", () -> res.set(service.loadList("l1")));
    assertNull(res.get());
  }

  @Test
  void testLoadListByName() throws Exception {
    ListService service = service();
    assertInvalid("name", () -> service.loadListByName(null));
    AtomicReference<DescopeList> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"list\":" + LIST_JSON + "}",
        () -> res.set(service.loadListByName("Named List/1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/name/Named%20List%2F1"));
    assertList(res.get());
  }

  @Test
  void testLoadAllLists() throws Exception {
    ListService service = service();
    AtomicReference<List<DescopeList>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"lists\":[" + LIST_JSON + "]}",
        () -> res.set(service.loadAllLists()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/all"));
    assertEquals(1, res.get().size());
    assertList(res.get().get(0));
    captureRequest("{}", () -> res.set(service.loadAllLists()));
    assertTrue(res.get().isEmpty());
  }

  @Test
  void testImportLists() throws Exception {
    ListService service = service();
    assertInvalid("lists", () -> service.importLists(Collections.singletonList(null)));
    assertInvalid("name", () -> service.importLists(Collections.singletonList(DescopeList.builder().build())));
    ClassicHttpRequest request = captureRequest("{}", () -> service.importLists(Collections.singletonList(
        DescopeList.builder().id("l1").name("n").description("d").type(ListType.IPS)
            .data(Arrays.asList("1.1.1.1")).build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/import"));
    assertEquals(mapOf("lists", Collections.singletonList(mapOf("id", "l1", "name", "n", "description", "d",
        "type", "ips", "data", Arrays.asList("1.1.1.1")))), requestBody(request));
    // unset fields are left out
    request = captureRequest("{}", () -> service.importLists(Collections.singletonList(
        DescopeList.builder().name("n").build())));
    assertEquals(mapOf("lists", Collections.singletonList(mapOf("name", "n"))), requestBody(request));
  }

  @Test
  void testAddRemoveIps() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.addIps("", Arrays.asList("1.1.1.1")));
    assertInvalid("ips", () -> service.addIps("l1", null));
    assertInvalid("ips", () -> service.removeIps("l1", Collections.emptyList()));
    assertInvalid("id", () -> service.removeIps(null, Arrays.asList("1.1.1.1")));
    ClassicHttpRequest request = captureRequest("{}", () -> service.addIps("l1", Arrays.asList("1.1.1.1")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/ip/add"));
    assertEquals(mapOf("id", "l1", "ips", Arrays.asList("1.1.1.1")), requestBody(request));
    request = captureRequest("{}", () -> service.removeIps("l1", Arrays.asList("1.1.1.1")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/ip/remove"));
    assertEquals(mapOf("id", "l1", "ips", Arrays.asList("1.1.1.1")), requestBody(request));
  }

  @Test
  void testCheckIp() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.checkIp("", "1.1.1.1"));
    assertInvalid("ip", () -> service.checkIp("l1", ""));
    AtomicBoolean res = new AtomicBoolean();
    ClassicHttpRequest request = captureRequest("{\"exists\":true}",
        () -> res.set(service.checkIp("l1", "1.1.1.1")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/ip/check"));
    assertEquals(mapOf("id", "l1", "ip", "1.1.1.1"), requestBody(request));
    assertTrue(res.get());
    captureRequest("{}", () -> res.set(service.checkIp("l1", "1.1.1.1")));
    assertFalse(res.get());
  }

  @Test
  void testAddRemoveTexts() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.addTexts("", Arrays.asList("a")));
    assertInvalid("texts", () -> service.addTexts("l1", Collections.emptyList()));
    assertInvalid("texts", () -> service.removeTexts("l1", null));
    assertInvalid("id", () -> service.removeTexts(" ", Arrays.asList("a")));
    ClassicHttpRequest request = captureRequest("{}", () -> service.addTexts("l1", Arrays.asList("a")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/text/add"));
    assertEquals(mapOf("id", "l1", "texts", Arrays.asList("a")), requestBody(request));
    request = captureRequest("{}", () -> service.removeTexts("l1", Arrays.asList("a")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/text/remove"));
    assertEquals(mapOf("id", "l1", "texts", Arrays.asList("a")), requestBody(request));
  }

  @Test
  void testCheckText() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.checkText(null, "a"));
    AtomicBoolean res = new AtomicBoolean();
    ClassicHttpRequest request = captureRequest("{\"exists\":true}", () -> res.set(service.checkText("l1", "a")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/text/check"));
    assertEquals(mapOf("id", "l1", "text", "a"), requestBody(request));
    assertTrue(res.get());
    captureRequest("{\"exists\":false}", () -> res.set(service.checkText("l1", "a")));
    assertFalse(res.get());
  }

  @Test
  void testCheckTexts() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.checkTexts("", Arrays.asList("a"), true));
    AtomicBoolean res = new AtomicBoolean();
    ClassicHttpRequest request = captureRequest("{\"exists\":true}",
        () -> res.set(service.checkTexts("l1", Arrays.asList("a", "b"), true)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/text/check"));
    assertEquals(mapOf("id", "l1", "texts", Arrays.asList("a", "b"), "matchAll", true), requestBody(request));
    assertTrue(res.get());
    // unset matchAll is left out
    request = captureRequest("{}", () -> res.set(service.checkTexts("l1", Arrays.asList("a"), null)));
    assertEquals(mapOf("id", "l1", "texts", Arrays.asList("a")), requestBody(request));
    assertFalse(res.get());
  }

  @Test
  void testClearList() throws Exception {
    ListService service = service();
    assertInvalid("id", () -> service.clearList(""));
    ClassicHttpRequest request = captureRequest("{}", () -> service.clearList("l1"));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/list/clear"));
    assertEquals(mapOf("id", "l1"), requestBody(request));
  }

  @Test
  void testUnknownTypePassesThrough() throws Exception {
    AtomicReference<DescopeList> res = new AtomicReference<>();
    captureRequest("{\"list\":{\"name\":\"n\",\"type\":\"regex\"}}", () -> res.set(service().loadList("l1")));
    assertEquals("regex", res.get().getType().getValue());
    captureRequest("{\"list\":{\"name\":\"n\",\"type\":\"\",\"data\":null}}", () -> res.set(service().loadList("l1")));
    assertNull(res.get().getType());
    assertNull(res.get().getData());
  }
}
