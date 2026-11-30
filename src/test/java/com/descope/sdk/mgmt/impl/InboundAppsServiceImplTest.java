package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.enums.InboundAppCibaNotificationMethod;
import com.descope.enums.InboundAppClientAssertionKeySource;
import com.descope.enums.InboundAppClientAuthMethod;
import com.descope.enums.InboundAppClientType;
import com.descope.enums.InboundAppDefaultAudience;
import com.descope.enums.InboundAppIssuerSignAlgorithm;
import com.descope.enums.InboundAppNoScopeBehavior;
import com.descope.enums.InboundAppTimeUnit;
import com.descope.enums.InboundAppTokenTarget;
import com.descope.enums.InboundAppWorkloadFederationType;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.inbound.InboundApp;
import com.descope.model.inbound.InboundAppCibaSettings;
import com.descope.model.inbound.InboundAppClientAssertion;
import com.descope.model.inbound.InboundAppConsent;
import com.descope.model.inbound.InboundAppConsentCreateRequest;
import com.descope.model.inbound.InboundAppConsentDeleteOptions;
import com.descope.model.inbound.InboundAppConsentSearchOptions;
import com.descope.model.inbound.InboundAppConsentSearchResponse;
import com.descope.model.inbound.InboundAppCreateResponse;
import com.descope.model.inbound.InboundAppIssuerSettings;
import com.descope.model.inbound.InboundAppJarSettings;
import com.descope.model.inbound.InboundAppLoadAllOptions;
import com.descope.model.inbound.InboundAppMtlsCredential;
import com.descope.model.inbound.InboundAppRequest;
import com.descope.model.inbound.InboundAppScope;
import com.descope.model.inbound.InboundAppScopeClaimMapping;
import com.descope.model.inbound.InboundAppSecret;
import com.descope.model.inbound.InboundAppSecretAddResponse;
import com.descope.model.inbound.InboundAppSecretMeta;
import com.descope.model.inbound.InboundAppSessionSettings;
import com.descope.model.inbound.InboundAppTenantConsentDeleteOptions;
import com.descope.model.inbound.InboundAppWorkloadClientAssertion;
import com.descope.model.inbound.LoadAllApplicationsResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.InboundAppsService;
import com.descope.utils.UriUtils;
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
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class InboundAppsServiceImplTest {

  private final InboundApp mockInboundApp = InboundApp.builder().id("someId").build();
  private final InboundAppSecret mockSecret = InboundAppSecret.builder().secret("secret").build();
  private final InboundAppConsentSearchResponse mockSearchConsentResponse = InboundAppConsentSearchResponse.builder()
      .total(1).consents(new InboundAppConsent[] { InboundAppConsent.builder().build() }).build();
  private InboundAppsService inboundAppsService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.inboundAppsService = ManagementServiceBuilder.buildServices(client).getInboundAppsService();
  }

  @Test
  void testMethodsForMissingRequestParts() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> inboundAppsService.createApplication(null));
    assertNotNull(thrown);
    assertEquals("The request argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> inboundAppsService.createApplication(InboundAppRequest.builder().build()));
    assertNotNull(thrown);
    assertEquals("The request.name argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.updateApplication(null));
    assertNotNull(thrown);
    assertEquals("The request argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> inboundAppsService.updateApplication(InboundAppRequest.builder().build()));
    assertNotNull(thrown);
    assertEquals("The request.id argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> inboundAppsService.updateApplication(InboundAppRequest.builder().id("a").build()));
    assertNotNull(thrown);
    assertEquals("The request.name argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.patchApplication(null));
    assertNotNull(thrown);
    assertEquals("The request argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> inboundAppsService.patchApplication(InboundAppRequest.builder().build()));
    assertNotNull(thrown);
    assertEquals("The request.id argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.deleteApplication(""));
    assertNotNull(thrown);
    assertEquals("The id argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.loadApplication(""));
    assertNotNull(thrown);
    assertEquals("The id argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.loadApplicationByClientId(""));
    assertNotNull(thrown);
    assertEquals("The id argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.getApplicationSecret(""));
    assertNotNull(thrown);
    assertEquals("The id argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.rotateApplicationSecret(""));
    assertNotNull(thrown);
    assertEquals("The id argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.deleteConsents(null));
    assertNotNull(thrown);
    assertEquals("The options argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.deleteTenantConsents(null));
    assertNotNull(thrown);
    assertEquals("The options argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> inboundAppsService.searchConsents(null));
    assertNotNull(thrown);
    assertEquals("The options argument is invalid", thrown.getMessage());
  }

  @Test
  void testCreateApplicationSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(InboundAppCreateResponse.builder().id(mockInboundApp.getId()).build()).when(apiProxy).post(any(), any(),
        any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      InboundAppCreateResponse app = inboundAppsService
          .createApplication(InboundAppRequest.builder().name("n1").id("i1").build());
      assertNotNull(app);
      assertEquals("someId", app.getId());
    }
  }

  @Test
  void testUpdateApplicationSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      inboundAppsService.updateApplication(InboundAppRequest.builder().id("a").name("n1").build());
    }
  }

  @Test
  void testPatchApplicationSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      inboundAppsService.patchApplication(InboundAppRequest.builder().id("a").build());
    }
  }

  @Test
  void testDeleteApplicationSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      inboundAppsService.deleteApplication("a");
    }
  }

  @Test
  void testLoadApplicationSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockInboundApp).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      InboundApp app = inboundAppsService.loadApplication("a");
      assertNotNull(app);
      assertEquals("someId", app.getId());
    }
  }

  @Test
  void testLoadApplicationByClientSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockInboundApp).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      InboundApp app = inboundAppsService.loadApplicationByClientId("a");
      assertNotNull(app);
      assertEquals("someId", app.getId());
    }
  }

  @Test
  void testGetApplicationSecretSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockSecret).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String secret = inboundAppsService.getApplicationSecret("a");
      assertEquals("secret", secret);
    }
  }

  @Test
  void testRotateApplicationSecretSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockSecret).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String secret = inboundAppsService.rotateApplicationSecret("a");
      assertEquals("secret", secret);
    }
  }

  @Test
  void testLoadAllApplicationsSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(LoadAllApplicationsResponse.builder().apps(new InboundApp[] { mockInboundApp }).build()).when(apiProxy)
        .get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      InboundApp[] apps = inboundAppsService.loadAllApplications();
      assertEquals(1, apps.length);
    }
  }

  @Test
  void testDeleteConsentsSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      inboundAppsService.deleteConsents(InboundAppConsentDeleteOptions.builder().build());
    }
  }

  @Test
  void testDeleteTenantConsentsSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      inboundAppsService.deleteTenantConsents(InboundAppTenantConsentDeleteOptions.builder().build());
    }
  }

  @Test
  void testSearchConsentsSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockSearchConsentResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      InboundAppConsentSearchResponse res = inboundAppsService
          .searchConsents(InboundAppConsentSearchOptions.builder().build());
      assertEquals(1, res.getTotal());
      assertEquals(1, res.getConsents().length);
    }
  }

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private InboundAppsService mgmtKeyService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getInboundAppsService();
  }

  // Runs the call against a mocked HTTP client and returns the request it sent.
  @SuppressWarnings({"unchecked", "rawtypes"})
  private ClassicHttpRequest captureRequest(String responseBody, Runnable call) throws IOException {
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

  private static Map<String, List<String>> query(ClassicHttpRequest request) throws Exception {
    return UriUtils.splitQuery(request.getUri().toURL());
  }

  private static void assertInvalid(String name, Executable call) {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, call);
    assertEquals("The " + name + " argument is invalid", thrown.getMessage());
  }

  private static final String SECRET_META_JSON =
      "{\"id\":\"s1\",\"name\":\"sn\",\"status\":\"active\",\"expireTime\":10,\"createdTime\":5}";

  private static final String FULL_APP_JSON = "{\"id\":\"aid\",\"name\":\"n\",\"description\":\"d\","
      + "\"clientId\":\"cid\",\"logo\":\"l\",\"loginPageUrl\":\"lp\",\"approvedCallbackUrls\":[\"cb\"],"
      + "\"permissionsScopes\":[{\"name\":\"ps\"}],\"attributesScopes\":[{\"name\":\"as\"}],"
      + "\"dynamic\":true,\"status\":\"active\",\"logoUrl\":\"lu\","
      + "\"jwtBearerSettings\":{\"issuers\":{\"iss\":{\"jwksUri\":\"ju\",\"signAlgorithm\":\"ES256\","
      + "\"userInfoUri\":\"ui\",\"externalIdFieldName\":\"sub\",\"jitDisabled\":true,"
      + "\"attributeMapping\":{\"email\":\"em\",\"customAttributes\":{\"a\":\"b\"}}}},"
      + "\"jwtBearerGrantTypeAudienceToUse\":\"ga\",\"jwtBearerGrantTypeScopeToUse\":\"gs\","
      + "\"jwtBearerGrantTypeCustomClaimsToUse\":\"gc\"},"
      + "\"sessionSettings\":{\"enabled\":true,\"refreshTokenExpiration\":1,\"refreshTokenExpirationUnit\":\"days\","
      + "\"sessionTokenExpiration\":2,\"sessionTokenExpirationUnit\":\"minutes\",\"userTemplateId\":\"ut\","
      + "\"keyTemplateId\":\"kt\",\"keySessionTokenExpiration\":3,\"keySessionTokenExpirationUnit\":\"hours\","
      + "\"enableInactivity\":true,\"inactivityTime\":4,\"inactivityTimeUnit\":\"\"},"
      + "\"nonConfidentialClient\":false,\"audienceWhitelist\":[\"aw\"],\"forceAddAllAuthorizationInfo\":true,"
      + "\"connectionsScopes\":[{\"name\":\"cs\"}],\"defaultAudience\":\"clientId\",\"skipConsentScreen\":true,"
      + "\"useResources\":true,\"customAttributes\":{\"k\":\"v\"},"
      + "\"cibaSettings\":{\"enabled\":true,\"expirationTime\":5,\"expirationTimeUnit\":\"seconds\","
      + "\"emailServiceProvider\":\"esp\",\"emailServiceProviderFallback\":\"espf\","
      + "\"emailServiceTemplateId\":\"est\",\"loginPageURL\":\"clp\",\"notificationMethod\":\"push\","
      + "\"pushAppleServiceProvider\":\"apn:1\",\"pushAndroidServiceProvider\":\"fcm:2\","
      + "\"pushEmailFallback\":true},"
      + "\"jarSettings\":{\"enforce\":true,\"publicKey\":\"pk\",\"maxLifetimeSeconds\":60,\"fapi\":true},"
      + "\"allowedTenants\":[\"t1\"],\"clientType\":\"public\",\"forcePkce\":true,\"allowPartialScopes\":true,"
      + "\"scopeClaimMapping\":[{\"scope\":\"s\",\"claims\":{\"c\":\"v\"},\"description\":\"sd\","
      + "\"useProjectMapping\":false,\"mandatory\":true,\"claimTargets\":{\"c\":{\"tokens\":[\"idToken\","
      + "\"futureToken\"]}}}],"
      + "\"mtlsClientAuthMethods\":{\"tlsClientAuth\":{\"credentials\":[{\"id\":\"m1\",\"name\":\"mn\","
      + "\"subjectDn\":\"CN=x\",\"pem\":\"pem\",\"thumbprint\":\"tp\",\"createdAt\":7}]},"
      + "\"selfSignedTlsClientAuth\":{\"credentials\":[]}},"
      + "\"createdTime\":1700000000,\"forceDpop\":true,"
      + "\"rarSettings\":{\"schemas\":[{\"type\":\"payment\",\"schema\":{\"type\":\"object\"}}]},"
      + "\"idJagTargetClients\":{\"https://r\":{\"targetClientId\":\"tc\"}},\"clientAuthMethod\":\"mtls\","
      + "\"clientAssertions\":[{\"keySource\":\"publicKey\",\"jwksUri\":\"ju\",\"publicKey\":\"pk\","
      + "\"signAlgorithm\":\"RS256\"}],"
      + "\"workloadClientAssertions\":[{\"federationType\":\"oidc\",\"trustDomain\":\"td\",\"issuer\":\"is\","
      + "\"jwksUri\":\"ju\",\"allowedSubjects\":[\"sub\"],\"signAlgorithm\":\"ES256\"}],"
      + "\"forcePar\":true,\"forceMtls\":true,\"authorizationCodeDisabled\":true,\"clientCredentialsDisabled\":true,"
      + "\"refreshTokenDisabled\":true,\"jwtBearerDisabled\":true,\"deviceCodeDisabled\":true,"
      + "\"tokenExchangeDisabled\":true,\"cibaEnabled\":true,\"tags\":[\"tag\"],"
      + "\"noScopeBehavior\":\"grantAllScopes\",\"defaultScopes\":[\"ds\"],\"agentic\":true,"
      + "\"createdBy\":\"Owner\",\"unknownField\":1}";

  private static void assertFullApp(InboundApp app) {
    assertEquals("aid", app.getId());
    assertEquals("cid", app.getClientId());
    assertEquals("ps", app.getPermissionsScopes()[0].getName());
    assertEquals(true, app.getDynamic());
    assertEquals("active", app.getStatus());
    assertEquals("lu", app.getLogoUrl());
    InboundAppIssuerSettings iss = app.getJwtBearerSettings().getIssuers().get("iss");
    assertEquals("ju", iss.getJwksUri());
    assertEquals(InboundAppIssuerSignAlgorithm.ES256, iss.getSignAlgorithm());
    assertEquals("ui", iss.getUserInfoUri());
    assertEquals("sub", iss.getExternalIdFieldName());
    assertEquals(true, iss.getJitDisabled());
    assertEquals("em", iss.getAttributeMapping().getEmail());
    assertEquals(mapOf("a", "b"), iss.getAttributeMapping().getCustomAttributes());
    assertEquals("ga", app.getJwtBearerSettings().getJwtBearerGrantTypeAudienceToUse());
    assertEquals("gs", app.getJwtBearerSettings().getJwtBearerGrantTypeScopeToUse());
    assertEquals("gc", app.getJwtBearerSettings().getJwtBearerGrantTypeCustomClaimsToUse());
    InboundAppSessionSettings ss = app.getSessionSettings();
    assertEquals(true, ss.getEnabled());
    assertEquals(1, ss.getRefreshTokenExpiration());
    assertEquals(InboundAppTimeUnit.DAYS, ss.getRefreshTokenExpirationUnit());
    assertEquals(2, ss.getSessionTokenExpiration());
    assertEquals(InboundAppTimeUnit.MINUTES, ss.getSessionTokenExpirationUnit());
    assertEquals("ut", ss.getUserTemplateId());
    assertEquals("kt", ss.getKeyTemplateId());
    assertEquals(3, ss.getKeySessionTokenExpiration());
    assertEquals(InboundAppTimeUnit.HOURS, ss.getKeySessionTokenExpirationUnit());
    assertEquals(true, ss.getEnableInactivity());
    assertEquals(4, ss.getInactivityTime());
    assertNull(ss.getInactivityTimeUnit());
    assertEquals(false, app.getNonConfidentialClient());
    assertEquals(Arrays.asList("aw"), app.getAudienceWhitelist());
    assertEquals(true, app.getForceAddAllAuthorizationInfo());
    assertEquals("cs", app.getConnectionsScopes().get(0).getName());
    assertEquals(InboundAppDefaultAudience.CLIENT_ID, app.getDefaultAudience());
    assertEquals(true, app.getSkipConsentScreen());
    assertEquals(true, app.getUseResources());
    assertEquals(mapOf("k", "v"), app.getCustomAttributes());
    InboundAppCibaSettings ciba = app.getCibaSettings();
    assertEquals(true, ciba.getEnabled());
    assertEquals(5, ciba.getExpirationTime());
    assertEquals(InboundAppTimeUnit.SECONDS, ciba.getExpirationTimeUnit());
    assertEquals("esp", ciba.getEmailServiceProvider());
    assertEquals("espf", ciba.getEmailServiceProviderFallback());
    assertEquals("est", ciba.getEmailServiceTemplateId());
    assertEquals("clp", ciba.getLoginPageUrl());
    assertEquals(InboundAppCibaNotificationMethod.PUSH, ciba.getNotificationMethod());
    assertEquals("apn:1", ciba.getPushAppleServiceProvider());
    assertEquals("fcm:2", ciba.getPushAndroidServiceProvider());
    assertEquals(true, ciba.getPushEmailFallback());
    assertEquals(InboundAppJarSettings.builder().enforce(true).publicKey("pk").maxLifetimeSeconds(60).fapi(true)
        .build(), app.getJarSettings());
    assertEquals(Arrays.asList("t1"), app.getAllowedTenants());
    assertEquals(InboundAppClientType.PUBLIC, app.getClientType());
    assertEquals(true, app.getForcePkce());
    assertEquals(true, app.getAllowPartialScopes());
    InboundAppScopeClaimMapping scm = app.getScopeClaimMapping().get(0);
    assertEquals("s", scm.getScope());
    assertEquals(mapOf("c", "v"), scm.getClaims());
    assertEquals("sd", scm.getDescription());
    assertEquals(false, scm.getUseProjectMapping());
    assertEquals(true, scm.getMandatory());
    assertEquals(Arrays.asList(InboundAppTokenTarget.ID_TOKEN, InboundAppTokenTarget.of("futureToken")),
        scm.getClaimTargets().get("c").getTokens());
    assertEquals(InboundAppMtlsCredential.builder().id("m1").name("mn").subjectDn("CN=x").pem("pem")
        .thumbprint("tp").createdAt(7L).build(),
        app.getMtlsClientAuthMethods().getTlsClientAuth().getCredentials().get(0));
    assertTrue(app.getMtlsClientAuthMethods().getSelfSignedTlsClientAuth().getCredentials().isEmpty());
    assertEquals(1700000000L, app.getCreatedTime());
    assertEquals(true, app.getForceDpop());
    assertEquals("payment", app.getRarSettings().getSchemas().get(0).getType());
    assertEquals(mapOf("type", "object"), app.getRarSettings().getSchemas().get(0).getSchema());
    assertEquals("tc", app.getIdJagTargetClients().get("https://r").getTargetClientId());
    assertEquals(InboundAppClientAuthMethod.MTLS, app.getClientAuthMethod());
    assertEquals(InboundAppClientAssertion.builder().keySource(InboundAppClientAssertionKeySource.PUBLIC_KEY)
        .jwksUri("ju").publicKey("pk").signAlgorithm("RS256").build(), app.getClientAssertions().get(0));
    assertEquals(InboundAppWorkloadClientAssertion.builder().federationType(InboundAppWorkloadFederationType.OIDC)
        .trustDomain("td").issuer("is").jwksUri("ju").allowedSubjects(Arrays.asList("sub")).signAlgorithm("ES256")
        .build(), app.getWorkloadClientAssertions().get(0));
    assertEquals(true, app.getForcePar());
    assertEquals(true, app.getForceMtls());
    assertEquals(true, app.getAuthorizationCodeDisabled());
    assertEquals(true, app.getClientCredentialsDisabled());
    assertEquals(true, app.getRefreshTokenDisabled());
    assertEquals(true, app.getJwtBearerDisabled());
    assertEquals(true, app.getDeviceCodeDisabled());
    assertEquals(true, app.getTokenExchangeDisabled());
    assertEquals(true, app.getCibaEnabled());
    assertEquals(Arrays.asList("tag"), app.getTags());
    assertEquals(InboundAppNoScopeBehavior.GRANT_ALL_SCOPES, app.getNoScopeBehavior());
    assertEquals(Arrays.asList("ds"), app.getDefaultScopes());
    assertEquals(true, app.getAgentic());
    assertEquals("Owner", app.getCreatedBy());
  }

  @Test
  void testLoadApplicationReadsAllFields() throws Exception {
    InboundAppsService service = mgmtKeyService();
    AtomicReference<InboundApp> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(FULL_APP_JSON, () -> res.set(service.loadApplication("aid")));
    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/app/load", request.getUri().getPath());
    assertEquals(mapOf("id", Arrays.asList("aid")), query(request));
    assertFullApp(res.get());
  }

  @Test
  void testCreateApplicationSendsNewFields() throws Exception {
    InboundAppsService service = mgmtKeyService();
    AtomicReference<InboundAppCreateResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"id\":\"aid\",\"cleartext\":\"sec\",\"clientId\":\"cid\"}",
        () -> res.set(service.createApplication(InboundAppRequest.builder()
            .name("n")
            .consentFlowId("flow")
            .nonConfidentialClient(false)
            .clientId("cid")
            .clientSecret("cs")
            .defaultAudience(InboundAppDefaultAudience.PROJECT_ID)
            .clientType(InboundAppClientType.PUBLIC)
            .noScopeBehavior(InboundAppNoScopeBehavior.GRANT_DEFAULT_SCOPES)
            .defaultScopes(Arrays.asList("s1"))
            .sessionSettings(InboundAppSessionSettings.builder().refreshTokenExpiration(1)
                .refreshTokenExpirationUnit(InboundAppTimeUnit.DAYS).build())
            .cibaSettings(InboundAppCibaSettings.builder().loginPageUrl("clp")
                .notificationMethod(InboundAppCibaNotificationMethod.EMAIL).build())
            .customAttributes(mapOf("k", "v"))
            .forcePkce(false)
            .agentic(true)
            .createdBy("u1")
            .build())));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/app/create", request.getUri().getPath());
    Map<?, ?> body = requestBody(request);
    assertEquals(15, body.size());
    assertEquals("n", body.get("name"));
    assertEquals("flow", body.get("consentFlowId"));
    assertEquals(false, body.get("nonConfidentialClient"));
    assertEquals("cid", body.get("clientId"));
    assertEquals("cs", body.get("clientSecret"));
    assertEquals("projectId", body.get("defaultAudience"));
    assertEquals("public", body.get("clientType"));
    assertEquals("grantDefaultScopes", body.get("noScopeBehavior"));
    assertEquals(Arrays.asList("s1"), body.get("defaultScopes"));
    assertEquals(mapOf("refreshTokenExpiration", 1, "refreshTokenExpirationUnit", "days"),
        body.get("sessionSettings"));
    assertEquals(mapOf("loginPageURL", "clp", "notificationMethod", "email"), body.get("cibaSettings"));
    assertEquals(mapOf("k", "v"), body.get("customAttributes"));
    assertEquals(false, body.get("forcePkce"));
    assertEquals(true, body.get("agentic"));
    assertEquals("u1", body.get("createdBy"));
    assertEquals("aid", res.get().getId());
    assertEquals("sec", res.get().getSecret());
  }

  @Test
  void testCreateApplicationOmitsUnsetFields() throws Exception {
    InboundAppsService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{\"id\":\"aid\"}",
        () -> service.createApplication(InboundAppRequest.builder().name("n").build()));
    assertEquals(mapOf("name", "n"), requestBody(request));
  }

  @Test
  void testUpdateAndPatchApplicationSendNewFields() throws Exception {
    InboundAppsService service = mgmtKeyService();
    InboundAppRequest req = InboundAppRequest.builder().id("aid").name("n").loginPageUrl("lp")
        .clientAuthMethod(InboundAppClientAuthMethod.PRIVATE_KEY_JWT)
        .clientAssertions(Arrays.asList(InboundAppClientAssertion.builder()
            .keySource(InboundAppClientAssertionKeySource.JWKS).jwksUri("ju").build()))
        .tags(Arrays.asList("t"))
        .cibaEnabled(false)
        .build();
    ClassicHttpRequest request = captureRequest("{}", () -> service.updateApplication(req));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/app/update", request.getUri().getPath());
    Map<?, ?> expected = mapOf("id", "aid", "name", "n", "loginPageUrl", "lp");
    Map<Object, Object> body = new HashMap<>(requestBody(request));
    assertEquals("privateKeyJwt", body.remove("clientAuthMethod"));
    assertEquals(Arrays.asList(mapOf("keySource", "jwks", "jwksUri", "ju")), body.remove("clientAssertions"));
    assertEquals(Arrays.asList("t"), body.remove("tags"));
    assertEquals(false, body.remove("cibaEnabled"));
    assertEquals(expected, body);

    request = captureRequest("{}", () -> service.patchApplication(InboundAppRequest.builder().id("aid")
        .refreshTokenDisabled(false).createdBy("").build()));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/app/patch", request.getUri().getPath());
    assertEquals(mapOf("id", "aid", "refreshTokenDisabled", false, "createdBy", ""), requestBody(request));
  }

  @Test
  void testDeleteApplications() throws Exception {
    InboundAppsService service = mgmtKeyService();
    assertInvalid("ids", () -> service.deleteApplications(null));
    assertInvalid("ids", () -> service.deleteApplications(Collections.emptyList()));
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteApplications(Arrays.asList("a1", "a2")));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/app/delete/batch", request.getUri().getPath());
    assertEquals(mapOf("ids", Arrays.asList("a1", "a2")), requestBody(request));
  }

  @Test
  void testGetApplicationSecretByName() throws Exception {
    InboundAppsService service = mgmtKeyService();
    assertInvalid("id", () -> service.getApplicationSecret("", "sn"));
    AtomicReference<String> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"cleartext\":\"sec\"}",
        () -> res.set(service.getApplicationSecret("aid", "sn")));
    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/app/secret", request.getUri().getPath());
    assertEquals(mapOf("id", Arrays.asList("aid"), "secretName", Arrays.asList("sn")), query(request));
    assertEquals("sec", res.get());

    request = captureRequest("{\"cleartext\":\"sec\"}", () -> service.getApplicationSecret("aid", null));
    assertEquals(mapOf("id", Arrays.asList("aid")), query(request));
  }

  @Test
  void testAddApplicationSecret() throws Exception {
    InboundAppsService service = mgmtKeyService();
    assertInvalid("id", () -> service.addApplicationSecret("", "sn", null));
    assertInvalid("name", () -> service.addApplicationSecret("aid", "", null));
    AtomicReference<InboundAppSecretAddResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"meta\":" + SECRET_META_JSON + ",\"cleartext\":\"sec\"}",
        () -> res.set(service.addApplicationSecret("aid", "sn", 10L)));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/app/secret/add", request.getUri().getPath());
    assertEquals(mapOf("id", "aid", "name", "sn", "expireTime", 10), requestBody(request));
    assertEquals("sec", res.get().getSecret());
    assertEquals(InboundAppSecretMeta.builder().id("s1").name("sn").status("active").expireTime(10L)
        .createdTime(5L).build(), res.get().getMeta());

    request = captureRequest("{}", () -> service.addApplicationSecret("aid", "sn", null));
    assertEquals(mapOf("id", "aid", "name", "sn"), requestBody(request));
  }

  @Test
  void testRevokeApplicationSecret() throws Exception {
    InboundAppsService service = mgmtKeyService();
    assertInvalid("id", () -> service.revokeApplicationSecret("", "sn"));
    assertInvalid("name", () -> service.revokeApplicationSecret("aid", ""));
    AtomicReference<List<InboundAppSecretMeta>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"secrets\":[" + SECRET_META_JSON + "]}",
        () -> res.set(service.revokeApplicationSecret("aid", "old")));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/app/secret/revoke", request.getUri().getPath());
    assertEquals(mapOf("id", "aid", "name", "old"), requestBody(request));
    assertEquals(1, res.get().size());
    assertEquals("s1", res.get().get(0).getId());
    assertEquals(5L, res.get().get(0).getCreatedTime());

    captureRequest("{}", () -> res.set(service.revokeApplicationSecret("aid", "old")));
    assertTrue(res.get().isEmpty());
  }

  @Test
  void testLoadAllApplicationsWithOptions() throws Exception {
    InboundAppsService service = mgmtKeyService();
    AtomicReference<LoadAllApplicationsResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"apps\":[" + FULL_APP_JSON + "],\"total\":7}",
        () -> res.set(service.loadAllApplications(InboundAppLoadAllOptions.builder().page(1).limit(20)
            .createdBy("Owner Name").agentic(false).build())));
    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/apps/load", request.getUri().getPath());
    assertEquals(mapOf("page", Arrays.asList("1"), "limit", Arrays.asList("20"), "createdBy",
        Arrays.asList("Owner Name"), "agentic", Arrays.asList("false")), query(request));
    assertEquals(7, res.get().getTotal());
    assertFullApp(res.get().getApps()[0]);

    request = captureRequest("{}", () -> res.set(service.loadAllApplications((InboundAppLoadAllOptions) null)));
    assertNull(request.getUri().getQuery());
  }

  @Test
  void testCreateConsent() throws Exception {
    InboundAppsService service = mgmtKeyService();
    assertInvalid("request", () -> service.createConsent(null));
    assertInvalid("request.appId",
        () -> service.createConsent(InboundAppConsentCreateRequest.builder().userId("u1").build()));
    assertInvalid("request.userId",
        () -> service.createConsent(InboundAppConsentCreateRequest.builder().appId("aid").build()));
    AtomicReference<InboundAppConsent> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"consent\":{\"id\":\"c1\",\"appId\":\"aid\",\"userId\":\"u1\","
        + "\"scopes\":[\"s\"],\"grantedBy\":\"g\",\"createdTime\":1,\"tenantId\":\"t1\",\"ExpireTime\":3,"
        + "\"modifiedTime\":2,\"authMethod\":\"idJag\",\"blocked\":true}}",
        () -> res.set(service.createConsent(InboundAppConsentCreateRequest.builder().appId("aid").userId("u1")
            .scopes(Arrays.asList("s")).tenantId("t1").expireTime(3L).build())));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/consents/create", request.getUri().getPath());
    assertEquals(mapOf("appId", "aid", "userId", "u1", "scopes", Arrays.asList("s"), "tenantId", "t1",
        "expireTime", 3), requestBody(request));
    InboundAppConsent consent = res.get();
    assertEquals("c1", consent.getId());
    assertEquals("aid", consent.getAppId());
    assertEquals("u1", consent.getUserId());
    assertEquals("s", consent.getScopes()[0]);
    assertEquals("g", consent.getGrantedBy());
    assertEquals(1, consent.getCreatedTime());
    assertEquals("t1", consent.getTenantId());
    assertEquals(3L, consent.getExpireTime());
    assertEquals(2L, consent.getModifiedTime());
    assertEquals("idJag", consent.getAuthMethod());
    assertEquals(true, consent.getBlocked());
  }

  @Test
  void testDeleteTenantConsentsAndSearchConsentsBodies() throws Exception {
    InboundAppsService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteTenantConsents(
        InboundAppTenantConsentDeleteOptions.builder().consentIds(new String[] {"c1"}).appId("aid").tenantId("t1")
            .build()));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/consents/delete/tenant", request.getUri().getPath());
    assertEquals(mapOf("consentIds", Arrays.asList("c1"), "appId", "aid", "tenantId", "t1"), requestBody(request));

    AtomicReference<InboundAppConsentSearchResponse> res = new AtomicReference<>();
    request = captureRequest("{\"consents\":[{\"id\":\"c1\",\"ExpireTime\":4}],\"total\":1}",
        () -> res.set(service.searchConsents(InboundAppConsentSearchOptions.builder().appId("aid").limit(5)
            .build())));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/thirdparty/consents/search", request.getUri().getPath());
    assertEquals(mapOf("appId", "aid", "limit", 5), requestBody(request));
    assertEquals(4L, res.get().getConsents()[0].getExpireTime());
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalInboundApps() {
    // create app
    String name = TestUtils.getRandomName("iban-");
    InboundAppScope[] scopes = new InboundAppScope[] {
        InboundAppScope.builder().name("s1").values(new String[] { "v1", "v2" }).build() };
    InboundAppCreateResponse initialApp = inboundAppsService.createApplication(
        InboundAppRequest.builder().name(name).id(TestUtils.getRandomName("ibaid-")).permissionsScopes(scopes).build());
    try {
      // get secret
      String secret = inboundAppsService.getApplicationSecret(initialApp.getId());
      assertEquals(initialApp.getSecret(), secret);
      // rotate secret
      secret = inboundAppsService.rotateApplicationSecret(initialApp.getId());
      assertNotEquals(initialApp.getSecret(), secret);
      // get secret
      String newSecret = inboundAppsService.getApplicationSecret(initialApp.getId());
      assertEquals(secret, newSecret);
      // load all apps
      InboundApp[] allApps = inboundAppsService.loadAllApplications();
      InboundApp[] apps = Arrays.stream(allApps).filter(a -> a.getId().equals(initialApp.getId()))
          .toArray(InboundApp[]::new);
      assertEquals(1, apps.length);
      assertEquals(initialApp.getId(), apps[0].getId());
      // update app
      inboundAppsService.updateApplication(
          InboundAppRequest.builder().id(initialApp.getId()).name(name + "2").permissionsScopes(scopes).loginPageUrl("https://example.com").build());
      // load app validate
      InboundApp lapp = inboundAppsService.loadApplication(initialApp.getId());
      assertEquals(initialApp.getId(), lapp.getId());
      assertEquals(name + "2", lapp.getName());
      // patch app
      inboundAppsService.patchApplication(InboundAppRequest.builder().id(initialApp.getId()).name(name + "3").build());
      // load app validate
      lapp = inboundAppsService.loadApplication(initialApp.getId());
      assertEquals(initialApp.getId(), lapp.getId());
      assertEquals(name + "3", lapp.getName());
    } finally {
      // delete app
      inboundAppsService.deleteApplication(initialApp.getId());
      // load all apps
      InboundApp[] allApps = inboundAppsService.loadAllApplications();
      InboundApp[] apps = Arrays.stream(allApps).filter(a -> a.getId().equals(initialApp.getId()))
          .toArray(InboundApp[]::new);
      assertEquals(0, apps.length);
    }
  }
}
