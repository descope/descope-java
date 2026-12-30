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

import com.descope.enums.DescoperRole;
import com.descope.enums.DescoperStatus;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.descoper.Descoper;
import com.descope.model.descoper.DescoperAttributes;
import com.descope.model.descoper.DescoperCreate;
import com.descope.model.descoper.DescoperCustomProjectRole;
import com.descope.model.descoper.DescoperCustomRoles;
import com.descope.model.descoper.DescoperCustomTagRole;
import com.descope.model.descoper.DescoperProjectRole;
import com.descope.model.descoper.DescoperRBAC;
import com.descope.model.descoper.DescoperTagRole;
import com.descope.model.descoper.DescopersResponse;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.DescoperService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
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

class DescoperServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String DESCOPER_JSON = "{\"id\":\"d1\",\"attributes\":{\"displayName\":\"n\","
      + "\"email\":\"e@example.com\",\"phone\":\"+1555\"},\"rbac\":{\"isCompanyAdmin\":true,"
      + "\"tags\":[{\"tags\":[\"t1\"],\"role\":\"admin\"}],"
      + "\"projects\":[{\"projectIds\":[\"p1\"],\"role\":\"developer\"}],"
      + "\"customRoles\":{\"projects\":[{\"role\":\"It Support\",\"projectIds\":[\"p2\"]}],"
      + "\"tags\":[{\"role\":\"Billing\",\"tags\":[\"t2\"]}]}},"
      + "\"status\":\"invited\",\"loginIDs\":[\"e@example.com\"],\"unknownField\":1}";

  private static DescoperService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getDescoperService();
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

  private static void assertDescoper(Descoper d) {
    assertEquals("d1", d.getId());
    assertEquals("n", d.getAttributes().getDisplayName());
    assertEquals("e@example.com", d.getAttributes().getEmail());
    assertEquals("+1555", d.getAttributes().getPhone());
    assertEquals(true, d.getRbac().getIsCompanyAdmin());
    assertEquals(Arrays.asList("t1"), d.getRbac().getTags().get(0).getTags());
    assertEquals(DescoperRole.ADMIN, d.getRbac().getTags().get(0).getRole());
    assertEquals(Arrays.asList("p1"), d.getRbac().getProjects().get(0).getProjectIds());
    assertEquals(DescoperRole.DEVELOPER, d.getRbac().getProjects().get(0).getRole());
    assertEquals(customRoles(), d.getRbac().getCustomRoles());
    assertEquals(DescoperStatus.INVITED, d.getStatus());
    assertEquals(Arrays.asList("e@example.com"), d.getLoginIds());
  }

  private static DescoperRBAC rbac() {
    return DescoperRBAC.builder()
        .isCompanyAdmin(false)
        .tags(Collections.singletonList(
            DescoperTagRole.builder().tags(Arrays.asList("t1")).role(DescoperRole.ADMIN).build()))
        .projects(Collections.singletonList(
            DescoperProjectRole.builder().projectIds(Arrays.asList("p1")).role(DescoperRole.SUPPORT).build()))
        .build();
  }

  private static Map<String, Object> rbacJson() {
    return mapOf("isCompanyAdmin", false,
        "tags", Collections.singletonList(mapOf("tags", Arrays.asList("t1"), "role", "admin")),
        "projects", Collections.singletonList(mapOf("projectIds", Arrays.asList("p1"), "role", "support")));
  }

  private static DescoperCustomRoles customRoles() {
    return DescoperCustomRoles.builder()
        .projects(Collections.singletonList(
            DescoperCustomProjectRole.builder().role("It Support").projectIds(Arrays.asList("p2")).build()))
        .tags(Collections.singletonList(
            DescoperCustomTagRole.builder().role("Billing").tags(Arrays.asList("t2")).build()))
        .build();
  }

  private static Map<String, Object> customRolesJson() {
    return mapOf(
        "projects", Collections.singletonList(mapOf("role", "It Support", "projectIds", Arrays.asList("p2"))),
        "tags", Collections.singletonList(mapOf("role", "Billing", "tags", Arrays.asList("t2"))));
  }

  private static void assertInvalidCustomRoles(String name, DescoperCustomRoles customRoles) {
    DescoperService service = service();
    DescoperRBAC rbac = DescoperRBAC.builder().customRoles(customRoles).build();
    assertInvalid(name, () -> service.createDescopers(Collections.singletonList(
        DescoperCreate.builder().loginId("e@example.com").rbac(rbac).build())));
    assertInvalid(name, () -> service.updateDescoper("d1", null, rbac));
  }

  @Test
  void testCustomRolesValidation() {
    assertInvalidCustomRoles("role", DescoperCustomRoles.builder().projects(Collections.singletonList(
        DescoperCustomProjectRole.builder().projectIds(Arrays.asList("p2")).build())).build());
    assertInvalidCustomRoles("projectIds", DescoperCustomRoles.builder().projects(Collections.singletonList(
        DescoperCustomProjectRole.builder().role("It Support").build())).build());
    assertInvalidCustomRoles("role", DescoperCustomRoles.builder().tags(Collections.singletonList(
        DescoperCustomTagRole.builder().tags(Arrays.asList("t2")).build())).build());
    assertInvalidCustomRoles("tags", DescoperCustomRoles.builder().tags(Collections.singletonList(
        DescoperCustomTagRole.builder().role("Billing").tags(Collections.emptyList()).build())).build());
  }

  @Test
  void testCreateDescopersCustomRoles() throws Exception {
    DescoperService service = service();
    AtomicReference<DescopersResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"descopers\":[" + DESCOPER_JSON + "],\"total\":1}",
        () -> res.set(service.createDescopers(Collections.singletonList(DescoperCreate.builder()
            .loginId("e@example.com")
            .rbac(DescoperRBAC.builder().customRoles(customRoles()).build())
            .build()))));
    assertEquals(mapOf("descopers", Collections.singletonList(mapOf(
        "loginId", "e@example.com", "rbac", mapOf("customRoles", customRolesJson())))), requestBody(request));
    assertDescoper(res.get().getDescopers().get(0));
  }

  @Test
  void testUpdateDescoperCustomRoles() throws Exception {
    DescoperService service = service();
    ClassicHttpRequest request = captureRequest("{\"descoper\":" + DESCOPER_JSON + "}",
        () -> service.updateDescoper("d1", null, DescoperRBAC.builder().customRoles(customRoles()).build()));
    assertEquals(mapOf("id", "d1", "rbac", mapOf("customRoles", customRolesJson())), requestBody(request));
    // {} removes all assignments, so it must be sent
    request = captureRequest("{\"descoper\":" + DESCOPER_JSON + "}",
        () -> service.updateDescoper("d1", null,
            DescoperRBAC.builder().customRoles(new DescoperCustomRoles()).build()));
    assertEquals(mapOf("id", "d1", "rbac", mapOf("customRoles", Collections.emptyMap())), requestBody(request));
  }

  @Test
  void testUpdateLoadedDescoper() throws Exception {
    DescoperService service = service();
    AtomicReference<Descoper> loaded = new AtomicReference<>();
    captureRequest("{\"descoper\":" + DESCOPER_JSON + "}", () -> loaded.set(service.loadDescoper("d1")));
    Descoper d = loaded.get();
    d.getAttributes().setDisplayName("New Name");
    d.getRbac().setCustomRoles(new DescoperCustomRoles());
    ClassicHttpRequest request = captureRequest("{\"descoper\":" + DESCOPER_JSON + "}",
        () -> service.updateDescoper("d1", d.getAttributes(), d.getRbac()));
    // the loaded values are sent back, since the server clears the ones left out
    assertEquals(mapOf("id", "d1",
        "attributes", mapOf("displayName", "New Name", "email", "e@example.com", "phone", "+1555"),
        "rbac", mapOf("isCompanyAdmin", true,
            "tags", Collections.singletonList(mapOf("tags", Arrays.asList("t1"), "role", "admin")),
            "projects", Collections.singletonList(mapOf("projectIds", Arrays.asList("p1"), "role", "developer")),
            "customRoles", Collections.emptyMap())), requestBody(request));
  }

  @Test
  void testNullCustomRolesInResponse() throws Exception {
    AtomicReference<Descoper> res = new AtomicReference<>();
    captureRequest("{\"descoper\":{\"rbac\":{\"customRoles\":null}}}",
        () -> res.set(service().loadDescoper("d1")));
    assertNull(res.get().getRbac().getCustomRoles());
  }

  @Test
  void testCreateDescopers() throws Exception {
    DescoperService service = service();
    assertInvalid("descopers", () -> service.createDescopers(null));
    assertInvalid("descopers", () -> service.createDescopers(Collections.emptyList()));
    assertInvalid("loginId", () -> service.createDescopers(Collections.singletonList(
        DescoperCreate.builder().rbac(rbac()).build())));
    assertInvalid("rbac", () -> service.createDescopers(Collections.singletonList(
        DescoperCreate.builder().loginId("e@example.com").build())));
    assertInvalid("role", () -> service.createDescopers(Collections.singletonList(
        DescoperCreate.builder().loginId("e@example.com").rbac(DescoperRBAC.builder()
            .tags(Collections.singletonList(DescoperTagRole.builder().build())).build()).build())));
    assertInvalid("role", () -> service.createDescopers(Collections.singletonList(
        DescoperCreate.builder().loginId("e@example.com").rbac(DescoperRBAC.builder()
            .projects(Collections.singletonList(DescoperProjectRole.builder().build())).build()).build())));

    AtomicReference<DescopersResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"descopers\":[" + DESCOPER_JSON + "],\"total\":1}",
        () -> res.set(service.createDescopers(Collections.singletonList(DescoperCreate.builder()
            .loginId("e@example.com")
            .attributes(DescoperAttributes.builder().displayName("n").email("e@example.com").phone("+1555").build())
            .sendInvite(true)
            .rbac(rbac())
            .build()))));
    assertEquals("PUT", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/descoper"));
    assertEquals(mapOf("descopers", Collections.singletonList(mapOf(
        "loginId", "e@example.com",
        "attributes", mapOf("displayName", "n", "email", "e@example.com", "phone", "+1555"),
        "sendInvite", true,
        "rbac", rbacJson()))), requestBody(request));
    assertEquals(1, res.get().getTotal());
    assertDescoper(res.get().getDescopers().get(0));
  }

  @Test
  void testLoadDescoper() throws Exception {
    DescoperService service = service();
    assertInvalid("id", () -> service.loadDescoper(""));
    AtomicReference<Descoper> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"descoper\":" + DESCOPER_JSON + "}",
        () -> res.set(service.loadDescoper("d1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/descoper?id=d1"));
    assertDescoper(res.get());
    captureRequest("{}", () -> res.set(service.loadDescoper("d1")));
    assertNull(res.get());
  }

  @Test
  void testUpdateDescoper() throws Exception {
    DescoperService service = service();
    assertInvalid("id", () -> service.updateDescoper(" ", null, null));
    assertInvalid("role", () -> service.updateDescoper("d1", null, DescoperRBAC.builder()
        .tags(Collections.singletonList(DescoperTagRole.builder().build())).build()));
    AtomicReference<Descoper> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"descoper\":" + DESCOPER_JSON + "}",
        () -> res.set(service.updateDescoper("d1", DescoperAttributes.builder().displayName("n").build(), rbac())));
    assertEquals("PATCH", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/descoper"));
    assertEquals(mapOf("id", "d1", "attributes", mapOf("displayName", "n"), "rbac", rbacJson()),
        requestBody(request));
    assertDescoper(res.get());
    // unset attributes and rbac are left out
    request = captureRequest("{\"descoper\":" + DESCOPER_JSON + "}",
        () -> res.set(service.updateDescoper("d1", null, null)));
    assertEquals(mapOf("id", "d1"), requestBody(request));
  }

  @Test
  void testDeleteDescoper() throws Exception {
    DescoperService service = service();
    assertInvalid("id", () -> service.deleteDescoper(null));
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteDescoper("d1"));
    assertEquals("DELETE", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/descoper?id=d1"));
  }

  @Test
  void testListDescopers() throws Exception {
    DescoperService service = service();
    AtomicReference<DescopersResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"descopers\":[" + DESCOPER_JSON + "],\"total\":1}",
        () -> res.set(service.listDescopers()));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/descoper/list"));
    assertEquals(Collections.emptyMap(), requestBody(request));
    assertEquals(1, res.get().getTotal());
    assertDescoper(res.get().getDescopers().get(0));
  }

  @Test
  void testUnknownStatusPassesThrough() throws Exception {
    AtomicReference<Descoper> res = new AtomicReference<>();
    captureRequest("{\"descoper\":{\"status\":\"suspended\",\"rbac\":{\"tags\":[{\"role\":\"owner\"}]}}}",
        () -> res.set(service().loadDescoper("d1")));
    assertEquals("suspended", res.get().getStatus().getValue());
    assertEquals("owner", res.get().getRbac().getTags().get(0).getRole().getValue());
  }
}
