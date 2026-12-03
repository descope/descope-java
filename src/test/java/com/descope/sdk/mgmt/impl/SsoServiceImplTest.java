package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.descope.enums.JWTBearerSignAlgorithm;
import com.descope.enums.TenantAuthType;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.mgmt.ManagementServices;
import com.descope.model.sso.AttributeMapping;
import com.descope.model.sso.FGAGroupsMapping;
import com.descope.model.sso.FGAGroupsMappingRelation;
import com.descope.model.sso.GroupsMapping;
import com.descope.model.sso.JWTBearerIssuerSettings;
import com.descope.model.sso.JWTBearerSettings;
import com.descope.model.sso.OIDCAttributeMapping;
import com.descope.model.sso.RoleItem;
import com.descope.model.sso.RoleMapping;
import com.descope.model.sso.SSOAllSettingsResponse;
import com.descope.model.sso.SSOOIDCSettings;
import com.descope.model.sso.SSOSAMLSettings;
import com.descope.model.sso.SSOSAMLSettingsByMetadata;
import com.descope.model.sso.SSOSAMLSettingsResponse;
import com.descope.model.sso.SSOSettingsResponse;
import com.descope.model.sso.SSOTenantSettingsResponse;
import com.descope.model.sso.XAAAllSettingsResponse;
import com.descope.model.sso.XAASettingsRequest;
import com.descope.model.sso.XAASettingsResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.RolesService;
import com.descope.sdk.mgmt.SsoService;
import com.descope.sdk.mgmt.TenantService;
import com.descope.utils.UriUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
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
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

@SuppressWarnings("deprecation")
class SsoServiceImplTest {

