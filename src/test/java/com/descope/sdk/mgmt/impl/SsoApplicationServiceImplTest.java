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
import com.descope.enums.SAMLSignatureAlgorithm;
import com.descope.enums.SAMLSingleLogoutBinding;
import com.descope.enums.SAMLSingleLogoutScope;
import com.descope.enums.SSOAppAudience;
import com.descope.enums.SSOAppClientType;
import com.descope.enums.SSOAppLogoutPropagation;
import com.descope.enums.SSOAppNoScopeBehavior;
import com.descope.enums.SessionExpirationUnit;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.customattributes.CustomAttributeOption;
import com.descope.model.sso.JWTBearerIssuerSettings;
import com.descope.model.sso.JWTBearerSettings;
import com.descope.model.ssoapp.MTLSClientAuthCredential;
import com.descope.model.ssoapp.MTLSClientAuthMethods;
import com.descope.model.ssoapp.OIDCApplicationRequest;
import com.descope.model.ssoapp.SAMLApplicationRequest;
import com.descope.model.ssoapp.SAMLIDPAttributeMappingInfo;
import com.descope.model.ssoapp.SAMLIDPGroupsMappingInfo;
import com.descope.model.ssoapp.SAMLIDPRoleGroupMappingInfo;
import com.descope.model.ssoapp.SSOAppServiceAccountRole;
import com.descope.model.ssoapp.SSOApplication;
import com.descope.model.ssoapp.SSOApplicationAddSecretResponse;
import com.descope.model.ssoapp.SSOApplicationCustomAttribute;
import com.descope.model.ssoapp.SSOApplicationSecret;
import com.descope.model.ssoapp.SSOApplicationSessionSettings;
import com.descope.model.ssoapp.TLSClientAuth;
import com.descope.model.ssoapp.WSFedApplicationRequest;
import com.descope.model.ssoapp.WellKnownCustomization;
import com.descope.model.ssoapp.WellKnownValueDelta;
import com.descope.model.ssoapp.WellKnownValueList;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.SsoApplicationService;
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

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String SECRET_JSON = "{\"id\":\"s1\",\"name\":\"n1\",\"status\":\"active\","
      + "\"expireTime\":100,\"createdTime\":50}";
  private static final String ATTRIBUTE_JSON = "{\"name\":\"a1\",\"type\":4,\"displayName\":\"A1\","
      + "\"options\":[{\"value\":\"v\",\"label\":\"l\"}],\"viewPermissions\":[\"p1\"],\"editPermissions\":[\"p2\"],"
      + "\"editable\":true,\"defaultValue\":\"v\",\"unknownField\":1}";

  private static SsoApplicationService mockService() {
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

  private static void assertSecret(SSOApplicationSecret secret) {
    assertEquals("s1", secret.getId());
    assertEquals("n1", secret.getName());
    assertEquals("active", secret.getStatus());
    assertEquals(100, secret.getExpireTime());
    assertEquals(50, secret.getCreatedTime());
  }

  private static void assertAttribute(SSOApplicationCustomAttribute attribute) {
    assertEquals("a1", attribute.getName());
    assertEquals(4, attribute.getType());
    assertEquals("A1", attribute.getDisplayName());
    assertEquals("v", attribute.getOptions().get(0).getValue());
    assertEquals("l", attribute.getOptions().get(0).getLabel());
    assertEquals(Arrays.asList("p1"), attribute.getViewPermissions());
    assertEquals(Arrays.asList("p2"), attribute.getEditPermissions());
    assertTrue(attribute.getEditable());
    assertEquals("v", attribute.getDefaultValue());
  }

  private static List<SAMLIDPAttributeMappingInfo> attributeMapping() {
    return Collections.singletonList(SAMLIDPAttributeMappingInfo.builder().name("n").type("t").value("v").build());
  }

  private static List<SAMLIDPGroupsMappingInfo> groupsMapping() {
    return Collections.singletonList(SAMLIDPGroupsMappingInfo.builder().name("g").type("t").filterType("f")
        .value("v").roles(Collections.singletonList(SAMLIDPRoleGroupMappingInfo.builder().id("r1").name("R1")
            .build())).build());
  }

  @Test
  void testCreateOIDCApplicationNewFields() throws Exception {
    SsoApplicationService service = mockService();
    AtomicReference<String> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"id\":\"app1\"}",
        () -> res.set(service.createOIDCApplication(OIDCApplicationRequest.builder()
            .name("n")
            .claims(Arrays.asList("c1"))
            .backChannelLogoutUrl("https://app.com/bcl")
            .jwtBearerSettings(JWTBearerSettings.builder()
                .issuers(Collections.singletonMap("iss", JWTBearerIssuerSettings.builder()
                    .jwksUri("https://iss.com/jwks").signAlgorithm(JWTBearerSignAlgorithm.RS256).build()))
                .build())
            .sessionSettings(SSOApplicationSessionSettings.builder().enabled(true).sessionTokenExpiration(10)
                .sessionTokenExpirationUnit(SessionExpirationUnit.MINUTES).build())
            .clientType(SSOAppClientType.CONFIDENTIAL)
            .clientId("cid")
            .clientSecret("csecret")
            .defaultAudience(SSOAppAudience.CLIENT_ID)
            .trustedAppIds(Arrays.asList("app2"))
            .trustedAppsAudience(SSOAppAudience.EMPTY)
            .serviceAccountRoles(Collections.singletonList(SSOAppServiceAccountRole.builder().targetAppId("app2")
                .roleIds(Arrays.asList("r1")).build()))
            .customAttributes(mapOf("k", "v"))
            .mtlsClientAuthMethods(MTLSClientAuthMethods.builder().tlsClientAuth(TLSClientAuth.builder()
                .credentials(Collections.singletonList(MTLSClientAuthCredential.builder().name("cred").build()))
                .build()).build())
            .wellKnownCustomization(WellKnownCustomization.builder().version(5L)
                .removedValues(Collections.singletonMap("k", WellKnownValueList.builder()
                    .values(Arrays.asList("x")).build()))
                .scopesSupported(WellKnownValueDelta.builder().extra(Arrays.asList("s")).build()).build())
            .forceDpop(true)
            .logoutPropagation(SSOAppLogoutPropagation.ALL_APPS)
            .notifyOnForceLogout(true)
            .noScopeBehavior(SSOAppNoScopeBehavior.GRANT_DEFAULT_SCOPES)
            .defaultScopes(Arrays.asList("s1"))
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/oidc/create"));
    Map<?, ?> body = requestBody(request);
    assertEquals("n", body.get("name"));
    assertEquals(Arrays.asList("c1"), body.get("claims"));
    assertEquals("https://app.com/bcl", body.get("backChannelLogoutUrl"));
    assertEquals(mapOf("issuers", mapOf("iss", mapOf("jwksUri", "https://iss.com/jwks", "signAlgorithm", "RS256"))),
        body.get("jwtBearerSettings"));
    assertEquals(mapOf("enabled", true, "sessionTokenExpiration", 10, "sessionTokenExpirationUnit", "minutes"),
        body.get("sessionSettings"));
    assertEquals("confidential", body.get("clientType"));
    assertEquals("cid", body.get("clientId"));
    assertEquals("csecret", body.get("clientSecret"));
    assertFalse(OIDCApplicationRequest.builder().clientSecret("csecret").build().toString().contains("csecret"));
    assertEquals("clientId", body.get("defaultAudience"));
    assertEquals(Arrays.asList("app2"), body.get("trustedAppIds"));
    assertEquals("empty", body.get("trustedAppsAudience"));
    assertEquals(Collections.singletonList(mapOf("targetAppId", "app2", "roleIds", Arrays.asList("r1"))),
        body.get("serviceAccountRoles"));
    assertEquals(mapOf("k", "v"), body.get("customAttributes"));
    assertEquals(mapOf("tlsClientAuth", mapOf("credentials", Collections.singletonList(mapOf("name", "cred")))),
        body.get("mtlsClientAuthMethods"));
    assertEquals(mapOf("version", "5", "removedValues", mapOf("k", mapOf("values", Arrays.asList("x"))),
        "scopesSupported", mapOf("extra", Arrays.asList("s"))), body.get("wellKnownCustomization"));
    assertEquals(true, body.get("forceDpop"));
    assertEquals("allApps", body.get("logoutPropagation"));
    assertEquals(true, body.get("notifyOnForceLogout"));
    assertEquals("grantDefaultScopes", body.get("noScopeBehavior"));
    assertEquals(Arrays.asList("s1"), body.get("defaultScopes"));
    assertEquals("app1", res.get());
  }

  @Test
  void testUpdateOIDCApplicationOmitsUnsetFields() throws Exception {
    SsoApplicationService service = mockService();
    // the constructor without the new fields leaves them unset
    ClassicHttpRequest request = captureRequest("{}", () -> service.updateOIDCApplication(
        new OIDCApplicationRequest("app1", "n", null, true, null, null, null)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/oidc/update"));
    assertEquals(mapOf("id", "app1", "name", "n", "enabled", true), requestBody(request));
  }

  @Test
  void testCreateSAMLApplicationNewFields() throws Exception {
    SsoApplicationService service = mockService();
    AtomicReference<String> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"id\":\"app1\"}",
        () -> res.set(service.createSAMLApplication(SAMLApplicationRequest.builder()
            .name("n")
            .errorRedirectUrl("https://app.com/error")
            .defaultSignatureAlgorithm(SAMLSignatureAlgorithm.SHA256)
            .customAttributes(mapOf("k", "v"))
            .darkLogo("dark")
            .assignedRoleIds(Arrays.asList("r1"))
            .singleLogoutEnabled(true)
            .spSingleLogoutUrl("https://sp.com/slo")
            .spSingleLogoutBinding(SAMLSingleLogoutBinding.SOAP)
            .singleLogoutPropagation(SSOAppLogoutPropagation.NONE)
            .singleLogoutScope(SAMLSingleLogoutScope.ALL_SESSIONS)
            .notifyOnForceLogout(true)
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/saml/create"));
    Map<String, Object> expected = mapOf("name", "n", "errorRedirectUrl", "https://app.com/error",
        "defaultSignatureAlgorithm", "sha256", "customAttributes", mapOf("k", "v"), "darkLogo", "dark",
        "assignedRoleIds", Arrays.asList("r1"));
    expected.putAll(mapOf("singleLogoutEnabled", true, "spSingleLogoutUrl", "https://sp.com/slo",
        "spSingleLogoutBinding", "soap", "singleLogoutPropagation", "none", "singleLogoutScope", "allSessions",
        "notifyOnForceLogout", true));
    assertEquals(expected, requestBody(request));
    assertEquals("app1", res.get());
  }

  @Test
  void testUpdateSAMLApplicationOmitsUnsetFields() throws Exception {
    SsoApplicationService service = mockService();
    // the constructor without the new fields leaves them unset
    ClassicHttpRequest request = captureRequest("{}", () -> service.updateSAMLApplication(
        new SAMLApplicationRequest("app1", "n", null, null, null, null, null, null, null, null, null, null, null,
            null, null, null, null, null, null)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/saml/update"));
    assertEquals(mapOf("id", "app1", "name", "n"), requestBody(request));
  }

  @Test
  void testCreateWSFedApplication() throws Exception {
    SsoApplicationService service = mockService();
    assertInvalid("appRequest", () -> service.createWSFedApplication(null));
    assertInvalid("appRequest.Name", () -> service.createWSFedApplication(WSFedApplicationRequest.builder()
        .build()));
    AtomicReference<String> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"id\":\"app1\"}",
        () -> res.set(service.createWSFedApplication(WSFedApplicationRequest.builder()
            .name("n")
            .realm("urn:realm")
            .replyUrl("https://rp.com/reply")
            .replyAllowedCallbacks(Arrays.asList("https://rp.com/*"))
            .attributeMapping(attributeMapping())
            .groupsMapping(groupsMapping())
            .forceAuthentication(true)
            .customAttributes(mapOf("k", "v"))
            .assignedRoleIds(Arrays.asList("r1"))
            .build())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/wsfed/create"));
    Map<String, Object> expected = mapOf("name", "n", "realm", "urn:realm", "replyUrl", "https://rp.com/reply",
        "replyAllowedCallbacks", Arrays.asList("https://rp.com/*"),
        "attributeMapping", Collections.singletonList(mapOf("name", "n", "type", "t", "value", "v")),
        "groupsMapping", Collections.singletonList(mapOf("name", "g", "type", "t", "filterType", "f", "value", "v",
            "roles", Collections.singletonList(mapOf("id", "r1", "name", "R1")))));
    expected.putAll(mapOf("forceAuthentication", true, "customAttributes", mapOf("k", "v"),
        "assignedRoleIds", Arrays.asList("r1")));
    assertEquals(expected, requestBody(request));
    assertEquals("app1", res.get());
  }

  @Test
  void testUpdateWSFedApplication() throws Exception {
    SsoApplicationService service = mockService();
    assertInvalid("appRequest", () -> service.updateWSFedApplication(null));
    assertInvalid("appRequest.Id", () -> service.updateWSFedApplication(WSFedApplicationRequest.builder()
        .name("n").build()));
    assertInvalid("appRequest.Name", () -> service.updateWSFedApplication(WSFedApplicationRequest.builder()
        .id("app1").build()));
    ClassicHttpRequest request = captureRequest("{}", () -> service.updateWSFedApplication(
        WSFedApplicationRequest.builder().id("app1").name("n").enabled(false).build()));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/wsfed/update"));
    assertEquals(mapOf("id", "app1", "name", "n", "enabled", false), requestBody(request));
  }

  @Test
  void testLoadNewFields() throws Exception {
    SsoApplicationService service = mockService();
    AtomicReference<SSOApplication> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"id\":\"app1\",\"name\":\"n\",\"appType\":\"wsfed\","
        + "\"templateId\":\"tmpl\",\"customSettings\":{\"loginPageUrl\":\"https://app.com/login\","
        + "\"sessionSettings\":{\"enabled\":true,\"refreshTokenExpiration\":3,"
        + "\"refreshTokenExpirationUnit\":\"days\"}},"
        + "\"wsfedSettings\":{\"realm\":\"urn:realm\",\"replyUrl\":\"https://rp.com/reply\",\"idpLogoutUrl\":\"lo\","
        + "\"replyAllowedCallbacks\":[\"https://rp.com/*\"],\"attributeMapping\":[{\"name\":\"n\"}]},"
        + "\"trustedAppIds\":[\"app2\"],\"customAttributes\":{\"k\":\"v\"},"
        + "\"serviceAccountRoles\":[{\"targetAppId\":\"app2\",\"roleIds\":[\"r1\"]}],\"createdTime\":123,"
        + "\"darkLogo\":\"dark\",\"assignedRoleIds\":[\"r2\"],\"unknownField\":1}",
        () -> res.set(service.load("app1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/load?id=app1"));
    SSOApplication app = res.get();
    assertEquals("wsfed", app.getAppType());
    assertEquals("tmpl", app.getTemplateId());
    assertEquals("https://app.com/login", app.getCustomSettings().getLoginPageUrl());
    assertEquals(3, app.getCustomSettings().getSessionSettings().getRefreshTokenExpiration());
    assertEquals(SessionExpirationUnit.DAYS, app.getCustomSettings().getSessionSettings()
        .getRefreshTokenExpirationUnit());
    assertEquals("urn:realm", app.getWsfedSettings().getRealm());
    assertEquals("https://rp.com/reply", app.getWsfedSettings().getReplyUrl());
    assertEquals("lo", app.getWsfedSettings().getIdpLogoutUrl());
    assertEquals(Arrays.asList("https://rp.com/*"), app.getWsfedSettings().getReplyAllowedCallbacks());
    assertEquals("n", app.getWsfedSettings().getAttributeMapping().get(0).getName());
    assertEquals(Arrays.asList("app2"), app.getTrustedAppIds());
    assertEquals(mapOf("k", "v"), app.getCustomAttributes());
    assertEquals("app2", app.getServiceAccountRoles().get(0).getTargetAppId());
    assertEquals(Arrays.asList("r1"), app.getServiceAccountRoles().get(0).getRoleIds());
    assertEquals(123, app.getCreatedTime());
    assertEquals("dark", app.getDarkLogo());
    assertEquals(Arrays.asList("r2"), app.getAssignedRoleIds());
  }

  @Test
  void testGetApplicationSecretByName() throws Exception {
    SsoApplicationService service = mockService();
    assertInvalid("id", () -> service.getApplicationSecret("", "n1"));
    AtomicReference<String> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"cleartext\":\"secret\"}",
        () -> res.set(service.getApplicationSecret("app1", "n1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().contains("/v1/mgmt/sso/idp/app/secret?"));
    assertTrue(request.getRequestUri().contains("id=app1"));
    assertTrue(request.getRequestUri().contains("secretName=n1"));
    assertEquals("secret", res.get());
    // an empty name gets the default secret
    request = captureRequest("{\"cleartext\":\"secret\"}", () -> res.set(service.getApplicationSecret("app1", "")));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/secret?id=app1"));
  }

  @Test
  void testAddApplicationSecret() throws Exception {
    SsoApplicationService service = mockService();
    assertInvalid("id", () -> service.addApplicationSecret("", "n1", null));
    assertInvalid("name", () -> service.addApplicationSecret("app1", " ", null));
    AtomicReference<SSOApplicationAddSecretResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"meta\":" + SECRET_JSON + ",\"cleartext\":\"secret\"}",
        () -> res.set(service.addApplicationSecret("app1", "n1", 100)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/secret/add"));
    assertEquals(mapOf("appId", "app1", "name", "n1", "expireTime", 100), requestBody(request));
    assertSecret(res.get().getMeta());
    assertEquals("secret", res.get().getCleartext());
    assertFalse(res.get().toString().contains("secret"));
    // an unset expiration is left out
    request = captureRequest("{}", () -> res.set(service.addApplicationSecret("app1", "n1", null)));
    assertEquals(mapOf("appId", "app1", "name", "n1"), requestBody(request));
    assertNull(res.get().getMeta());
  }

  @Test
  void testRevokeApplicationSecret() throws Exception {
    SsoApplicationService service = mockService();
    assertInvalid("id", () -> service.revokeApplicationSecret(null, "n1"));
    assertInvalid("name", () -> service.revokeApplicationSecret("app1", ""));
    AtomicReference<List<SSOApplicationSecret>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"secrets\":[" + SECRET_JSON + "]}",
        () -> res.set(service.revokeApplicationSecret("app1", "n2")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/secret/revoke"));
    assertEquals(mapOf("appId", "app1", "name", "n2"), requestBody(request));
    assertEquals(1, res.get().size());
    assertSecret(res.get().get(0));
  }

  @Test
  void testCreateCustomAttributes() throws Exception {
    SsoApplicationService service = mockService();
    assertInvalid("attributes", () -> service.createCustomAttributes(null));
    assertInvalid("attributes", () -> service.createCustomAttributes(Collections.emptyList()));
    assertInvalid("attribute name", () -> service.createCustomAttributes(Collections.singletonList(
        SSOApplicationCustomAttribute.builder().type(1).build())));
    assertInvalid("attribute type", () -> service.createCustomAttributes(Collections.singletonList(
        SSOApplicationCustomAttribute.builder().name("a1").build())));
    AtomicReference<List<SSOApplicationCustomAttribute>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"data\":[" + ATTRIBUTE_JSON + "],\"total\":\"1\"}",
        () -> res.set(service.createCustomAttributes(Collections.singletonList(SSOApplicationCustomAttribute.builder()
            .name("a1")
            .type(4)
            .displayName("A1")
            .options(Collections.singletonList(new CustomAttributeOption("v", "l")))
            .viewPermissions(Arrays.asList("p1"))
            .editPermissions(Arrays.asList("p2"))
            .defaultValue("v")
            .build()))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/customattribute/create"));
    assertEquals(mapOf("attributes", Collections.singletonList(mapOf("name", "a1", "type", 4, "displayName", "A1",
        "options", Collections.singletonList(mapOf("value", "v", "label", "l")),
        "viewPermissions", Arrays.asList("p1"), "editPermissions", Arrays.asList("p2")))),
        dropDefaultValue(requestBody(request)));
    assertEquals(1, res.get().size());
    assertAttribute(res.get().get(0));
  }

  // Checks and removes the attribute's defaultValue, as mapOf takes up to six pairs.
  private static Map<?, ?> dropDefaultValue(Map<?, ?> body) {
    Map<?, ?> attribute = (Map<?, ?>) ((List<?>) body.get("attributes")).get(0);
    assertEquals("v", attribute.remove("defaultValue"));
    return body;
  }

  @Test
  void testDeleteCustomAttributes() throws Exception {
    SsoApplicationService service = mockService();
    assertInvalid("names", () -> service.deleteCustomAttributes(null));
    assertInvalid("names", () -> service.deleteCustomAttributes(Collections.emptyList()));
    AtomicReference<List<SSOApplicationCustomAttribute>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"data\":[" + ATTRIBUTE_JSON + "],\"total\":1}",
        () -> res.set(service.deleteCustomAttributes(Arrays.asList("a2"))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/customattribute/delete"));
    assertEquals(mapOf("names", Arrays.asList("a2")), requestBody(request));
    assertAttribute(res.get().get(0));
    captureRequest("{}", () -> res.set(service.deleteCustomAttributes(Arrays.asList("a2"))));
    assertNull(res.get());
  }

  @Test
  void testLoadCustomAttributes() throws Exception {
    SsoApplicationService service = mockService();
    AtomicReference<List<SSOApplicationCustomAttribute>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"data\":[" + ATTRIBUTE_JSON + "]}",
        () -> res.set(service.loadCustomAttributes()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/sso/idp/app/customattributes"));
    assertEquals(1, res.get().size());
    assertAttribute(res.get().get(0));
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
}
