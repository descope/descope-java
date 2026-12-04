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

import com.descope.enums.SessionTimeUnit;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.resource.DynamicRegistrationTemplate;
import com.descope.model.resource.DynamicRegistrationTemplateCreate;
import com.descope.model.resource.DynamicRegistrationTemplatesResponse;
import com.descope.model.resource.ThirdPartyApplicationSessionSettings;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.ResourceService;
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

class ResourceServiceImplTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String SESSION_SETTINGS_JSON = "{\"enabled\":true,\"refreshTokenExpiration\":30,"
      + "\"refreshTokenExpirationUnit\":\"days\",\"sessionTokenExpiration\":10,"
      + "\"sessionTokenExpirationUnit\":\"minutes\",\"userTemplateId\":\"ut1\",\"keyTemplateId\":\"kt1\","
      + "\"keySessionTokenExpiration\":5,\"keySessionTokenExpirationUnit\":\"hours\",\"enableInactivity\":true,"
      + "\"inactivityTime\":2,\"inactivityTimeUnit\":\"weeks\"}";

  // version is a quoted int64 and createdTime a plain number: both must parse
  private static final String TEMPLATE_JSON = "{\"id\":\"t1\",\"version\":\"3\",\"name\":\"n\","
      + "\"description\":\"d\",\"loginPageURL\":\"https://example.com/login\","
      + "\"sessionSettings\":" + SESSION_SETTINGS_JSON + ",\"skipConsentScreen\":true,"
      + "\"forceAddAllAuthorizationInfo\":true,\"tags\":[\"tag1\"],\"createdTime\":1700000000,"
      + "\"modifiedTime\":\"1700000001\",\"fallbackClientLogo\":\"https://example.com/logo.png\",\"unknownField\":1}";

  private static ResourceService service() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getResourceService();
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

  private static ThirdPartyApplicationSessionSettings sessionSettings() {
    return ThirdPartyApplicationSessionSettings.builder()
        .enabled(true)
        .refreshTokenExpiration(30)
        .refreshTokenExpirationUnit(SessionTimeUnit.DAYS)
        .sessionTokenExpiration(10)
        .sessionTokenExpirationUnit(SessionTimeUnit.MINUTES)
        .userTemplateId("ut1")
        .keyTemplateId("kt1")
        .keySessionTokenExpiration(5)
        .keySessionTokenExpirationUnit(SessionTimeUnit.HOURS)
        .enableInactivity(true)
        .inactivityTime(2)
        .inactivityTimeUnit(SessionTimeUnit.WEEKS)
        .build();
  }

  private static Map<String, Object> sessionSettingsJson() throws IOException {
    return new ObjectMapper().readValue(SESSION_SETTINGS_JSON, HashMap.class);
  }

  private static void assertTemplate(DynamicRegistrationTemplate t) {
    assertEquals("t1", t.getId());
    assertEquals(3L, t.getVersion());
    assertEquals("n", t.getName());
    assertEquals("d", t.getDescription());
    assertEquals("https://example.com/login", t.getLoginPageURL());
    assertEquals(sessionSettings(), t.getSessionSettings());
    assertEquals(true, t.getSkipConsentScreen());
    assertEquals(true, t.getForceAddAllAuthorizationInfo());
    assertEquals(Arrays.asList("tag1"), t.getTags());
    assertEquals(1700000000L, t.getCreatedTime());
    assertEquals(1700000001L, t.getModifiedTime());
    assertEquals("https://example.com/logo.png", t.getFallbackClientLogo());
  }

  @Test
  void testCreateDynamicRegistrationTemplate() throws Exception {
    ResourceService service = service();
    assertInvalid("template", () -> service.createDynamicRegistrationTemplate(null));
    assertInvalid("template.name", () -> service.createDynamicRegistrationTemplate(
        DynamicRegistrationTemplateCreate.builder().build()));

    AtomicReference<DynamicRegistrationTemplate> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"template\":" + TEMPLATE_JSON + "}",
        () -> res.set(service.createDynamicRegistrationTemplate(DynamicRegistrationTemplateCreate.builder()
            .name("n")
            .description("d")
            .loginPageURL("https://example.com/login")
            .sessionSettings(sessionSettings())
            .skipConsentScreen(true)
            .forceAddAllAuthorizationInfo(true)
            .tags(Arrays.asList("tag1"))
            .fallbackClientLogo("https://example.com/logo.png")
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/resource/dynamic-registration-template/create"));
    Map<String, Object> expected = new HashMap<>(mapOf("name", "n", "description", "d",
        "loginPageURL", "https://example.com/login", "sessionSettings", sessionSettingsJson(),
        "skipConsentScreen", true, "forceAddAllAuthorizationInfo", true));
    expected.put("tags", Arrays.asList("tag1"));
    expected.put("fallbackClientLogo", "https://example.com/logo.png");
    assertEquals(expected, requestBody(request));
    assertTemplate(res.get());

    // unset fields are left out
    request = captureRequest("{\"template\":" + TEMPLATE_JSON + "}",
        () -> service.createDynamicRegistrationTemplate(DynamicRegistrationTemplateCreate.builder().name("n").build()));
    assertEquals(mapOf("name", "n"), requestBody(request));
  }

  @Test
  void testUpdateDynamicRegistrationTemplate() throws Exception {
    ResourceService service = service();
    assertInvalid("template", () -> service.updateDynamicRegistrationTemplate(null));
    assertInvalid("template.id", () -> service.updateDynamicRegistrationTemplate(
        DynamicRegistrationTemplate.builder().name("n").build()));
    assertInvalid("template.name", () -> service.updateDynamicRegistrationTemplate(
        DynamicRegistrationTemplate.builder().id("t1").build()));

    AtomicReference<DynamicRegistrationTemplate> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"template\":" + TEMPLATE_JSON + "}",
        () -> res.set(service.updateDynamicRegistrationTemplate(DynamicRegistrationTemplate.builder()
            .id("t1")
            .version(3L)
            .name("n")
            .tags(Arrays.asList("tag1"))
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/resource/dynamic-registration-template/update"));
    assertEquals(mapOf("template", mapOf("id", "t1", "version", "3", "name", "n", "tags", Arrays.asList("tag1"))),
        requestBody(request));
    assertTemplate(res.get());
  }

  @Test
  void testLoadDynamicRegistrationTemplate() throws Exception {
    ResourceService service = service();
    assertInvalid("id", () -> service.loadDynamicRegistrationTemplate(""));
    AtomicReference<DynamicRegistrationTemplate> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"template\":" + TEMPLATE_JSON + "}",
        () -> res.set(service.loadDynamicRegistrationTemplate("t1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/resource/dynamic-registration-template/load?id=t1"));
    assertTemplate(res.get());
    captureRequest("{}", () -> res.set(service.loadDynamicRegistrationTemplate("t1")));
    assertNull(res.get());
  }

  @Test
  void testLoadAllDynamicRegistrationTemplates() throws Exception {
    ResourceService service = service();
    AtomicReference<DynamicRegistrationTemplatesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"templates\":[" + TEMPLATE_JSON + "],\"total\":1}",
        () -> res.set(service.loadAllDynamicRegistrationTemplates()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/resource/dynamic-registration-templates/load"));
    assertEquals(1, res.get().getTotal());
    assertTemplate(res.get().getTemplates().get(0));
  }

  @Test
  void testDeleteDynamicRegistrationTemplate() throws Exception {
    ResourceService service = service();
    assertInvalid("id", () -> service.deleteDynamicRegistrationTemplate(null));
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteDynamicRegistrationTemplate("t1"));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/resource/dynamic-registration-template/delete"));
    assertEquals(mapOf("id", "t1"), requestBody(request));
  }

  @Test
  void testDeleteDynamicRegistrationTemplates() throws Exception {
    ResourceService service = service();
    assertInvalid("ids", () -> service.deleteDynamicRegistrationTemplates(null));
    assertInvalid("ids", () -> service.deleteDynamicRegistrationTemplates(Collections.emptyList()));
    ClassicHttpRequest request = captureRequest("{}",
        () -> service.deleteDynamicRegistrationTemplates(Arrays.asList("t1", "t2")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/resource/dynamic-registration-templates/delete"));
    assertEquals(mapOf("ids", Arrays.asList("t1", "t2")), requestBody(request));
  }

  @Test
  void testUnknownTimeUnitPassesThrough() throws Exception {
    AtomicReference<DynamicRegistrationTemplate> res = new AtomicReference<>();
    captureRequest("{\"template\":{\"id\":\"t1\",\"sessionSettings\":{\"inactivityTimeUnit\":\"months\","
        + "\"sessionTokenExpirationUnit\":\"\"}}}",
        () -> res.set(service().loadDynamicRegistrationTemplate("t1")));
    assertEquals("months", res.get().getSessionSettings().getInactivityTimeUnit().getValue());
    assertNull(res.get().getSessionSettings().getSessionTokenExpirationUnit());
  }
}
