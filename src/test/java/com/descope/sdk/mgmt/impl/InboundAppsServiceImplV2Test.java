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
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.inbound.InboundAppClaimTokenTargets;
import com.descope.model.inbound.InboundAppIssuerSettings;
import com.descope.model.inbound.InboundAppJwtBearerSettings;
import com.descope.model.inbound.InboundAppScopeClaimMapping;
import com.descope.model.inbound.InboundAppSessionSettings;
import com.descope.model.inbound.InboundAppV2;
import com.descope.model.inbound.InboundAppV2CreateRequest;
import com.descope.model.inbound.InboundAppV2CreateResponse;
import com.descope.model.inbound.InboundAppV2LoadAllOptions;
import com.descope.model.inbound.InboundAppV2PatchRequest;
import com.descope.model.inbound.InboundAppV2Scope;
import com.descope.model.inbound.InboundAppV2UpdateRequest;
import com.descope.model.inbound.LoadAllApplicationsV2Response;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.InboundAppsService;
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

class InboundAppsServiceImplV2Test {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String APP_JSON = "{\"id\":\"a1\",\"name\":\"n\",\"description\":\"d\",\"clientId\":\"c1\","
      + "\"logo\":\"l\",\"loginPageUrl\":\"https://login\",\"approvedCallbackUrls\":[\"https://cb\"],"
      + "\"permissionsScopes\":[{\"name\":\"s1\",\"description\":\"sd\",\"optional\":true,\"values\":[\"v1\"]}],"
      + "\"dynamic\":true,\"status\":\"active\",\"logoUrl\":\"https://logo\","
      + "\"jwtBearerSettings\":{\"issuers\":{\"iss\":{\"jwksUri\":\"https://jwks\",\"signAlgorithm\":\"RS256\","
      + "\"jitDisabled\":true,\"attributeMapping\":{\"email\":\"mail\",\"customAttributes\":{\"ca\":\"x\"}}}},"
      + "\"jwtBearerGrantTypeAudienceToUse\":\"aud\"},"
      + "\"sessionSettings\":{\"enabled\":true,\"refreshTokenExpiration\":3,\"refreshTokenExpirationUnit\":\"days\","
      + "\"sessionTokenExpirationUnit\":\"minutes\",\"keySessionTokenExpirationUnit\":\"hours\","
      + "\"inactivityTimeUnit\":\"\"},"
      + "\"nonConfidentialClient\":false,\"audienceWhitelist\":[\"aw\"],\"forceAddAllAuthorizationInfo\":true,"
      + "\"connectionsScopes\":[{\"name\":\"cs\"}],\"defaultAudience\":\"clientId\",\"skipConsentScreen\":true,"
      + "\"useResources\":true,\"customAttributes\":{\"k\":\"v\"},"
      + "\"cibaSettings\":{\"enabled\":true,\"expirationTime\":5,\"expirationTimeUnit\":\"minutes\","
      + "\"notificationMethod\":\"push\",\"loginPageURL\":\"https://ciba\"},"
      + "\"jarSettings\":{\"enforce\":true,\"maxLifetimeSeconds\":60},\"allowedTenants\":[\"t1\"],"
      + "\"clientType\":\"public\",\"forcePkce\":true,\"allowPartialScopes\":true,"
      + "\"scopeClaimMapping\":[{\"scope\":\"email\",\"claims\":{\"email\":\"{{user.email}}\"},\"mandatory\":true,"
      + "\"claimTargets\":{\"email\":{\"tokens\":[\"idToken\",\"newToken\"]}}}],"
      + "\"createdTime\":1700000000,\"forceDpop\":true,"
      + "\"rarSettings\":{\"schemas\":[{\"type\":\"payment\",\"schema\":{\"type\":\"object\"}}]},"
      + "\"idJagTargetClients\":{\"https://res\":{\"targetClientId\":\"tc\"}},\"clientAuthMethod\":\"privateKeyJwt\","
      + "\"clientAssertions\":[{\"keySource\":\"jwks\",\"jwksUri\":\"https://keys\"}],"
      + "\"workloadClientAssertions\":[{\"federationType\":\"spiffe\",\"trustDomain\":\"td\","
      + "\"allowedSubjects\":[\"sub\"]}],\"forcePar\":true,"
      + "\"mtlsClientAuthMethods\":{\"tlsClientAuth\":{\"credentials\":[{\"id\":\"m1\",\"name\":\"cert\","
      + "\"createdAt\":12}]}},\"forceMtls\":true,\"authorizationCodeDisabled\":true,"
      + "\"clientCredentialsDisabled\":true,\"refreshTokenDisabled\":true,\"jwtBearerDisabled\":true,"
      + "\"deviceCodeDisabled\":true,\"tokenExchangeDisabled\":true,\"cibaEnabled\":true,\"tags\":[\"tag\"],"
      + "\"noScopeBehavior\":\"grantDefaultScopes\",\"defaultScopes\":[\"openid\",\"email\"],\"agentic\":true,"
      + "\"createdBy\":\"owner\",\"unknownField\":1}";