  private SsoService ssoService;
  private TenantService tenantService;
  private RolesService rolesService;


  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    ManagementServices mgmt = ManagementServiceBuilder.buildServices(client);
    this.ssoService = mgmt.getSsoService();
    this.tenantService = mgmt.getTenantService();
    this.rolesService = mgmt.getRolesService();
  }

  @Test
  void testGetSettingsForEmptyTenantId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> ssoService.getSettings(""));
    assertNotNull(thrown);
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
  }

  @Test
  void testGetSettingsForSuccess() {
    SSOSettingsResponse ssoSettingsResponse = mock(SSOSettingsResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(ssoSettingsResponse).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      SSOSettingsResponse response = ssoService.getSettings("someTenantID");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testLoadSettingsWithSsoIdForEmptyTenantId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> ssoService.loadSettings("", "someSsoId"));
    assertNotNull(thrown);
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadSettingsWithSsoIdForSuccess() {
    SSOTenantSettingsResponse ssoTenantSettingsResponse = mock(SSOTenantSettingsResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(ssoTenantSettingsResponse).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      SSOTenantSettingsResponse response = ssoService.loadSettings("someTenantID", "someSsoId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testLoadSettingsWithNullSsoIdForSuccess() {
    SSOTenantSettingsResponse ssoTenantSettingsResponse = mock(SSOTenantSettingsResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(ssoTenantSettingsResponse).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      SSOTenantSettingsResponse response = ssoService.loadSettings("someTenantID", null);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testLoadAllSettingsForEmptyTenantId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> ssoService.loadAllSettings(""));
    assertNotNull(thrown);
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllSettingsForSuccess() {
    SSOAllSettingsResponse ssoAllSettingsResponse = mock(SSOAllSettingsResponse.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(ssoAllSettingsResponse).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      SSOAllSettingsResponse response = ssoService.loadAllSettings("someTenantID");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testDeleteSettingsForEmptyTenantId() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> ssoService.deleteSettings(""));
    assertNotNull(thrown);
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteSettingsForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).delete(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ssoService.deleteSettings("someTenantID");
      verify(apiProxy, times(1)).delete(any(), any(), any());
    }
  }

  @Test
  void testConfigureSettingsForEmptyTenantId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                ssoService.configureSettings(
                    "", "idpUrl", "idpCert", "entryId", "redirectUrl", Arrays.asList("domain.com")));
    assertNotNull(thrown);
    assertEquals("The TenantID argument is invalid", thrown.getMessage());
  }

  @Test
  void testConfigureSettingsForEmptyIdpURL() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                ssoService.configureSettings(
                    "someTenantID", "", "idpCert", "entryId", "redirectUrl", Arrays.asList("domain.com")));
    assertNotNull(thrown);
    assertEquals("The IdpURL argument is invalid", thrown.getMessage());
  }

  @Test
  void testConfigureSettingsForEmptyIdpCert() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                ssoService.configureSettings(
                    "someTenantID", "idpUrl", "", "entryId", "redirectUrl", Arrays.asList("domain.com")));
    assertNotNull(thrown);
    assertEquals("The IdpCert argument is invalid", thrown.getMessage());
  }

  @Test
  void testConfigureSettingsForEmptyEntityID() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                ssoService.configureSettings(
                    "someTenantID", "idpUrl", "idpCert", "", "redirectUrl", Arrays.asList("domain.com")));
    assertNotNull(thrown);
    assertEquals("The EntityID argument is invalid", thrown.getMessage());
  }

  @Test
  void testConfigureSettingsForEmptyRedirectURL() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                ssoService.configureSettings(
                    "someTenantID", "idpUrl", "idpCert", "entryId", "", Arrays.asList("domain.com")));
    assertNotNull(thrown);
    assertEquals("The RedirectURL argument is invalid", thrown.getMessage());
  }

  @Test
  void testConfigureSettingsForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ssoService.configureSettings(
          "someTenantID", "idpUrl", "idpCert", "entryId", "redirectUrl", Arrays.asList("domain.com"));
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testConfigureMetadataForEmptyTenantId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class, () -> ssoService.configureMetadata("", "idpMetaDataUrl"));
    assertNotNull(thrown);
    assertEquals("The TenantID argument is invalid", thrown.getMessage());
  }

  @Test
  void testConfigureMetadataForEmptyIdpMetaDataURL() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class, () -> ssoService.configureMetadata("someTenantID", ""));
    assertNotNull(thrown);
    assertEquals("The IdpMetadataURL argument is invalid", thrown.getMessage());
  }

  @Test
  void testConfigureMetadataForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ssoService.configureMetadata("someTenantID", "idpMetaDataUrl");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testConfigureMappingForEmptyTenantId() {
    RoleMapping mockRoleMapping = Mockito.mock(RoleMapping.class);
    AttributeMapping attributeMapping = Mockito.mock(AttributeMapping.class);
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> ssoService.configureMapping("", Arrays.asList(mockRoleMapping), attributeMapping));
    assertNotNull(thrown);
    assertEquals("The TenantID argument is invalid", thrown.getMessage());
  }

  @Test
  void testConfigureMappingForSuccess() {
    RoleMapping mockRoleMapping = Mockito.mock(RoleMapping.class);
    AttributeMapping attributeMapping = Mockito.mock(AttributeMapping.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ssoService.configureMapping("someTenantID", Arrays.asList(mockRoleMapping), attributeMapping);
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testConfigureSAMLSettingsAcceptedAudiences() throws Exception {
    // null, also what the constructor without acceptedAudiences gives, keeps the stored values
    Map<?, ?> settings = sentSAMLSettings("/v1/mgmt/sso/saml", () -> ssoService.configureSAMLSettings("t1",
        new SSOSAMLSettings("https://idp.com", "entityId", "idpCert", null, null, null, null, null, null, null),
        null, null));
    assertEquals("https://idp.com", settings.get("idpUrl"));
    assertFalse(settings.containsKey("acceptedAudiences"));
    assertFalse(settings.containsKey("replaceAcceptedAudiences"));

    settings = sentSAMLSettings("/v1/mgmt/sso/saml", () -> ssoService.configureSAMLSettings("t1",
        samlSettings().acceptedAudiences(Arrays.asList("urn:other:audience", "")).build(), null, null));
    assertEquals(Arrays.asList("urn:other:audience", ""), settings.get("acceptedAudiences"));
    assertEquals(Boolean.TRUE, settings.get("replaceAcceptedAudiences"));

    settings = sentSAMLSettings("/v1/mgmt/sso/saml", () -> ssoService.configureSAMLSettings("t1",
        samlSettings().acceptedAudiences(Collections.emptyList()).build(), null, null));
    assertEquals(Collections.emptyList(), settings.get("acceptedAudiences"));
    assertEquals(Boolean.TRUE, settings.get("replaceAcceptedAudiences"));
  }

  @Test
  void testConfigureSAMLSettingsByMetadataAcceptedAudiences() throws Exception {
    // null, also what the constructor without acceptedAudiences gives, keeps the stored values
    Map<?, ?> settings = sentSAMLSettings("/v1/mgmt/sso/saml/metadata",
        () -> ssoService.configureSAMLSettingsByMetadata("t1",
            new SSOSAMLSettingsByMetadata("https://idp.com/md", null, null, null, null, null, null, null), null, null));
    assertEquals("https://idp.com/md", settings.get("idpMetadataUrl"));
    assertFalse(settings.containsKey("acceptedAudiences"));
    assertFalse(settings.containsKey("replaceAcceptedAudiences"));

    settings = sentSAMLSettings("/v1/mgmt/sso/saml/metadata", () -> ssoService.configureSAMLSettingsByMetadata("t1",
        samlSettingsByMetadata().acceptedAudiences(Arrays.asList("urn:other:audience", "")).build(), null, null));
    assertEquals(Arrays.asList("urn:other:audience", ""), settings.get("acceptedAudiences"));
    assertEquals(Boolean.TRUE, settings.get("replaceAcceptedAudiences"));

    settings = sentSAMLSettings("/v1/mgmt/sso/saml/metadata", () -> ssoService.configureSAMLSettingsByMetadata("t1",
        samlSettingsByMetadata().acceptedAudiences(Collections.emptyList()).build(), null, null));
    assertEquals(Collections.emptyList(), settings.get("acceptedAudiences"));
    assertEquals(Boolean.TRUE, settings.get("replaceAcceptedAudiences"));
  }

  @Test
  void testLoadSettingsAcceptedAudiences() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor,
        "{\"tenant\":{\"id\":\"t1\"},\"saml\":{\"acceptedAudiences\":[\"urn:other:audience\",\"\"]}}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      SSOTenantSettingsResponse resp = ssoService.loadSettings("t1");
      assertTrue(captor.getValue().getRequestUri().contains("/v2/mgmt/sso/settings"));
      assertEquals(Arrays.asList("urn:other:audience", ""), resp.getSaml().getAcceptedAudiences());
    }
    httpClient = mockHttpClient(captor, "{\"tenant\":{\"id\":\"t1\"},\"saml\":{}}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      assertNull(ssoService.loadSettings("t1").getSaml().getAcceptedAudiences());
    }
  }

  @Test
  void testConfigureSAMLSettingsNewFields() throws Exception {
    SsoService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{}", () -> service.configureSAMLSettings("t1", samlSettings()
        .defaultSSORoles(Collections.emptyList())
        .fgaMappings(mapOf("admins", new FGAGroupsMapping(Arrays.asList(
            new FGAGroupsMappingRelation("doc1", "owner", "document")))))
        .configFGATenantIDResourcePrefix("pre")
        .configFGATenantIDResourceSuffix("suf")
        .idpAdditionalCerts(Arrays.asList("cert2"))
        .groupsPriority(Arrays.asList("admins", "users"))
        .disableSignRequest(false)
        .authenticationOnly(true)
        .jitDisabled(false)
        .defaultFgaRelations(Arrays.asList(new FGAGroupsMappingRelation("doc1", "viewer", "document")))
        .singleLogoutEnabled(true)
        .idpSingleLogoutUrl("")
        .build(), null, null, "sso1"));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/saml", new URI(request.getRequestUri()).getPath());
    Map<?, ?> body = requestBody(request);
    assertEquals("t1", body.get("tenantId"));
    assertEquals("sso1", body.get("ssoId"));
    Map<?, ?> settings = (Map<?, ?>) body.get("settings");
    assertEquals(Collections.emptyList(), settings.get("defaultSSORoles"));
    assertEquals(true, settings.get("replaceDefaultSSORoles"));
    assertEquals(mapOf("admins", mapOf("relations", Arrays.asList(
        mapOf("resource", "doc1", "relationDefinition", "owner", "namespace", "document")))),
        settings.get("fgaMappings"));
    assertEquals("pre", settings.get("configFGATenantIDResourcePrefix"));
    assertEquals("suf", settings.get("configFGATenantIDResourceSuffix"));
    assertEquals(Arrays.asList("cert2"), settings.get("idpAdditionalCerts"));
    assertEquals(Arrays.asList("admins", "users"), settings.get("groupsPriority"));
    assertEquals(false, settings.get("disableSignRequest"));
    assertEquals(true, settings.get("authenticationOnly"));
    assertEquals(false, settings.get("jitDisabled"));
    assertEquals(Arrays.asList(mapOf("resource", "doc1", "relationDefinition", "viewer", "namespace", "document")),
        settings.get("defaultFgaRelations"));
    assertFalse(settings.containsKey("replaceDefaultFgaRelations"));
    assertEquals(true, settings.get("singleLogoutEnabled"));
    assertEquals("", settings.get("idpSingleLogoutUrl"));

    // unset fields and a non-empty role list send no replace flags, and no ssoId
    request = captureRequest("{}", () -> service.configureSAMLSettings("t1", samlSettings()
        .defaultSSORoles(Arrays.asList("r1")).defaultFgaRelations(Collections.emptyList()).build(), null, null));
    body = requestBody(request);
    assertFalse(body.containsKey("ssoId"));
    settings = (Map<?, ?>) body.get("settings");
    assertFalse(settings.containsKey("replaceDefaultSSORoles"));
    assertEquals(true, settings.get("replaceDefaultFgaRelations"));
    assertFalse(settings.containsKey("authenticationOnly"));
    assertFalse(settings.containsKey("singleLogoutEnabled"));
  }

  @Test
  void testConfigureSAMLSettingsByMetadataNewFields() throws Exception {
    SsoService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{}", () -> service.configureSAMLSettingsByMetadata("t1",
        samlSettingsByMetadata().entityId("idp-entity").groupsPriority(Arrays.asList("g1")).jitDisabled(true)
            .build(), null, null, "sso1"));
    assertEquals("/v1/mgmt/sso/saml/metadata", new URI(request.getRequestUri()).getPath());
    Map<?, ?> body = requestBody(request);
    assertEquals("sso1", body.get("ssoId"));
    Map<?, ?> settings = (Map<?, ?>) body.get("settings");
    assertEquals("idp-entity", settings.get("entityId"));
    assertEquals(Arrays.asList("g1"), settings.get("groupsPriority"));
    assertEquals(true, settings.get("jitDisabled"));
    assertFalse(settings.containsKey("replaceDefaultSSORoles"));

    request = captureRequest("{}", () -> service.configureSAMLSettingsByMetadata("t1",
        samlSettingsByMetadata().build(), null, null));
    assertFalse(requestBody(request).containsKey("ssoId"));
  }

  @Test
  void testConfigureOIDCSettingsNewFields() throws Exception {
    SsoService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{}", () -> service.configureOIDCSettings("t1",
        SSOOIDCSettings.builder().name("n").clientId("cid").authUrl("https://idp.com/auth")
            .tokenUrl("https://idp.com/token")
            .groupsMapping(Arrays.asList(new GroupsMapping(Arrays.asList("g1"), new RoleItem("rid", "Role"))))
            .defaultSSORoles(Arrays.asList("Role"))
            .roleMappings(Arrays.asList(new RoleMapping(Arrays.asList("g1"), "Role")))
            .providerID("okta")
            .scimProviderID("scim")
            .usePkce(true)
            .defaultFgaRelations(Collections.emptyList())
            .build(), null, "sso1"));
    assertEquals("/v1/mgmt/sso/oidc", new URI(request.getRequestUri()).getPath());
    Map<?, ?> body = requestBody(request);
    assertEquals("sso1", body.get("ssoId"));
    Map<?, ?> settings = (Map<?, ?>) body.get("settings");
    assertEquals(Arrays.asList(mapOf("groups", Arrays.asList("g1"), "role", mapOf("id", "rid", "name", "Role"))),
        settings.get("groupsMapping"));
    assertEquals(Arrays.asList("Role"), settings.get("defaultSSORoles"));
    assertFalse(settings.containsKey("replaceDefaultSSORoles"));
    assertEquals(Arrays.asList(mapOf("groups", Arrays.asList("g1"), "roleName", "Role")),
        settings.get("roleMappings"));
    assertEquals("okta", settings.get("providerID"));
    assertEquals("scim", settings.get("scimProviderID"));
    assertEquals(true, settings.get("usePkce"));
    assertEquals(Collections.emptyList(), settings.get("defaultFgaRelations"));
    assertEquals(true, settings.get("replaceDefaultFgaRelations"));

    request = captureRequest("{}", () -> service.configureOIDCSettings("t1",
        new SSOOIDCSettings("n", "cid", null, null, "https://idp.com/auth", "https://idp.com/token", null, null, null,
            null, null, null, null, null, null), null));
    body = requestBody(request);
    assertFalse(body.containsKey("ssoId"));
    assertEquals(mapOf("name", "n", "clientId", "cid", "authUrl", "https://idp.com/auth",
        "tokenUrl", "https://idp.com/token"), body.get("settings"));
  }

  @Test
  void testDeleteSettingsWithSsoId() throws Exception {
    SsoService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteSettings("t1", "sso1"));
    assertEquals("DELETE", request.getMethod());
    assertEquals("/v1/mgmt/sso/settings", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("tenantId", Arrays.asList("t1"), "ssoId", Arrays.asList("sso1")),
        UriUtils.splitQuery(request.getUri().toURL()));
    request = captureRequest("{}", () -> service.deleteSettings("t1"));
    assertEquals(mapOf("tenantId", Arrays.asList("t1")), UriUtils.splitQuery(request.getUri().toURL()));
  }

  @Test
  void testConfigureAuthType() throws Exception {
    SsoService service = mgmtKeyService();
    assertInvalid("TenantId", () -> service.configureAuthType("", TenantAuthType.SAML, null));
    assertInvalid("authType", () -> service.configureAuthType("t1", null, null));
    ClassicHttpRequest request = captureRequest("{}",
        () -> service.configureAuthType("t1", TenantAuthType.NONE, "sso1"));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/settings/authtype", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("tenantId", "t1", "authType", "none", "ssoId", "sso1"), requestBody(request));
    request = captureRequest("{}", () -> service.configureAuthType("t1", TenantAuthType.OIDC, null));
    assertEquals(mapOf("tenantId", "t1", "authType", "oidc"), requestBody(request));
  }

  @Test
  void testNewSettings() throws Exception {
    SsoService service = mgmtKeyService();
    assertInvalid("TenantId", () -> service.newSettings("", "sso1", "Name"));
    assertInvalid("displayName", () -> service.newSettings("t1", "sso1", ""));
    AtomicReference<SSOTenantSettingsResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"tenant\":{\"id\":\"t1\"},\"ssoId\":\"sso1\",\"name\":\"Name\","
        + "\"authenticationOnly\":true,\"jitDisabled\":false,\"oidc\":{\"name\":\"n\",\"usePkce\":true},"
        + "\"saml\":{\"idpEntityId\":\"e\",\"defaultSSORoles\":[\"r1\"],\"groupsPriority\":[\"g1\"],"
        + "\"fgaMappings\":{\"g1\":{\"relations\":[{\"resource\":\"d\",\"relationDefinition\":\"o\","
        + "\"namespace\":\"doc\"}]}},\"providerID\":\"p\",\"scimProviderID\":\"s\","
        + "\"configFGATenantIDResourcePrefix\":\"pre\",\"configFGATenantIDResourceSuffix\":\"suf\","
        + "\"idpAdditionalCertificates\":[\"c\"],\"lastSuccessTestTime\":1600000000,\"disableSignRequest\":true,"
        + "\"defaultFgaRelations\":[{\"resource\":\"d\",\"relationDefinition\":\"v\",\"namespace\":\"doc\"}],"
        + "\"singleLogoutEnabled\":true,\"idpSingleLogoutUrl\":\"islo\",\"spSingleLogoutUrl\":\"sslo\"}}",
        () -> res.set(service.newSettings("t1", "sso1", "Name")));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/settings/new", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("tenantId", "t1", "displayName", "Name", "ssoId", "sso1"), requestBody(request));
    SSOTenantSettingsResponse resp = res.get();
    assertEquals("t1", resp.getTenant().getId());
    assertEquals("sso1", resp.getSsoId());
    assertEquals("Name", resp.getName());
    assertTrue(resp.getAuthenticationOnly());
    assertFalse(resp.getJitDisabled());
    assertTrue(resp.getOidc().getUsePkce());
    SSOSAMLSettingsResponse saml = resp.getSaml();
    assertEquals(Arrays.asList("r1"), saml.getDefaultSSORoles());
    assertEquals(Arrays.asList("g1"), saml.getGroupsPriority());
    assertEquals("o", saml.getFgaMappings().get("g1").getRelations().get(0).getRelationDefinition());
    assertEquals("p", saml.getProviderID());
    assertEquals("s", saml.getScimProviderID());
    assertEquals("pre", saml.getConfigFGATenantIDResourcePrefix());
    assertEquals("suf", saml.getConfigFGATenantIDResourceSuffix());
    assertEquals(Arrays.asList("c"), saml.getIdpAdditionalCertificates());
    assertEquals(1600000000, saml.getLastSuccessTestTime());
    assertTrue(saml.getDisableSignRequest());
    assertEquals("v", saml.getDefaultFgaRelations().get(0).getRelationDefinition());
    assertTrue(saml.getSingleLogoutEnabled());
    assertEquals("islo", saml.getIdpSingleLogoutUrl());
    assertEquals("sslo", saml.getSpSingleLogoutUrl());

    request = captureRequest("{}", () -> service.newSettings("t1", null, "Name"));
    assertEquals(mapOf("tenantId", "t1", "displayName", "Name"), requestBody(request));
  }

  @Test
  void testLoadXAASettings() throws Exception {
    SsoService service = mgmtKeyService();
    assertInvalid("TenantId", () -> service.loadXAASettings("", "sso1"));
    AtomicReference<XAASettingsResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(XAA_JSON, () -> res.set(service.loadXAASettings("t1", "sso1")));
    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/sso/xaa/settings", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("tenantId", Arrays.asList("t1"), "ssoId", Arrays.asList("sso1")),
        UriUtils.splitQuery(request.getUri().toURL()));
    assertXAASettings(res.get());
    request = captureRequest("{}", () -> service.loadXAASettings("t1", null));
    assertEquals(mapOf("tenantId", Arrays.asList("t1")), UriUtils.splitQuery(request.getUri().toURL()));
  }

  @Test
  void testLoadAllXAASettings() throws Exception {
    SsoService service = mgmtKeyService();
    assertInvalid("TenantId", () -> service.loadAllXAASettings(""));
    AtomicReference<XAAAllSettingsResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"XAASettings\":[" + XAA_JSON + "]}",
        () -> res.set(service.loadAllXAASettings("t1")));
    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/sso/xaa/settings/all", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("tenantId", Arrays.asList("t1")), UriUtils.splitQuery(request.getUri().toURL()));
    assertEquals(1, res.get().getXaaSettings().size());
    assertXAASettings(res.get().getXaaSettings().get(0));
  }

  @Test
  void testConfigureXAASettings() throws Exception {
    SsoService service = mgmtKeyService();
    assertInvalid("request", () -> service.configureXAASettings(null));
    assertInvalid("TenantId", () -> service.configureXAASettings(XAASettingsRequest.builder().build()));
    Map<String, JWTBearerIssuerSettings> issuers = new HashMap<>();
    issuers.put("https://idp.com", JWTBearerIssuerSettings.builder().jwksUri("https://idp.com/jwks")
        .signAlgorithm(JWTBearerSignAlgorithm.ES256).jitDisabled(true)
        .attributeMapping(AttributeMapping.builder().email("mail").build()).build());
    ClassicHttpRequest request = captureRequest("{}", () -> service.configureXAASettings(XAASettingsRequest.builder()
        .tenantId("t1").ssoId("sso1").enabled(true)
        .settings(JWTBearerSettings.builder().issuers(issuers).jwtBearerGrantTypeAudienceToUse("aud").build())
        .roleMappings(Arrays.asList(new RoleMapping(Arrays.asList("g1"), "Role")))
        .defaultSSORoles(Arrays.asList("Role")).groupsPriority(Arrays.asList("g1")).groupPriorityEnabled(true)
        .allowOverrideRoles(false).providerID("okta").authenticationOnly(false)
        .defaultFgaRelations(Collections.emptyList())
        .build()));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/xaa/settings", new URI(request.getRequestUri()).getPath());
    Map<?, ?> body = requestBody(request);
    assertEquals("t1", body.get("tenantId"));
    assertEquals("sso1", body.get("ssoId"));
    assertEquals(true, body.get("enabled"));
    assertEquals(mapOf("issuers", mapOf("https://idp.com", mapOf("jwksUri", "https://idp.com/jwks",
        "signAlgorithm", "ES256", "jitDisabled", true, "attributeMapping", mapOf("email", "mail"))),
        "jwtBearerGrantTypeAudienceToUse", "aud"), body.get("settings"));
    assertEquals(Arrays.asList(mapOf("groups", Arrays.asList("g1"), "roleName", "Role")), body.get("roleMappings"));
    assertEquals(Arrays.asList("Role"), body.get("defaultSSORoles"));
    assertEquals(Arrays.asList("g1"), body.get("groupsPriority"));
    assertEquals(true, body.get("groupPriorityEnabled"));
    assertEquals(false, body.get("allowOverrideRoles"));
    assertEquals("okta", body.get("providerID"));
    assertEquals(false, body.get("authenticationOnly"));
    assertEquals(Collections.emptyList(), body.get("defaultFgaRelations"));
    assertEquals(true, body.get("replaceDefaultFgaRelations"));
    assertFalse(body.containsKey("fgaMappings"));
  }

  @Test
  void testDeleteXAASettings() throws Exception {
    SsoService service = mgmtKeyService();
    assertInvalid("TenantId", () -> service.deleteXAASettings("", "sso1"));
    ClassicHttpRequest request = captureRequest("{}", () -> service.deleteXAASettings("t1", "sso1"));
    assertEquals("DELETE", request.getMethod());
    assertEquals("/v1/mgmt/sso/xaa/settings", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("tenantId", Arrays.asList("t1"), "ssoId", Arrays.asList("sso1")),
        UriUtils.splitQuery(request.getUri().toURL()));
    request = captureRequest("{}", () -> service.deleteXAASettings("t1", ""));
    assertEquals(mapOf("tenantId", Arrays.asList("t1")), UriUtils.splitQuery(request.getUri().toURL()));
  }

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";
  private static final String XAA_JSON = "{\"ssoId\":\"sso1\",\"enabled\":true,\"settings\":{\"issuers\":"
      + "{\"https://idp.com\":{\"jwksUri\":\"https://idp.com/jwks\",\"signAlgorithm\":\"RS256\","
      + "\"userInfoUri\":\"https://idp.com/ui\",\"externalIdFieldName\":\"sub\",\"jitDisabled\":true,"
      + "\"attributeMapping\":{\"email\":\"mail\"}}},\"jwtBearerGrantTypeAudienceToUse\":\"aud\","
      + "\"jwtBearerGrantTypeScopeToUse\":\"scope\",\"jwtBearerGrantTypeCustomClaimsToUse\":\"claims\"},"
      + "\"groupsMapping\":[{\"role\":{\"id\":\"rid\",\"name\":\"Role\"},\"groups\":[\"g1\"]}],"
      + "\"defaultSSORoles\":[\"Role\"],\"fgaMappings\":{\"g1\":{\"relations\":[{\"resource\":\"d\","
      + "\"relationDefinition\":\"o\",\"namespace\":\"doc\"}]}},\"groupsPriority\":[\"g1\"],"
      + "\"groupPriorityEnabled\":true,\"allowOverrideRoles\":false,\"providerID\":\"okta\",\"audience\":\"aud1\","
      + "\"defaultFgaRelations\":[{\"resource\":\"d\",\"relationDefinition\":\"v\",\"namespace\":\"doc\"}]}";

  private static void assertXAASettings(XAASettingsResponse xaa) {
    assertEquals("sso1", xaa.getSsoId());
    assertTrue(xaa.getEnabled());
    JWTBearerIssuerSettings issuer = xaa.getSettings().getIssuers().get("https://idp.com");
    assertEquals("https://idp.com/jwks", issuer.getJwksUri());
    assertEquals(JWTBearerSignAlgorithm.RS256, issuer.getSignAlgorithm());
    assertEquals("https://idp.com/ui", issuer.getUserInfoUri());
    assertEquals("sub", issuer.getExternalIdFieldName());
    assertTrue(issuer.getJitDisabled());
    assertEquals("mail", issuer.getAttributeMapping().getEmail());
    assertEquals("aud", xaa.getSettings().getJwtBearerGrantTypeAudienceToUse());
    assertEquals("scope", xaa.getSettings().getJwtBearerGrantTypeScopeToUse());
    assertEquals("claims", xaa.getSettings().getJwtBearerGrantTypeCustomClaimsToUse());
    assertEquals("Role", xaa.getGroupsMapping().get(0).getRole().getName());
    assertEquals(Arrays.asList("g1"), xaa.getGroupsMapping().get(0).getGroups());
    assertEquals(Arrays.asList("Role"), xaa.getDefaultSSORoles());
    assertEquals("o", xaa.getFgaMappings().get("g1").getRelations().get(0).getRelationDefinition());
    assertEquals(Arrays.asList("g1"), xaa.getGroupsPriority());
    assertTrue(xaa.getGroupPriorityEnabled());
    assertFalse(xaa.getAllowOverrideRoles());
    assertEquals("okta", xaa.getProviderID());
    assertEquals("aud1", xaa.getAudience());
    assertEquals("v", xaa.getDefaultFgaRelations().get(0).getRelationDefinition());
  }

  private SsoService mgmtKeyService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getSsoService();
  }

  // Runs the call against a mocked HTTP client and returns the request it sent.
  private ClassicHttpRequest captureRequest(String responseBody, Runnable call) throws IOException {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, responseBody);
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

  private static SSOSAMLSettings.SSOSAMLSettingsBuilder samlSettings() {
    return SSOSAMLSettings.builder().idpUrl("https://idp.com").entityId("entityId").idpCert("idpCert");
  }

  private static SSOSAMLSettingsByMetadata.SSOSAMLSettingsByMetadataBuilder samlSettingsByMetadata() {
    return SSOSAMLSettingsByMetadata.builder().idpMetadataUrl("https://idp.com/md");
  }

  // Runs configure against a mocked HTTP client and returns the "settings" object of the JSON body it sent.
  private Map<?, ?> sentSAMLSettings(String path, Runnable configure) throws IOException {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, "{}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      configure.run();
    }
    ClassicHttpRequest request = captor.getValue();
    assertTrue(request.getRequestUri().endsWith(path));
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    Map<?, ?> body = new ObjectMapper().readValue(bs.toByteArray(), Map.class);
    assertEquals("t1", body.get("tenantId"));
    return (Map<?, ?>) body.get("settings");
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private CloseableHttpClient mockHttpClient(ArgumentCaptor<ClassicHttpRequest> captor, String responseBody)
      throws IOException {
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
    return httpClient;
  }
  
  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycleOIDC() {
    String name = TestUtils.getRandomName("t-");
    String tenantId = tenantService.create(name, Arrays.asList(name + ".com", name + "1.com"));
    assertThat(tenantId).isNotBlank();
    ssoService.configureOIDCSettings(tenantId, SSOOIDCSettings.builder()
        .jwksUrl("https://" + name + ".com/jwks")
        .authUrl("https://" + name + ".com/auth")
        .callbackDomain(name + ".com")
        .clientId("xxx")
        .clientSecret("yyy")
        .grantType("implicit")
        .issuer("i")
        .name(name)
        .redirectUrl("https://" + name + ".com/r")
        .tokenUrl("https://" + name + ".com/t")
        .userDataUrl("https://" + name + ".com/ud")
        .userAttrMapping(OIDCAttributeMapping.builder()
            .loginId("loginId")
            .email("email")
            .username("username")
            .name("name")
            .build())
        .build(), null);
    SSOTenantSettingsResponse resp = ssoService.loadSettings(tenantId);
    assertEquals(tenantId, resp.getTenant().getId());
    assertThat(Arrays.asList(name + ".com", name + "1.com")).containsExactly(name + ".com", name + "1.com");
    assertEquals(name, resp.getTenant().getName());
    assertEquals("https://" + name + ".com/jwks", resp.getOidc().getJwksUrl());
    assertEquals("https://" + name + ".com/auth", resp.getOidc().getAuthUrl());
    assertEquals(name + ".com", resp.getOidc().getCallbackDomain());
    assertEquals("xxx", resp.getOidc().getClientId());
    assertEquals("implicit", resp.getOidc().getGrantType());
    assertEquals("i", resp.getOidc().getIssuer());
    assertEquals(name, resp.getOidc().getName());
    assertEquals("https://" + name + ".com/r", resp.getOidc().getRedirectUrl());
    assertEquals("https://" + name + ".com/t", resp.getOidc().getTokenUrl());
    assertEquals("https://" + name + ".com/ud", resp.getOidc().getUserDataUrl());
    ssoService.deleteSettings(tenantId);
    tenantService.delete(tenantId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycleSAML() {
    String name = TestUtils.getRandomName("t-");
    String tenantId = tenantService.create(name, Arrays.asList(name + ".com", name + "1.com"));
    assertThat(tenantId).isNotBlank();
    SSOTenantSettingsResponse beforeUpdateResp = ssoService.loadSettings(tenantId);
    assertEquals(tenantId, beforeUpdateResp.getTenant().getId());
    String encryptCert = beforeUpdateResp.getSaml().getSpCertificate();
    assertThat(encryptCert).isNotBlank();
    String signCert = beforeUpdateResp.getSaml().getSpSignCertificate();
    assertThat(signCert).isNotBlank();
    final String unspecifiedFormat = "urn:oasis:names:tc:SAML:1.1:nameid-format:unspecified";
    ssoService.configureSAMLSettings(tenantId, SSOSAMLSettings.builder()
        .attributeMapping(AttributeMapping.builder()
            .email("email")
            .name("name")
            .build())
        .entityId("entityId")
        .idpCert("idpCert")
        .idpUrl("https://" + name + ".com")
        .spEncryptionKey(TestUtils.MOCK_PRIVATE_KEY_STRING)
        .spSignKey(TestUtils.MOCK_PRIVATE_KEY_STRING)
        .subjectNameIdFormat(unspecifiedFormat)
        .spACSUrl("https://spacsurl.com")
        .spEntityId("spEntityId")
        .build(), "https://" + name + ".com", null);
    SSOTenantSettingsResponse resp = ssoService.loadSettings(tenantId);
    assertEquals(tenantId, resp.getTenant().getId());
    assertThat(Arrays.asList(name + ".com", name + "1.com")).containsExactly(name + ".com", name + "1.com");
    assertEquals(name, resp.getTenant().getName());
    assertEquals("entityId", resp.getSaml().getIdpEntityId());
    assertEquals("idpCert", resp.getSaml().getIdpCertificate());
    assertEquals("https://" + name + ".com", resp.getSaml().getIdpSSOUrl());
    assertEquals("https://" + name + ".com", resp.getSaml().getRedirectUrl());
    String newEncryptCert = resp.getSaml().getSpCertificate();
    assertThat(newEncryptCert).isNotBlank();
    assertThat(newEncryptCert).isNotEqualTo(encryptCert);
    String newSignCert = resp.getSaml().getSpSignCertificate();
    assertThat(signCert).isNotBlank();
    assertThat(newSignCert).isNotEqualTo(signCert);
    assertThat(unspecifiedFormat).isEqualTo(resp.getSaml().getSubjectNameIdFormat());
    assertEquals("https://spacsurl.com", resp.getSaml().getSpACSUrl());
    assertEquals("spEntityId", resp.getSaml().getSpEntityId());
    ssoService.deleteSettings(tenantId);
    tenantService.delete(tenantId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycleSAMLMetadata() {
    String name = TestUtils.getRandomName("t-");
    String tenantId = tenantService.create(name, Arrays.asList(name + ".com", name + "1.com"));
    assertThat(tenantId).isNotBlank();
    SSOTenantSettingsResponse beforeUpdateResp = ssoService.loadSettings(tenantId);
    assertEquals(tenantId, beforeUpdateResp.getTenant().getId());
    String encryptCert = beforeUpdateResp.getSaml().getSpCertificate();
    assertThat(encryptCert).isNotBlank();
    String signCert = beforeUpdateResp.getSaml().getSpSignCertificate();
    assertThat(signCert).isNotBlank();
    String roleName = TestUtils.getRandomName("rt-").substring(0, 20);
    rolesService.create(roleName, tenantId, "ttt", null);
    final String unspecifiedFormat = "urn:oasis:names:tc:SAML:1.1:nameid-format:unspecified";
    ssoService.configureSAMLSettingsByMetadata(tenantId, SSOSAMLSettingsByMetadata.builder()
        .attributeMapping(AttributeMapping.builder()
            .email("email")
            .name("name")
            .build())
        .idpMetadataUrl("https://" + name + ".com/md")
        .roleMappings(Arrays.asList(RoleMapping.builder().groups(Arrays.asList("a", "b")).roleName(roleName).build()))
        .spEncryptionKey(TestUtils.MOCK_PRIVATE_KEY_STRING)
        .spSignKey(TestUtils.MOCK_PRIVATE_KEY_STRING)
        .subjectNameIdFormat(unspecifiedFormat)
        .build(), "https://" + name + ".com", null);
    SSOTenantSettingsResponse resp = ssoService.loadSettings(tenantId);
    assertEquals(tenantId, resp.getTenant().getId());
    assertThat(Arrays.asList(name + ".com", name + "1.com")).containsExactly(name + ".com", name + "1.com");
    assertEquals(name, resp.getTenant().getName());
    assertEquals("https://" + name + ".com/md", resp.getSaml().getIdpMetadataUrl());
    List<GroupsMapping> groupsMapping = resp.getSaml().getGroupsMapping();
    assertNotNull(groupsMapping);
    assertThat(groupsMapping).hasSize(1);
    assertThat(groupsMapping.get(0).getRole().getId()).isNotBlank();
    String newEncryptCert = resp.getSaml().getSpCertificate();
    assertThat(newEncryptCert).isNotBlank();
    assertThat(newEncryptCert).isNotEqualTo(encryptCert);
    String newSignCert = resp.getSaml().getSpSignCertificate();
    assertThat(signCert).isNotBlank();
    assertThat(newSignCert).isNotEqualTo(signCert);
    assertThat(unspecifiedFormat).isEqualTo(resp.getSaml().getSubjectNameIdFormat());
    ssoService.deleteSettings(tenantId);
    tenantService.delete(tenantId);
  }
}
