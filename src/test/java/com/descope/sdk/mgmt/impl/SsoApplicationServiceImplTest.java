package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThat;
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

import com.descope.enums.JWTBearerSignAlgorithm;
import com.descope.enums.SSOAppAudience;
import com.descope.enums.SSOAppClaimTokenTarget;
import com.descope.enums.SSOAppClientType;
import com.descope.enums.SSOAppLogoutPropagation;
import com.descope.enums.SSOAppNoScopeBehavior;
import com.descope.enums.SSOAppSignatureAlgorithm;
import com.descope.enums.SSOAppSingleLogoutBinding;
import com.descope.enums.SSOAppSingleLogoutScope;
import com.descope.enums.SSOAppTimeUnit;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.customattributes.CreateCustomAttributesRequest;
import com.descope.model.customattributes.CustomAttribute;
import com.descope.model.customattributes.CustomAttributeOption;
import com.descope.model.customattributes.CustomAttributesResponse;
import com.descope.model.customattributes.DeleteCustomAttributesRequest;
import com.descope.model.sso.JWTBearerIssuerSettings;
import com.descope.model.sso.JWTBearerSettings;
import com.descope.model.ssoapp.OIDCApplicationRequest;
import com.descope.model.ssoapp.SAMLApplicationRequest;
import com.descope.model.ssoapp.SAMLIDPAttributeMappingInfo;
import com.descope.model.ssoapp.SSOAppServiceAccountRole;
import com.descope.model.ssoapp.SSOAppSessionSettings;
import com.descope.model.ssoapp.SSOApplication;
import com.descope.model.ssoapp.SSOApplicationAddSecretResponse;
import com.descope.model.ssoapp.SSOApplicationOIDCSettings;
import com.descope.model.ssoapp.SSOApplicationSAMLSettings;
import com.descope.model.ssoapp.SSOApplicationSecretMeta;
import com.descope.model.ssoapp.WSFedApplicationRequest;
import com.descope.model.ssoapp.WellKnownCustomization;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.SsoApplicationService;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class SsoApplicationServiceImplTest {

  private SsoApplicationService ssoApplicationService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.ssoApplicationService = ManagementServiceBuilder.buildServices(client).getSsoApplicationService();
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycleOIDC() {
    String name = TestUtils.getRandomName("a-");
    String id = ssoApplicationService.createOIDCApplication(OIDCApplicationRequest.builder()
        .name(name)
        .description("test")
        .enabled(true)
        .build());
    assertThat(id).isNotBlank();
    SSOApplication app = ssoApplicationService.load(id);
    assertEquals(name, app.getName());
    assertEquals("test", app.getDescription());
    assertEquals("oidc", app.getAppType());
    ssoApplicationService.updateOIDCApplication(OIDCApplicationRequest.builder()
        .name(name + "1")
        .description("test1")
        .enabled(false)
        .id(id)
        .build());
    List<SSOApplication> apps = ssoApplicationService.loadAll();
    boolean found = false;
    for (SSOApplication a : apps) {
      if (a.getId().equals(id)) {
        found = true;
        assertEquals("test1", a.getDescription());
        assertEquals(name + "1", a.getName());
        assertFalse(a.getEnabled());
      }
    }
    assertTrue(found);
    ssoApplicationService.delete(id);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycleSAML() {
    String name = TestUtils.getRandomName("a-");
    String id = ssoApplicationService.createSAMLApplication(SAMLApplicationRequest.builder()
        .name(name)
        .description("test")
        .enabled(true)
        .build());
    assertThat(id).isNotBlank();
    SSOApplication app = ssoApplicationService.load(id);
    assertEquals(name, app.getName());
    assertEquals("test", app.getDescription());
    assertEquals("saml", app.getAppType());
    ssoApplicationService.updateSAMLApplication(SAMLApplicationRequest.builder()
        .name(name + "1")
        .description("test1")
        .enabled(false)
        .id(id)
        .build());
    List<SSOApplication> apps = ssoApplicationService.loadAll();
    boolean found = false;
    for (SSOApplication a : apps) {
      if (a.getId().equals(id)) {
        found = true;
        assertEquals("test1", a.getDescription());
        assertEquals(name + "1", a.getName());
        assertFalse(a.getEnabled());
      }
    }
    assertTrue(found);
    ssoApplicationService.delete(id);
  }

  @Test
  void testCreateWSFedApplication() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    assertInvalid("appRequest", () -> service.createWSFedApplication(null));
    assertInvalid("appRequest.Name", () -> service.createWSFedApplication(WSFedApplicationRequest.builder().build()));
    AtomicReference<String> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"id\":\"app1\"}", () -> res.set(service.createWSFedApplication(
        WSFedApplicationRequest.builder()
            .name("n").realm("urn:realm").replyUrl("https://rp.com/reply")
            .replyAllowedCallbacks(Arrays.asList("https://rp.com/*"))
            .attributeMapping(Arrays.asList(new SAMLIDPAttributeMappingInfo("email", "attribute", "mail")))
            .customAttributes(mapOf("tier", "gold")).darkLogo("dl").assignedRoleIds(Arrays.asList("r1"))
            .build())));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/idp/app/wsfed/create", new URI(request.getRequestUri()).getPath());
    Map<?, ?> body = requestBody(request);
    assertEquals("n", body.get("name"));
    assertEquals("urn:realm", body.get("realm"));
    assertEquals("https://rp.com/reply", body.get("replyUrl"));
    assertEquals(Arrays.asList("https://rp.com/*"), body.get("replyAllowedCallbacks"));
    assertEquals(mapOf("name", "email", "type", "attribute", "value", "mail"),
        ((List<?>) body.get("attributeMapping")).get(0));
    assertEquals(mapOf("tier", "gold"), body.get("customAttributes"));
    assertEquals("dl", body.get("darkLogo"));
    assertEquals(Arrays.asList("r1"), body.get("assignedRoleIds"));
    assertFalse(body.containsKey("id"));
    assertFalse(body.containsKey("enabled"));
    assertEquals("app1", res.get());
  }

  @Test
  void testUpdateWSFedApplication() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    assertInvalid("appRequest", () -> service.updateWSFedApplication(null));
    assertInvalid("appRequest.Id",
        () -> service.updateWSFedApplication(WSFedApplicationRequest.builder().name("n").build()));
    assertInvalid("appRequest.Name",
        () -> service.updateWSFedApplication(WSFedApplicationRequest.builder().id("app1").build()));
    ClassicHttpRequest request = captureRequest("{}", () -> service.updateWSFedApplication(
        WSFedApplicationRequest.builder().id("app1").name("n").enabled(false).build()));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/idp/app/wsfed/update", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("id", "app1", "name", "n", "enabled", false), requestBody(request));
  }

  @Test
  void testGetApplicationSecretByName() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    assertInvalid("id", () -> service.getApplicationSecret("", "s1"));
    AtomicReference<String> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"cleartext\":\"secret\"}",
        () -> res.set(service.getApplicationSecret("app1", "s1")));
    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/sso/idp/app/secret", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("id", Arrays.asList("app1"), "secretName", Arrays.asList("s1")),
        UriUtils.splitQuery(request.getUri().toURL()));
    assertEquals("secret", res.get());

    request = captureRequest("{\"cleartext\":\"secret\"}", () -> service.getApplicationSecret("app1"));
    assertEquals(mapOf("id", Arrays.asList("app1")), UriUtils.splitQuery(request.getUri().toURL()));
  }

  @Test
  void testAddApplicationSecret() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    assertInvalid("appId", () -> service.addApplicationSecret("", "s1", null));
    assertInvalid("name", () -> service.addApplicationSecret("app1", "", null));
    AtomicReference<SSOApplicationAddSecretResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"meta\":{\"id\":\"sid\",\"name\":\"s1\",\"status\":\"active\","
        + "\"expireTime\":1700000000,\"createdTime\":1600000000},\"cleartext\":\"secret\"}",
        () -> res.set(service.addApplicationSecret("app1", "s1", 1700000000)));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/idp/app/secret/add", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("appId", "app1", "name", "s1", "expireTime", 1700000000), requestBody(request));
    assertEquals("secret", res.get().getCleartext());
    SSOApplicationSecretMeta meta = res.get().getMeta();
    assertEquals("sid", meta.getId());
    assertEquals("s1", meta.getName());
    assertEquals("active", meta.getStatus());
    assertEquals(1700000000, meta.getExpireTime());
    assertEquals(1600000000, meta.getCreatedTime());

    request = captureRequest("{}", () -> service.addApplicationSecret("app1", "s1", null));
    assertEquals(mapOf("appId", "app1", "name", "s1"), requestBody(request));
  }

  @Test
  void testRevokeApplicationSecret() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    assertInvalid("appId", () -> service.revokeApplicationSecret("", "s1"));
    assertInvalid("name", () -> service.revokeApplicationSecret("app1", ""));
    AtomicReference<List<SSOApplicationSecretMeta>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"secrets\":[{\"id\":\"sid2\",\"name\":\"s2\",\"status\":\"active\","
        + "\"expireTime\":0,\"createdTime\":1600000000}]}",
        () -> res.set(service.revokeApplicationSecret("app1", "s1")));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/idp/app/secret/revoke", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("appId", "app1", "name", "s1"), requestBody(request));
    assertEquals(1, res.get().size());
    assertEquals("sid2", res.get().get(0).getId());
    assertEquals("s2", res.get().get(0).getName());
    assertEquals(0, res.get().get(0).getExpireTime());
  }

  @Test
  void testLoadCustomAttributes() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    AtomicReference<CustomAttributesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(CUSTOM_ATTRIBUTES_JSON,
        () -> res.set(service.loadCustomAttributes()));
    assertEquals("GET", request.getMethod());
    assertEquals("/v1/mgmt/sso/idp/app/customattributes", new URI(request.getRequestUri()).getPath());
    assertCustomAttributes(res.get());
  }

  @Test
  void testCreateCustomAttributes() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    assertInvalid("Request", () -> service.createCustomAttributes(null));
    assertInvalid("attributes", () -> service.createCustomAttributes(new CreateCustomAttributesRequest()));
    assertInvalid("attributes", () -> service.createCustomAttributes(
        new CreateCustomAttributesRequest(Collections.emptyList())));
    assertInvalid("attribute name", () -> service.createCustomAttributes(
        new CreateCustomAttributesRequest(Arrays.asList(CustomAttribute.builder().type(1).build()))));
    AtomicReference<CustomAttributesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(CUSTOM_ATTRIBUTES_JSON,
        () -> res.set(service.createCustomAttributes(new CreateCustomAttributesRequest(Arrays.asList(
            CustomAttribute.builder().name("tier").type(4).displayName("Tier")
                .options(Arrays.asList(new CustomAttributeOption("gold", "Gold")))
                .viewPermissions(Arrays.asList("p1")).editPermissions(Arrays.asList("p2")).defaultValue("gold")
                .build())))));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/idp/app/customattribute/create", new URI(request.getRequestUri()).getPath());
    Map<?, ?> attr = (Map<?, ?>) ((List<?>) requestBody(request).get("attributes")).get(0);
    assertEquals("tier", attr.get("name"));
    assertEquals(4, attr.get("type"));
    assertEquals("Tier", attr.get("displayName"));
    assertEquals(Arrays.asList(mapOf("value", "gold", "label", "Gold")), attr.get("options"));
    assertEquals(Arrays.asList("p1"), attr.get("viewPermissions"));
    assertEquals(Arrays.asList("p2"), attr.get("editPermissions"));
    assertEquals("gold", attr.get("defaultValue"));
    assertCustomAttributes(res.get());
  }

  @Test
  void testDeleteCustomAttributes() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    assertInvalid("Request", () -> service.deleteCustomAttributes(null));
    assertInvalid("names", () -> service.deleteCustomAttributes(new DeleteCustomAttributesRequest()));
    AtomicReference<CustomAttributesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(CUSTOM_ATTRIBUTES_JSON,
        () -> res.set(service.deleteCustomAttributes(new DeleteCustomAttributesRequest(Arrays.asList("old")))));
    assertEquals("POST", request.getMethod());
    assertEquals("/v1/mgmt/sso/idp/app/customattribute/delete", new URI(request.getRequestUri()).getPath());
    assertEquals(mapOf("names", Arrays.asList("old")), requestBody(request));
    assertCustomAttributes(res.get());
  }

  @Test
  void testCreateOIDCApplicationNewFields() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    // the constructor without the new fields sends none of them
    ClassicHttpRequest request = captureRequest("{\"id\":\"app1\"}", () -> service.createOIDCApplication(
        new OIDCApplicationRequest(null, "n", null, null, null, null, null)));
    assertEquals(mapOf("name", "n"), requestBody(request));

    Map<String, JWTBearerIssuerSettings> issuers = new HashMap<>();
    issuers.put("https://issuer.com", JWTBearerIssuerSettings.builder().jwksUri("https://issuer.com/jwks")
        .signAlgorithm(JWTBearerSignAlgorithm.RS256).build());
    request = captureRequest("{\"id\":\"app1\"}", () -> service.createOIDCApplication(OIDCApplicationRequest.builder()
        .name("n")
        .claims(Arrays.asList("email"))
        .backChannelLogoutUrl("https://app.com/bcl")
        .jwtBearerSettings(JWTBearerSettings.builder().issuers(issuers).build())
        .sessionSettings(SSOAppSessionSettings.builder().enabled(true).sessionTokenExpiration(10)
            .sessionTokenExpirationUnit(SSOAppTimeUnit.MINUTES).build())
        .clientType(SSOAppClientType.CONFIDENTIAL)
        .approvedRedirectUrls(Arrays.asList("https://app.com/cb"))
        .forcePkce(true)
        .clientId("cid")
        .clientSecret("cs")
        .defaultAudience(SSOAppAudience.CLIENT_ID)
        .trustedAppsAudience(SSOAppAudience.of("future"))
        .customAttributes(mapOf("tier", "gold"))
        .serviceAccountRoles(Arrays.asList(new SSOAppServiceAccountRole("app2", Arrays.asList("r1"))))
        .logoutPropagation(SSOAppLogoutPropagation.ALL_APPS)
        .notifyOnForceLogout(false)
        .noScopeBehavior(SSOAppNoScopeBehavior.GRANT_DEFAULT_SCOPES)
        .defaultScopes(Arrays.asList("openid", "profile"))
        .wellKnownCustomization(WellKnownCustomization.builder().version(5L).build())
        .build()));
    assertEquals("/v1/mgmt/sso/idp/app/oidc/create", new URI(request.getRequestUri()).getPath());
    Map<?, ?> body = requestBody(request);
    assertEquals(Arrays.asList("email"), body.get("claims"));
    assertEquals("https://app.com/bcl", body.get("backChannelLogoutUrl"));
    assertEquals(mapOf("issuers", mapOf("https://issuer.com",
        mapOf("jwksUri", "https://issuer.com/jwks", "signAlgorithm", "RS256"))), body.get("jwtBearerSettings"));
    assertEquals(mapOf("enabled", true, "sessionTokenExpiration", 10, "sessionTokenExpirationUnit", "minutes"),
        body.get("sessionSettings"));
    assertEquals("confidential", body.get("clientType"));
    assertEquals(Arrays.asList("https://app.com/cb"), body.get("approvedRedirectUrls"));
    assertEquals(true, body.get("forcePkce"));
    assertEquals("cid", body.get("clientId"));
    assertEquals("cs", body.get("clientSecret"));
    assertEquals("clientId", body.get("defaultAudience"));
    assertEquals("future", body.get("trustedAppsAudience"));
    assertEquals(mapOf("tier", "gold"), body.get("customAttributes"));
    assertEquals(Arrays.asList(mapOf("targetAppId", "app2", "roleIds", Arrays.asList("r1"))),
        body.get("serviceAccountRoles"));
    assertEquals("allApps", body.get("logoutPropagation"));
    assertEquals(false, body.get("notifyOnForceLogout"));
    assertEquals("grantDefaultScopes", body.get("noScopeBehavior"));
    assertEquals(Arrays.asList("openid", "profile"), body.get("defaultScopes"));
    assertEquals(mapOf("version", "5"), body.get("wellKnownCustomization"));
    assertFalse(body.containsKey("forceDpop"));
    assertFalse(body.containsKey("refreshTokenDisabled"));
  }

  @Test
  void testCreateSAMLApplicationNewFields() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    ClassicHttpRequest request = captureRequest("{\"id\":\"app1\"}", () -> service.createSAMLApplication(
        SAMLApplicationRequest.builder()
            .name("n")
            .errorRedirectUrl("https://app.com/error")
            .defaultSignatureAlgorithm(SSOAppSignatureAlgorithm.SHA256)
            .customAttributes(mapOf("tier", "gold"))
            .darkLogo("dl")
            .assignedRoleIds(Arrays.asList("r1"))
            .singleLogoutEnabled(true)
            .spSingleLogoutUrl("https://sp.com/slo")
            .spSingleLogoutBinding(SSOAppSingleLogoutBinding.POST)
            .singleLogoutPropagation(SSOAppLogoutPropagation.NONE)
            .singleLogoutScope(SSOAppSingleLogoutScope.ALL_SESSIONS)
            .notifyOnForceLogout(true)
            .build()));
    assertEquals("/v1/mgmt/sso/idp/app/saml/create", new URI(request.getRequestUri()).getPath());
    Map<?, ?> body = requestBody(request);
    assertEquals("https://app.com/error", body.get("errorRedirectUrl"));
    assertEquals("sha256", body.get("defaultSignatureAlgorithm"));
    assertEquals(mapOf("tier", "gold"), body.get("customAttributes"));
    assertEquals("dl", body.get("darkLogo"));
    assertEquals(Arrays.asList("r1"), body.get("assignedRoleIds"));
    assertEquals(true, body.get("singleLogoutEnabled"));
    assertEquals("https://sp.com/slo", body.get("spSingleLogoutUrl"));
    assertEquals("post", body.get("spSingleLogoutBinding"));
    assertEquals("none", body.get("singleLogoutPropagation"));
    assertEquals("allSessions", body.get("singleLogoutScope"));
    assertEquals(true, body.get("notifyOnForceLogout"));
  }

  @Test
  void testLoadNewFields() throws Exception {
    SsoApplicationService service = mgmtKeyService();
    AtomicReference<SSOApplication> res = new AtomicReference<>();
    captureRequest("{\"id\":\"app1\",\"name\":\"n\",\"appType\":\"wsfed\",\"templateId\":\"t1\","
        + "\"customSettings\":{\"loginPageUrl\":\"https://custom.com\"},"
        + "\"wsfedSettings\":{\"realm\":\"urn:realm\",\"replyUrl\":\"https://rp.com\",\"idpLogoutUrl\":\"lo\"},"
        + "\"trustedAppIds\":[\"app2\"],\"customAttributes\":{\"tier\":\"gold\",\"seats\":5},"
        + "\"serviceAccountRoles\":[{\"targetAppId\":\"app2\",\"roleIds\":[\"r1\"]}],\"createdTime\":1600000000,"
        + "\"darkLogo\":\"dl\",\"assignedRoleIds\":[\"r2\"],"
        + "\"samlSettings\":{\"idpInitiatedUrl\":\"iu\",\"errorRedirectUrl\":\"eu\","
        + "\"defaultSignatureAlgorithm\":\"sha256\",\"singleLogoutEnabled\":true,\"spSingleLogoutBinding\":\"soap\","
        + "\"singleLogoutPropagation\":\"allApps\",\"singleLogoutScope\":\"session\",\"notifyOnForceLogout\":true},"
        + "\"oidcSettings\":{\"clientId\":\"cid\",\"clientSecret\":\"\",\"clientType\":\"public\","
        + "\"defaultAudience\":\"\",\"trustedAppsAudience\":\"appId\",\"logoutPropagation\":\"future\","
        + "\"noScopeBehavior\":\"grantAllScopes\",\"forceDpop\":true,"
        + "\"scopeClaimMapping\":[{\"scope\":\"s\",\"claims\":{\"c\":\"v\"},"
        + "\"claimTargets\":{\"c\":{\"tokens\":[\"idToken\"]}}}],"
        + "\"mtlsClientAuthMethods\":{\"tlsClientAuth\":{\"credentials\":[{\"name\":\"c1\",\"createdAt\":1}]}},"
        + "\"wellKnownCustomization\":{\"version\":\"9007199254740993\",\"enabled\":true,"
        + "\"removedValues\":{\"k\":{\"values\":[\"v\"]}},\"scopesSupported\":{\"extra\":[\"e\"]}},"
        + "\"unknownField\":1}}", () -> res.set(service.load("app1")));
    SSOApplication app = res.get();
    assertEquals("t1", app.getTemplateId());
    assertEquals("https://custom.com", app.getCustomSettings().getLoginPageUrl());
    assertEquals("urn:realm", app.getWsfedSettings().getRealm());
    assertEquals("https://rp.com", app.getWsfedSettings().getReplyUrl());
    assertEquals("lo", app.getWsfedSettings().getIdpLogoutUrl());
    assertEquals(Arrays.asList("app2"), app.getTrustedAppIds());
    assertEquals("gold", app.getCustomAttributes().get("tier"));
    assertEquals(5, app.getCustomAttributes().get("seats"));
    assertEquals("app2", app.getServiceAccountRoles().get(0).getTargetAppId());
    assertEquals(1600000000, app.getCreatedTime());
    assertEquals("dl", app.getDarkLogo());
    assertEquals(Arrays.asList("r2"), app.getAssignedRoleIds());
    SSOApplicationSAMLSettings saml = app.getSamlSettings();
    assertEquals("iu", saml.getIdpInitiatedUrl());
    assertEquals("eu", saml.getErrorRedirectUrl());
    assertEquals(SSOAppSignatureAlgorithm.SHA256, saml.getDefaultSignatureAlgorithm());
    assertTrue(saml.getSingleLogoutEnabled());
    assertEquals(SSOAppSingleLogoutBinding.SOAP, saml.getSpSingleLogoutBinding());
    assertEquals(SSOAppLogoutPropagation.ALL_APPS, saml.getSingleLogoutPropagation());
    assertEquals(SSOAppSingleLogoutScope.SESSION, saml.getSingleLogoutScope());
    assertTrue(saml.getNotifyOnForceLogout());
    SSOApplicationOIDCSettings oidc = app.getOidcSettings();
    assertEquals("cid", oidc.getClientId());
    assertEquals(SSOAppClientType.PUBLIC, oidc.getClientType());
    assertNull(oidc.getDefaultAudience());
    assertEquals(SSOAppAudience.APP_ID, oidc.getTrustedAppsAudience());
    assertEquals("future", oidc.getLogoutPropagation().getValue());
    assertEquals(SSOAppNoScopeBehavior.GRANT_ALL_SCOPES, oidc.getNoScopeBehavior());
    assertTrue(oidc.getForceDpop());
    assertEquals("v", oidc.getScopeClaimMapping().get(0).getClaims().get("c"));
    assertEquals(Arrays.asList(SSOAppClaimTokenTarget.ID_TOKEN),
        oidc.getScopeClaimMapping().get(0).getClaimTargets().get("c").getTokens());
    assertEquals("c1", oidc.getMtlsClientAuthMethods().getTlsClientAuth().getCredentials().get(0).getName());
    assertEquals(9007199254740993L, oidc.getWellKnownCustomization().getVersion());
    assertEquals(Arrays.asList("v"), oidc.getWellKnownCustomization().getRemovedValues().get("k").getValues());
    assertEquals(Arrays.asList("e"), oidc.getWellKnownCustomization().getScopesSupported().getExtra());
  }

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";
  private static final String CUSTOM_ATTRIBUTES_JSON = "{\"data\":[{\"name\":\"tier\",\"type\":4,"
      + "\"displayName\":\"Tier\",\"options\":[{\"value\":\"gold\",\"label\":\"Gold\"}],"
      + "\"viewPermissions\":[\"p1\"],\"editPermissions\":[\"p2\"],\"defaultValue\":\"gold\"}],\"total\":\"1\"}";

  private static void assertCustomAttributes(CustomAttributesResponse res) {
    assertEquals(1, res.getTotal());
    CustomAttribute attr = res.getData().get(0);
    assertEquals("tier", attr.getName());
    assertEquals(4, attr.getType());
    assertEquals("Tier", attr.getDisplayName());
    assertEquals("gold", attr.getOptions().get(0).getValue());
    assertEquals("Gold", attr.getOptions().get(0).getLabel());
    assertEquals(Arrays.asList("p1"), attr.getViewPermissions());
    assertEquals(Arrays.asList("p2"), attr.getEditPermissions());
    assertEquals("gold", attr.getDefaultValue());
  }

  private SsoApplicationService mgmtKeyService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getSsoApplicationService();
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
}