  private static InboundAppsService service() {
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

  private static void assertApp(InboundAppV2 app) {
    assertEquals("a1", app.getId());
    assertEquals("n", app.getName());
    assertEquals("d", app.getDescription());
    assertEquals("c1", app.getClientId());
    assertEquals("l", app.getLogo());
    assertEquals("https://login", app.getLoginPageUrl());
    assertEquals(Arrays.asList("https://cb"), app.getApprovedCallbackUrls());
    InboundAppV2Scope scope = app.getPermissionsScopes().get(0);
    assertEquals("s1", scope.getName());
    assertEquals("sd", scope.getDescription());
    assertEquals(true, scope.getOptional());
    assertEquals(Arrays.asList("v1"), scope.getValues());
    assertEquals(true, app.getDynamic());
    assertEquals("active", app.getStatus());
    assertEquals("https://logo", app.getLogoUrl());
    InboundAppIssuerSettings issuer = app.getJwtBearerSettings().getIssuers().get("iss");
    assertEquals("https://jwks", issuer.getJwksUri());
    assertEquals(InboundAppIssuerSignAlgorithm.RS256, issuer.getSignAlgorithm());
    assertEquals(true, issuer.getJitDisabled());
    assertEquals("mail", issuer.getAttributeMapping().getEmail());
    assertEquals(mapOf("ca", "x"), issuer.getAttributeMapping().getCustomAttributes());
    assertEquals("aud", app.getJwtBearerSettings().getJwtBearerGrantTypeAudienceToUse());
    InboundAppSessionSettings session = app.getSessionSettings();
    assertEquals(true, session.getEnabled());
    assertEquals(3, session.getRefreshTokenExpiration());
    assertEquals(InboundAppTimeUnit.DAYS, session.getRefreshTokenExpirationUnit());
    assertEquals(InboundAppTimeUnit.MINUTES, session.getSessionTokenExpirationUnit());
    assertEquals(InboundAppTimeUnit.HOURS, session.getKeySessionTokenExpirationUnit());
    assertNull(session.getInactivityTimeUnit());
    assertEquals(false, app.getNonConfidentialClient());
    assertEquals(Arrays.asList("aw"), app.getAudienceWhitelist());
    assertEquals(true, app.getForceAddAllAuthorizationInfo());
    assertEquals("cs", app.getConnectionsScopes().get(0).getName());
    assertEquals(InboundAppDefaultAudience.CLIENT_ID, app.getDefaultAudience());
    assertEquals(true, app.getSkipConsentScreen());
    assertEquals(true, app.getUseResources());
    assertEquals(mapOf("k", "v"), app.getCustomAttributes());
    assertEquals(true, app.getCibaSettings().getEnabled());
    assertEquals(5, app.getCibaSettings().getExpirationTime());
    assertEquals(InboundAppTimeUnit.MINUTES, app.getCibaSettings().getExpirationTimeUnit());
    assertEquals(InboundAppCibaNotificationMethod.PUSH, app.getCibaSettings().getNotificationMethod());
    assertEquals("https://ciba", app.getCibaSettings().getLoginPageUrl());
    assertEquals(true, app.getJarSettings().getEnforce());
    assertEquals(60, app.getJarSettings().getMaxLifetimeSeconds());
    assertEquals(Arrays.asList("t1"), app.getAllowedTenants());
    assertEquals(InboundAppClientType.PUBLIC, app.getClientType());
    assertEquals(true, app.getForcePkce());
    assertEquals(true, app.getAllowPartialScopes());
    InboundAppScopeClaimMapping mapping = app.getScopeClaimMapping().get(0);
    assertEquals("email", mapping.getScope());
    assertEquals(mapOf("email", "{{user.email}}"), mapping.getClaims());
    assertEquals(true, mapping.getMandatory());
    assertEquals(Arrays.asList(InboundAppTokenTarget.ID_TOKEN, InboundAppTokenTarget.of("newToken")),
        mapping.getClaimTargets().get("email").getTokens());
    assertEquals(1700000000L, app.getCreatedTime());
    assertEquals(true, app.getForceDpop());
    assertEquals("payment", app.getRarSettings().getSchemas().get(0).getType());
    assertEquals(mapOf("type", "object"), app.getRarSettings().getSchemas().get(0).getSchema());
    assertEquals("tc", app.getIdJagTargetClients().get("https://res").getTargetClientId());
    assertEquals(InboundAppClientAuthMethod.PRIVATE_KEY_JWT, app.getClientAuthMethod());
    assertEquals(InboundAppClientAssertionKeySource.JWKS, app.getClientAssertions().get(0).getKeySource());
    assertEquals("https://keys", app.getClientAssertions().get(0).getJwksUri());
    assertEquals(InboundAppWorkloadFederationType.SPIFFE,
        app.getWorkloadClientAssertions().get(0).getFederationType());
    assertEquals("td", app.getWorkloadClientAssertions().get(0).getTrustDomain());
    assertEquals(Arrays.asList("sub"), app.getWorkloadClientAssertions().get(0).getAllowedSubjects());
    assertEquals(true, app.getForcePar());
    assertEquals("m1", app.getMtlsClientAuthMethods().getTlsClientAuth().getCredentials().get(0).getId());
    assertEquals("cert", app.getMtlsClientAuthMethods().getTlsClientAuth().getCredentials().get(0).getName());
    assertEquals(12L, app.getMtlsClientAuthMethods().getTlsClientAuth().getCredentials().get(0).getCreatedAt());
    assertEquals(true, app.getForceMtls());
    assertEquals(true, app.getAuthorizationCodeDisabled());
    assertEquals(true, app.getClientCredentialsDisabled());
    assertEquals(true, app.getRefreshTokenDisabled());
    assertEquals(true, app.getJwtBearerDisabled());
    assertEquals(true, app.getDeviceCodeDisabled());
    assertEquals(true, app.getTokenExchangeDisabled());
    assertEquals(true, app.getCibaEnabled());
    assertEquals(Arrays.asList("tag"), app.getTags());
    assertEquals(InboundAppNoScopeBehavior.GRANT_DEFAULT_SCOPES, app.getNoScopeBehavior());
    assertEquals(Arrays.asList("openid", "email"), app.getDefaultScopes());
    assertEquals(true, app.getAgentic());
    assertEquals("owner", app.getCreatedBy());
  }

  private static InboundAppScopeClaimMapping claimMapping() {
    return InboundAppScopeClaimMapping.builder()
        .scope("email")
        .claims(mapOf("email", "{{user.email}}"))
        .claimTargets(mapOf("email", InboundAppClaimTokenTargets.builder()
            .tokens(Arrays.asList(InboundAppTokenTarget.ACCESS_TOKEN)).build()))
        .build();
  }

  private static Map<String, Object> claimMappingJson() {
    return mapOf("scope", "email", "claims", mapOf("email", "{{user.email}}"),
        "claimTargets", mapOf("email", mapOf("tokens", Arrays.asList("accessToken"))));
  }

  @Test
  void testCreateApplicationV2() throws Exception {
    InboundAppsService service = service();
    assertInvalid("request", () -> service.createApplicationV2(null));
    assertInvalid("request.name", () -> service.createApplicationV2(InboundAppV2CreateRequest.builder().build()));

    AtomicReference<InboundAppV2CreateResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"id\":\"a1\",\"cleartext\":\"secret\",\"clientId\":\"c1\"}",
        () -> res.set(service.createApplicationV2(InboundAppV2CreateRequest.builder()
            .name("n")
            .loginPageUrl("https://login")
            .permissionsScopes(Collections.singletonList(InboundAppV2Scope.builder().name("s1").build()))
            .scopeClaimMapping(Collections.singletonList(claimMapping()))
            .jwtBearerSettings(InboundAppJwtBearerSettings.builder()
                .issuers(mapOf("iss", InboundAppIssuerSettings.builder()
                    .jwksUri("https://jwks").signAlgorithm(InboundAppIssuerSignAlgorithm.ES256).build()))
                .build())
            .defaultAudience(InboundAppDefaultAudience.PROJECT_ID)
            .clientType(InboundAppClientType.CONFIDENTIAL)
            .clientAuthMethod(InboundAppClientAuthMethod.CLIENT_SECRET)
            .noScopeBehavior(InboundAppNoScopeBehavior.GRANT_ALL_SCOPES)
            .customAttributes(mapOf("k", "v"))
            .forceDpop(true)
            .agentic(true)
            .createdBy("u1")
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/thirdparty/app/create"));
    Map<String, Object> expected = mapOf("name", "n", "loginPageUrl", "https://login",
        "permissionsScopes", Collections.singletonList(mapOf("name", "s1")),
        "scopeClaimMapping", Collections.singletonList(claimMappingJson()),
        "jwtBearerSettings", mapOf("issuers", mapOf("iss",
            mapOf("jwksUri", "https://jwks", "signAlgorithm", "ES256"))));
    expected.put("defaultAudience", "projectId");
    expected.put("clientType", "confidential");
    expected.put("clientAuthMethod", "clientSecret");
    expected.put("noScopeBehavior", "grantAllScopes");
    expected.put("customAttributes", mapOf("k", "v"));
    expected.put("forceDpop", true);
    expected.put("agentic", true);
    expected.put("createdBy", "u1");
    assertEquals(expected, requestBody(request));
    assertEquals("a1", res.get().getId());
    assertEquals("secret", res.get().getSecret());
    assertEquals("c1", res.get().getClientId());
  }

  @Test
  void testUpdateApplicationV2() throws Exception {
    InboundAppsService service = service();
    assertInvalid("request", () -> service.updateApplicationV2(null));
    assertInvalid("request.id", () -> service.updateApplicationV2(InboundAppV2UpdateRequest.builder()
        .name("n").loginPageUrl("https://login").build()));
    assertInvalid("request.name", () -> service.updateApplicationV2(InboundAppV2UpdateRequest.builder()
        .id("a1").loginPageUrl("https://login").build()));
    assertInvalid("request.loginPageUrl", () -> service.updateApplicationV2(InboundAppV2UpdateRequest.builder()
        .id("a1").name("n").build()));

    ClassicHttpRequest request = captureRequest("{}",
        () -> service.updateApplicationV2(InboundAppV2UpdateRequest.builder()
            .id("a1")
            .name("n")
            .loginPageUrl("https://login")
            .sessionSettings(InboundAppSessionSettings.builder()
                .enabled(true)
                .refreshTokenExpirationUnit(InboundAppTimeUnit.DAYS)
                .sessionTokenExpirationUnit(InboundAppTimeUnit.MINUTES)
                .keySessionTokenExpirationUnit(InboundAppTimeUnit.WEEKS)
                .build())
            .tags(Arrays.asList("tag"))
            .defaultScopes(Arrays.asList("email"))
            .build()));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/thirdparty/app/update"));
    assertEquals(mapOf("id", "a1", "name", "n", "loginPageUrl", "https://login",
        "sessionSettings", mapOf("enabled", true, "refreshTokenExpirationUnit", "days",
            "sessionTokenExpirationUnit", "minutes", "keySessionTokenExpirationUnit", "weeks"),
        "tags", Arrays.asList("tag"), "defaultScopes", Arrays.asList("email")), requestBody(request));
  }

  @Test
  void testPatchApplicationV2() throws Exception {
    InboundAppsService service = service();
    assertInvalid("request", () -> service.patchApplicationV2(null));
    assertInvalid("request.id", () -> service.patchApplicationV2(InboundAppV2PatchRequest.builder()
        .name("n").build()));

    ClassicHttpRequest request = captureRequest("{}",
        () -> service.patchApplicationV2(InboundAppV2PatchRequest.builder().id("a1").name("renamed").build()));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/thirdparty/app/patch"));
    assertEquals(mapOf("id", "a1", "name", "renamed"), requestBody(request));

    // explicit empty and false values are sent so they can clear the stored value
    request = captureRequest("{}", () -> service.patchApplicationV2(InboundAppV2PatchRequest.builder()
        .id("a1").description("").agentic(false).createdBy("").defaultScopes(Collections.emptyList()).build()));
    assertEquals(mapOf("id", "a1", "description", "", "agentic", false, "createdBy", "",
        "defaultScopes", Collections.emptyList()), requestBody(request));
  }

  @Test
  void testLoadApplicationV2() throws Exception {
    InboundAppsService service = service();
    assertInvalid("id", () -> service.loadApplicationV2(""));
    AtomicReference<InboundAppV2> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(APP_JSON, () -> res.set(service.loadApplicationV2("a1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/thirdparty/app/load?id=a1"));
    assertApp(res.get());
  }

  @Test
  void testLoadApplicationByClientIdV2() throws Exception {
    InboundAppsService service = service();
    assertInvalid("clientId", () -> service.loadApplicationByClientIdV2(" "));
    AtomicReference<InboundAppV2> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(APP_JSON, () -> res.set(service.loadApplicationByClientIdV2("c1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/thirdparty/app/load?clientId=c1"));
    assertApp(res.get());
  }

  @Test
  void testLoadAllApplicationsV2() throws Exception {
    InboundAppsService service = service();
    AtomicReference<LoadAllApplicationsV2Response> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"apps\":[" + APP_JSON + "],\"total\":1}",
        () -> res.set(service.loadAllApplicationsV2(InboundAppV2LoadAllOptions.builder()
            .page(1).limit(5).createdBy("owner").agentic(false).build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v2/mgmt/thirdparty/apps/load"));
    assertEquals(mapOf("page", 1, "limit", 5, "createdBy", "owner", "agentic", false), requestBody(request));
    assertEquals(1, res.get().getTotal());
    assertApp(res.get().getApps().get(0));

    // no options sends an empty body
    request = captureRequest("{\"apps\":null}", () -> res.set(service.loadAllApplicationsV2(null)));
    assertEquals(Collections.emptyMap(), requestBody(request));
    assertNull(res.get().getApps());
  }
}
