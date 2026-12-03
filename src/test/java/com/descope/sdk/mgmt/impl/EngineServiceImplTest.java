package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.engine.Engine;
import com.descope.model.engine.EngineResponse;
import com.descope.model.engine.EngineSecretResponse;
import com.descope.model.engine.LoadAllEnginesResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.mgmt.EngineService;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class EngineServiceImplTest {

  private static final String PROJECT_ID = "P0000000000000000000000000000";
  private static final String MANAGEMENT_KEY = "some-management-key";
  private static final String BASE_URI = "https://api.descope.com";

  private final Engine mockEngine =
      Engine.builder().id("eid").name("ename").secret("esecret").createdTime(1700000000L).build();
  private EngineService engineService;
  private ApiProxy apiProxy;
  private final AtomicReference<String> authHeader = new AtomicReference<>();

  @BeforeEach
  void setUp() {
    Client client = Client.builder()
        .uri(BASE_URI)
        .projectId(PROJECT_ID)
        .managementKey(MANAGEMENT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    engineService = new EngineServiceImpl(client);
    apiProxy = mock(ApiProxy.class);
  }

  @SuppressWarnings("unchecked")
  private MockedStatic<ApiProxyBuilder> mockProxy() {
    MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class);
    mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenAnswer(inv -> {
      authHeader.set(((Supplier<String>) inv.getArgument(0)).get());
      return apiProxy;
    });
    return mocked;
  }

  private void assertEngine(Engine engine) {
    assertEquals("eid", engine.getId());
    assertEquals("ename", engine.getName());
    assertEquals("esecret", engine.getSecret());
    assertEquals(1700000000L, engine.getCreatedTime());
  }

  @Test
  void testValidation() {
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> engineService.createEngine(""));
      assertEquals("The name argument is invalid", thrown.getMessage());

      thrown = assertThrows(ServerCommonException.class, () -> engineService.updateEngine("", "n"));
      assertEquals("The id argument is invalid", thrown.getMessage());
      thrown = assertThrows(ServerCommonException.class, () -> engineService.updateEngine("eid", null));
      assertEquals("The name argument is invalid", thrown.getMessage());

      thrown = assertThrows(ServerCommonException.class, () -> engineService.deleteEngine(null));
      assertEquals("The id argument is invalid", thrown.getMessage());

      thrown = assertThrows(ServerCommonException.class, () -> engineService.loadEngine(""));
      assertEquals("The id argument is invalid", thrown.getMessage());

      thrown = assertThrows(ServerCommonException.class, () -> engineService.rotateEngineSecret(" "));
      assertEquals("The id argument is invalid", thrown.getMessage());
    }
    verifyNoInteractions(apiProxy);
  }

  @Test
  void testCreateEngine() {
    doReturn(new EngineResponse(mockEngine)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      assertEngine(engineService.createEngine("ename"));
    }
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, authHeader.get());
    verify(apiProxy).post(eq(URI.create(BASE_URI + "/v1/mgmt/engine/create")), eq(mapOf("name", "ename")),
        eq(EngineResponse.class));
  }

  @Test
  void testUpdateEngine() {
    doReturn(new EngineResponse(mockEngine)).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      assertEngine(engineService.updateEngine("eid", "ename"));
    }
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, authHeader.get());
    verify(apiProxy).post(eq(URI.create(BASE_URI + "/v1/mgmt/engine/update")),
        eq(mapOf("id", "eid", "name", "ename")), eq(EngineResponse.class));
  }

  @Test
  void testDeleteEngine() {
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      engineService.deleteEngine("eid");
    }
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, authHeader.get());
    verify(apiProxy).post(eq(URI.create(BASE_URI + "/v1/mgmt/engine/delete")), eq(mapOf("id", "eid")),
        eq(Void.class));
  }

  @Test
  void testLoadEngine() {
    doReturn(new EngineResponse(mockEngine)).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      assertEngine(engineService.loadEngine("eid"));
    }
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, authHeader.get());
    ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
    verify(apiProxy).get(uri.capture(), eq(EngineResponse.class));
    assertEquals("/v1/mgmt/engine/load", uri.getValue().getPath());
    assertEquals("id=eid", uri.getValue().getQuery());
  }

  @Test
  void testLoadEngineEmptyResponse() {
    doReturn(new EngineResponse()).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      assertNull(engineService.loadEngine("eid"));
    }
  }

  @Test
  void testRotateEngineSecret() {
    doReturn(new EngineSecretResponse("newsecret")).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      assertEquals("newsecret", engineService.rotateEngineSecret("eid"));
    }
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, authHeader.get());
    verify(apiProxy).post(eq(URI.create(BASE_URI + "/v1/mgmt/engine/rotate")), eq(mapOf("id", "eid")),
        eq(EngineSecretResponse.class));
  }

  @Test
  void testLoadAllEngines() {
    Engine e1 = Engine.builder().id("eng1").name("first").secret("").createdTime(1700000000L).build();
    Engine e2 = Engine.builder().id("eng2").name("second").createdTime(1700000001L).build();
    doReturn(new LoadAllEnginesResponse(Arrays.asList(e1, e2))).when(apiProxy).get(any(), any());
    List<Engine> engines;
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      engines = engineService.loadAllEngines();
    }
    assertEquals("Bearer " + PROJECT_ID + ":" + MANAGEMENT_KEY, authHeader.get());
    verify(apiProxy).get(eq(URI.create(BASE_URI + "/v1/mgmt/engines/load")), eq(LoadAllEnginesResponse.class));
    assertEquals(2, engines.size());
    assertEquals("eng1", engines.get(0).getId());
    assertEquals("first", engines.get(0).getName());
    assertEquals("", engines.get(0).getSecret());
    assertEquals(1700000000L, engines.get(0).getCreatedTime());
    assertEquals("eng2", engines.get(1).getId());
    assertEquals("second", engines.get(1).getName());
    assertEquals(1700000001L, engines.get(1).getCreatedTime());
  }

  @Test
  void testLoadAllEnginesEmptyResponse() {
    doReturn(new LoadAllEnginesResponse()).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      assertTrue(engineService.loadAllEngines().isEmpty());
    }
  }

  @Test
  void testLoadAllEnginesError() {
    doThrow(ServerCommonException.class).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mocked = mockProxy()) {
      assertThrows(ServerCommonException.class, () -> engineService.loadAllEngines());
    }
  }

  @Test
  void testLoadAllEnginesResponseParsing() throws Exception {
    ObjectMapper mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    LoadAllEnginesResponse res = mapper.readValue(
        "{\"engines\":[{\"id\":\"eng1\",\"name\":\"first\",\"secret\":\"\",\"createdTime\":1700000000,"
            + "\"extra\":1},{\"id\":\"eng2\"}],\"unknown\":null}",
        LoadAllEnginesResponse.class);
    assertEquals(2, res.getEngines().size());
    assertEquals("eng1", res.getEngines().get(0).getId());
    assertEquals("first", res.getEngines().get(0).getName());
    assertEquals(1700000000L, res.getEngines().get(0).getCreatedTime());
    assertEquals("eng2", res.getEngines().get(1).getId());
  }
}
