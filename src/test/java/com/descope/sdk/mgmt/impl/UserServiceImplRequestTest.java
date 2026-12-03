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

import com.descope.enums.UserStatusValue;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AssociatedTenant;
import com.descope.model.auth.InviteOptions;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.customattributes.CreateCustomAttributesRequest;
import com.descope.model.customattributes.CustomAttribute;
import com.descope.model.customattributes.CustomAttributesResponse;
import com.descope.model.customattributes.DeleteCustomAttributesRequest;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.mgmt.ManagementServices;
import com.descope.model.user.AssociatedFamily;
import com.descope.model.user.User;
import com.descope.model.user.request.BatchPatchUserRequest;
import com.descope.model.user.request.BatchUserPasswordBcrypt;
import com.descope.model.user.request.BatchUserPasswordHashed;
import com.descope.model.user.request.BatchUserRecoveryCodes;
import com.descope.model.user.request.BatchUserRequest;
import com.descope.model.user.request.PatchUserRequest;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.ImportUsersResponse;
import com.descope.model.user.response.ProviderTokenResponse;
import com.descope.model.user.response.TrustedDevice;
import com.descope.model.user.response.UserFamily;
import com.descope.model.user.response.UserResponse;
import com.descope.model.user.response.UserResponseDetails;
import com.descope.model.user.response.UsersBatchResponse;
import com.descope.model.user.response.UsersPatchBatchResponse;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.mgmt.UserCustomAttributesService;
import com.descope.sdk.mgmt.UserService;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

class UserServiceImplRequestTest {

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private static final String USER_JSON = "{\"userId\":\"U1\",\"loginIds\":[\"u1\"],\"externalIds\":[\"u1\"],"
      + "\"webauthn\":true,\"password\":true,\"SCIM\":true,\"push\":true,\"permissions\":[\"p1\"],\"OIDC\":true,"
      + "\"consentExpiration\":1700000001,\"recoveryEmail\":\"r@example.com\",\"verifiedRecoveryEmail\":true,"
      + "\"recoveryPhone\":\"+1555\",\"verifiedRecoveryPhone\":true,\"modifiedTime\":1700000002,"
      + "\"roleIds\":[\"R1\"],\"recoveryCodes\":true,\"dependent\":true,"
      + "\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"r1\"],\"permissions\":[\"p2\"],"
      + "\"familyScopedAttributes\":{\"a\":\"b\"}}],\"scimTenantId\":\"t1\",\"samlTenantId\":\"t2\","
      + "\"oidcTenantId\":\"t3\",\"consentTenantId\":\"t4\",\"lastLoginTime\":\"1700000003\",\"unknownField\":1}";

  private static ManagementServices services() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client);
  }

  private static UserService service() {
    return services().getUserService();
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

  private static void assertUser(UserResponse u) {
    assertEquals("U1", u.getUserId());
    assertEquals(Arrays.asList("u1"), u.getExternalIds());
    assertEquals(true, u.getWebauthn());
    assertEquals(true, u.getPassword());
    assertEquals(true, u.getSCIM());
    assertEquals(true, u.getPush());
    assertEquals(Arrays.asList("p1"), u.getPermissions());
    assertEquals(true, u.getOIDC());
    assertEquals(1700000001L, u.getConsentExpiration());
    assertEquals("r@example.com", u.getRecoveryEmail());
    assertEquals(true, u.getVerifiedRecoveryEmail());
    assertEquals("+1555", u.getRecoveryPhone());
    assertEquals(true, u.getVerifiedRecoveryPhone());
    assertEquals(1700000002L, u.getModifiedTime());
    assertEquals(Arrays.asList("R1"), u.getRoleIds());
    assertEquals(true, u.getRecoveryCodes());
    assertEquals(true, u.getDependent());
    UserFamily family = u.getUserFamilies().get(0);
    assertEquals("f1", family.getFamilyId());
    assertEquals(Arrays.asList("r1"), family.getRoleNames());
    assertEquals(Arrays.asList("p2"), family.getPermissions());
    assertEquals(mapOf("a", "b"), family.getFamilyScopedAttributes());
    assertEquals("t1", u.getScimTenantId());
    assertEquals("t2", u.getSamlTenantId());
    assertEquals("t3", u.getOidcTenantId());
    assertEquals("t4", u.getConsentTenantId());
    assertEquals(1700000003L, u.getLastLoginTime());
  }

  private static List<AssociatedFamily> families() {
    return Collections.singletonList(AssociatedFamily.builder()
        .familyId("f1").roleNames(Arrays.asList("r1")).familyScopedAttributes(mapOf("a", "b")).build());
  }

  private static List<Map<String, Object>> familiesJson() {
    return Collections.singletonList(mapOf("familyId", "f1", "roleNames", Arrays.asList("r1"),
        "familyScopedAttributes", mapOf("a", "b")));
  }

  @Test
  void testLoadReadsUserFields() throws Exception {
    AtomicReference<UserResponseDetails> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"user\":" + USER_JSON + ",\"created\":true}",
        () -> res.set(service().load("u1")));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user?loginId=u1"));
    assertEquals(true, res.get().getCreated());
    assertUser(res.get().getUser());
  }

  @Test
  void testLoadReadsNullAndMissingFields() throws Exception {
    AtomicReference<UserResponseDetails> res = new AtomicReference<>();
    captureRequest("{\"user\":{\"userId\":\"U1\",\"userFamilies\":null}}", () -> res.set(service().load("u1")));
    assertNull(res.get().getCreated());
    assertNull(res.get().getUser().getUserFamilies());
    assertNull(res.get().getUser().getSCIM());
  }

  @Test
  void testCreateSendsNewFields() throws Exception {
    UserRequest userRequest = UserRequest.builder()
        .status(UserStatusValue.DISABLED)
        .recoveryEmail("r@example.com")
        .recoveryPhone("+1555")
        .verifiedRecoveryEmail(true)
        .verifiedRecoveryPhone(false)
        .familyAssociations(families())
        .strict(true)
        .build();
    BatchUserPasswordHashed hashed = BatchUserPasswordHashed.builder()
        .bcrypt(BatchUserPasswordBcrypt.builder().hash("h").build()).build();
    AtomicReference<UserResponseDetails> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"user\":" + USER_JSON + ",\"created\":true}",
        () -> res.set(service().create("u1", userRequest, "pass", hashed)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/create"));
    Map<?, ?> body = requestBody(request);
    assertEquals("u1", body.get("loginId"));
    assertEquals("disabled", body.get("status"));
    assertEquals("r@example.com", body.get("recoveryEmail"));
    assertEquals("+1555", body.get("recoveryPhone"));
    assertEquals(true, body.get("verifiedRecoveryEmail"));
    assertEquals(false, body.get("verifiedRecoveryPhone"));
    assertEquals(familiesJson(), body.get("familyAssociations"));
    assertEquals(true, body.get("strict"));
    assertEquals("pass", body.get("password"));
    assertEquals(mapOf("bcrypt", mapOf("hash", "h")), body.get("hashedPassword"));
    assertEquals(true, res.get().getCreated());
    assertUser(res.get().getUser());
  }

  @Test
  void testCreateLeavesOutUnsetFields() throws Exception {
    ClassicHttpRequest request = captureRequest("{}", () -> service().create("u1", null));
    assertEquals(mapOf("loginId", "u1", "test", false), requestBody(request));
  }

  @Test
  void testInviteSendsLocale() throws Exception {
    ClassicHttpRequest request = captureRequest("{}",
        () -> service().invite("u1", null, InviteOptions.builder().locale("fr").build()));
    assertEquals("fr", requestBody(request).get("locale"));
    request = captureRequest("{}", () -> service().inviteBatch(
        Collections.singletonList(BatchUserRequest.builder().loginId("u1").build()),
        InviteOptions.builder().locale("fr").build()));
    assertEquals("fr", requestBody(request).get("locale"));
  }

  @Test
  void testCreateBatchSendsNewFields() throws Exception {
    Map<String, Boolean> codes = mapOf("c1", true);
    BatchUserRequest user = BatchUserRequest.builder()
        .loginId("u1")
        .seed("s")
        .createdTime(1700000000)
        .recoveryCodes(BatchUserRecoveryCodes.builder().salt(new byte[] {'a', 'b', 'c'}).codes(codes).build())
        .status(UserStatusValue.INVITED)
        .recoveryEmail("r@example.com")
        .recoveryPhone("+1555")
        .verifiedRecoveryEmail(true)
        .verifiedRecoveryPhone(true)
        .familyAssociations(families())
        .strict(true)
        .build();
    AtomicReference<UsersBatchResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"createdUsers\":[" + USER_JSON + "]}",
        () -> res.set(service().createBatch(Collections.singletonList(user), true)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/create/batch"));
    Map<?, ?> body = requestBody(request);
    assertEquals(true, body.get("strict"));
    Map<?, ?> u = (Map<?, ?>) ((List<?>) body.get("users")).get(0);
    assertEquals("s", u.get("seed"));
    assertEquals(1700000000, u.get("createdTime"));
    assertEquals(mapOf("salt", "YWJj", "codes", codes), u.get("recoveryCodes"));
    assertEquals("invited", u.get("status"));
    assertEquals("r@example.com", u.get("recoveryEmail"));
    assertEquals("+1555", u.get("recoveryPhone"));
    assertEquals(true, u.get("verifiedRecoveryEmail"));
    assertEquals(true, u.get("verifiedRecoveryPhone"));
    assertEquals(familiesJson(), u.get("familyAssociations"));
    assertEquals(true, u.get("strict"));
    assertUser(res.get().getCreatedUsers().get(0));

    request = captureRequest("{}", () -> service().createBatch(Collections.singletonList(
        BatchUserRequest.builder().loginId("u1").build())));
    assertFalse(requestBody(request).containsKey("strict"));
  }

  @Test
  void testUpdateSendsNewFields() throws Exception {
    UserRequest userRequest = UserRequest.builder()
        .status(UserStatusValue.of("custom"))
        .familyAssociations(Collections.emptyList())
        .build();
    AtomicReference<UserResponseDetails> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"user\":" + USER_JSON + "}",
        () -> res.set(service().update("u1", userRequest, "")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/update"));
    Map<?, ?> body = requestBody(request);
    assertEquals("custom", body.get("status"));
    assertEquals(Collections.emptyList(), body.get("familyAssociations"));
    assertEquals("", body.get("sessionClassification"));
    assertUser(res.get().getUser());

    request = captureRequest("{}", () -> service().update("u1", null));
    assertEquals(mapOf("loginId", "u1"), requestBody(request));
  }

  @Test
  void testPatchSendsNewFields() throws Exception {
    PatchUserRequest patch = PatchUserRequest.builder()
        .status(UserStatusValue.EXPIRED)
        .additionalIdentifiers(Arrays.asList("a1"))
        .recoveryEmail("r@example.com")
        .recoveryPhone("+1555")
        .verifiedRecoveryEmail(true)
        .verifiedRecoveryPhone(true)
        .sessionClassification("gold")
        .strict(true)
        .userTenants(Collections.singletonList(
            AssociatedTenant.builder().tenantId("t1").roleNames(Arrays.asList("r1")).build()))
        .familyAssociationsList(Collections.emptyList())
        .build();
    AtomicReference<UserResponseDetails> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"user\":" + USER_JSON + "}",
        () -> res.set(service().patch("u1", patch)));
    assertEquals("PATCH", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/patch"));
    Map<?, ?> body = requestBody(request);
    assertEquals("expired", body.get("status"));
    assertEquals(Arrays.asList("a1"), body.get("additionalIdentifiers"));
    assertEquals("r@example.com", body.get("recoveryEmail"));
    assertEquals("+1555", body.get("recoveryPhone"));
    assertEquals(true, body.get("verifiedRecoveryEmail"));
    assertEquals(true, body.get("verifiedRecoveryPhone"));
    assertEquals("gold", body.get("sessionClassification"));
    assertEquals(true, body.get("strict"));
    assertEquals(mapOf("items", Collections.singletonList(mapOf("tenantId", "t1", "roleNames", Arrays.asList("r1")))),
        body.get("userTenantsList"));
    assertEquals(mapOf("items", Collections.emptyList()), body.get("familyAssociationsList"));
    assertUser(res.get().getUser());

    request = captureRequest("{}", () -> service().patch("u1", new PatchUserRequest()));
    assertEquals(mapOf("loginId", "u1"), requestBody(request));
  }

  @Test
  void testPatchLegacyUserTenantsSendsUserTenantsList() throws Exception {
    List<AssociatedTenant> tenants = Collections.singletonList(
        AssociatedTenant.builder().tenantId("t1").roleNames(Arrays.asList("r1")).build());
    PatchUserRequest patch = PatchUserRequest.builder().userTenants(tenants).build();
    assertEquals(tenants, patch.getUserTenantsList());
    assertEquals(tenants, patch.getUserTenants());
    PatchUserRequest legacy = new PatchUserRequest(null, null, null, null, null, null, null, tenants, null, null,
        null, null, null);
    assertEquals(tenants, legacy.getUserTenantsList());
    Map<String, Object> tenantsList =
        mapOf("items", Collections.singletonList(mapOf("tenantId", "t1", "roleNames", Arrays.asList("r1"))));
    ClassicHttpRequest request = captureRequest("{\"user\":" + USER_JSON + "}", () -> service().patch("u1", patch));
    assertEquals(mapOf("loginId", "u1", "userTenantsList", tenantsList), requestBody(request));
    assertFalse(requestBody(request).containsKey("userTenants"));

    BatchPatchUserRequest user = BatchPatchUserRequest.builder().loginId("u1").userTenants(tenants).build();
    request = captureRequest("{\"patchedUsers\":[]}",
        () -> service().patchBatch(Collections.singletonList(user)));
    Map<?, ?> item = (Map<?, ?>) ((List<?>) requestBody(request).get("users")).get(0);
    assertEquals(tenantsList, item.get("userTenantsList"));
    assertFalse(item.containsKey("userTenants"));
  }

  @Test
  void testPatchBatch() throws Exception {
    UserService service = service();
    assertInvalid("User", () -> service.patchBatch(Collections.singletonList(null)));

    BatchPatchUserRequest user = BatchPatchUserRequest.builder()
        .loginId("u1")
        .name("n")
        .ssoAppIds(Arrays.asList("app1"))
        .status(UserStatusValue.ENABLED)
        .familyAssociationsList(families())
        .build();
    AtomicReference<UsersPatchBatchResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"patchedUsers\":[" + USER_JSON + "],"
            + "\"failedUsers\":[{\"failure\":\"bad\",\"user\":null}],\"additionalErrors\":{\"u2\":\"missing\"}}",
        () -> res.set(service.patchBatch(Collections.singletonList(user), true)));
    assertEquals("PATCH", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/patch/batch"));
    assertEquals(mapOf("strict", true, "users", Collections.singletonList(mapOf("identifier", "u1", "name", "n",
        "ssoAppIds", Arrays.asList("app1"), "status", "enabled",
        "familyAssociationsList", mapOf("items", familiesJson())))), requestBody(request));
    assertUser(res.get().getPatchedUsers().get(0));
    assertEquals("bad", res.get().getFailedUsers().get(0).getFailure());
    assertNull(res.get().getFailedUsers().get(0).getUser());
    assertEquals(mapOf("u2", "missing"), res.get().getAdditionalErrors());

    request = captureRequest("{}", () -> service.patchBatch(null));
    assertEquals(mapOf("users", Collections.emptyList()), requestBody(request));
  }

  @Test
  void testImportUsers() throws Exception {
    UserService service = service();
    assertInvalid("Source", () -> service.importUsers("", null, null, false));

    AtomicReference<ImportUsersResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"users\":[" + USER_JSON + "],"
            + "\"failures\":[{\"user\":\"u2\",\"reason\":\"bad\"}]}",
        () -> res.set(service.importUsers("auth0", "abc".getBytes(StandardCharsets.UTF_8),
            "def".getBytes(StandardCharsets.UTF_8), true)));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/import"));
    assertEquals(mapOf("source", "auth0", "dryrun", true, "users", "YWJj", "hashes", "ZGVm"), requestBody(request));
    assertUser(res.get().getUsers().get(0));
    assertEquals("u2", res.get().getFailures().get(0).getUser());
    assertEquals("bad", res.get().getFailures().get(0).getReason());

    request = captureRequest("{}", () -> service.importUsers("auth0", null, null, false));
    assertEquals(mapOf("source", "auth0", "dryrun", false), requestBody(request));
  }

  @Test
  void testLogoutUsers() throws Exception {
    UserService service = service();
    assertInvalid("Login IDs or User IDs", () -> service.logoutUsers(null, null));
    assertInvalid("Login IDs or User IDs", () -> service.logoutUsers(Collections.emptyList(), null));

    AtomicReference<List<String>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"notFoundIdentifiers\":[\"u2\"]}",
        () -> res.set(service.logoutUsers(Arrays.asList("u1", "u2"), Arrays.asList("web"))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/logout/batch"));
    assertEquals(mapOf("identifiers", Arrays.asList("u1", "u2"), "sessionTypes", Arrays.asList("web")),
        requestBody(request));
    assertEquals(Arrays.asList("u2"), res.get());
  }

  @Test
  void testLogoutUserSession() throws Exception {
    UserService service = service();
    assertInvalid("Login ID", () -> service.logoutUserSession("", "s1"));
    assertInvalid("User ID", () -> service.logoutUserSessionByUserId("", "s1"));
    assertInvalid("Session ID", () -> service.logoutUserSession("u1", ""));
    assertInvalid("Session ID", () -> service.logoutUserSessionByUserId("U1", null));

    AtomicReference<Boolean> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"alreadyRevoked\":true}",
        () -> res.set(service.logoutUserSession("u1", "s1")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/logout/session"));
    assertEquals(mapOf("identifier", "u1", "sessionId", "s1"), requestBody(request));
    assertEquals(true, res.get());

    request = captureRequest("{}", () -> res.set(service.logoutUserSessionByUserId("U1", "s1")));
    assertEquals(mapOf("userId", "U1", "sessionId", "s1"), requestBody(request));
    assertNull(res.get());
  }

  @Test
  void testRemoveRecoveryCodes() throws Exception {
    UserService service = service();
    assertInvalid("Login ID or User ID", () -> service.removeRecoveryCodes(""));
    ClassicHttpRequest request = captureRequest("{}", () -> service.removeRecoveryCodes("u1"));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/recovery-codes/delete"));
    assertEquals(mapOf("identifier", "u1"), requestBody(request));
  }

  @Test
  void testListTrustedDevices() throws Exception {
    AtomicReference<List<TrustedDevice>> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"devices\":[{\"id\":\"d1\",\"name\":\"n\",\"deviceType\":\"mobile\","
            + "\"userId\":\"U1\",\"lastLoginTime\":\"1700000000\",\"expirationTime\":1700000001,"
            + "\"lastLocation\":\"IL\"}]}",
        () -> res.set(service().listTrustedDevices(Arrays.asList("u1"))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/trusteddevices/list"));
    assertEquals(mapOf("identifiers", Arrays.asList("u1")), requestBody(request));
    TrustedDevice device = res.get().get(0);
    assertEquals("d1", device.getId());
    assertEquals("n", device.getName());
    assertEquals("mobile", device.getDeviceType());
    assertEquals("U1", device.getUserId());
    assertEquals(1700000000L, device.getLastLoginTime());
    assertEquals(1700000001L, device.getExpirationTime());
    assertEquals("IL", device.getLastLocation());
  }

  @Test
  void testRemoveTrustedDevices() throws Exception {
    UserService service = service();
    assertInvalid("Login ID or User ID", () -> service.removeTrustedDevices(null, Arrays.asList("d1")));
    ClassicHttpRequest request = captureRequest("{}", () -> service.removeTrustedDevices("u1", Arrays.asList("d1")));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/trusteddevices/remove"));
    assertEquals(mapOf("identifier", "u1", "deviceIds", Arrays.asList("d1")), requestBody(request));
  }

  @Test
  void testAddFamilies() throws Exception {
    UserService service = service();
    assertInvalid("Login ID or User ID", () -> service.addFamilies("", families()));
    assertInvalid("Families", () -> service.addFamilies("u1", Collections.emptyList()));

    AtomicReference<UserResponseDetails> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"user\":" + USER_JSON + "}",
        () -> res.set(service.addFamilies("u1", families())));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/update/family/add"));
    assertEquals(mapOf("identifier", "u1", "familyAssociations", familiesJson()), requestBody(request));
    assertUser(res.get().getUser());
  }

  @Test
  void testRemoveFamilies() throws Exception {
    UserService service = service();
    assertInvalid("Login ID or User ID", () -> service.removeFamilies(null, Arrays.asList("f1")));
    assertInvalid("Family IDs", () -> service.removeFamilies("u1", null));

    AtomicReference<UserResponseDetails> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"user\":" + USER_JSON + "}",
        () -> res.set(service.removeFamilies("u1", Arrays.asList("f1"))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/update/family/remove"));
    assertEquals(mapOf("identifier", "u1", "familyIds", Arrays.asList("f1")), requestBody(request));
    assertUser(res.get().getUser());
  }

  @Test
  void testGetProviderTokenWithOptions() throws Exception {
    AtomicReference<ProviderTokenResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"accessToken\":\"a\",\"refreshToken\":\"r\"}",
        () -> res.set(service().getProviderToken("u1", "google", true, false)));
    assertEquals("GET", request.getMethod());
    String uri = request.getRequestUri();
    assertTrue(uri.contains("/v1/mgmt/user/provider/token?"));
    assertTrue(uri.contains("withRefreshToken=true"));
    assertTrue(uri.contains("forceRefresh=false"));
    assertEquals("r", res.get().getRefreshToken());

    request = captureRequest("{}", () -> service().getProviderToken("u1", "google"));
    assertFalse(request.getRequestUri().contains("withRefreshToken"));
    assertFalse(request.getRequestUri().contains("forceRefresh"));
  }

  @Test
  void testUpdateCustomAttributesStrict() throws Exception {
    AtomicReference<UserResponseDetails> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"user\":" + USER_JSON + "}",
        () -> res.set(service().updateCustomAttributes("u1", "k", "v", true)));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/update/customAttribute"));
    assertEquals(mapOf("loginId", "u1", "attributeKey", "k", "attributeValue", "v", "strict", true),
        requestBody(request));
    assertUser(res.get().getUser());

    request = captureRequest("{}", () -> service().updateCustomAttributes("u1", "k", "v"));
    assertFalse(requestBody(request).containsKey("strict"));
  }

  @Test
  void testGenerateSignUpEmbeddedLinkSendsNewFields() throws Exception {
    User user = User.builder().name("n").recoveryEmail("r@example.com").recoveryPhone("+1555").build();
    LoginOptions loginOptions = LoginOptions.builder()
        .ssoAppId("app1").pkceChallenge(new byte[] {'a', 'b', 'c'}).tenantId("t1").build();
    ClassicHttpRequest request = captureRequest("{\"token\":\"tok\"}",
        () -> assertEquals("tok", service().generateSignUpEmbeddedLink("u1", user, true, false, loginOptions, 0)));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/signup/embeddedlink"));
    Map<?, ?> body = requestBody(request);
    assertEquals(mapOf("name", "n", "recoveryEmail", "r@example.com", "recoveryPhone", "+1555"), body.get("user"));
    Map<?, ?> options = (Map<?, ?>) body.get("loginOptions");
    assertEquals("app1", options.get("ssoAppId"));
    assertEquals("YWJj", options.get("pkceChallenge"));
    assertEquals("t1", options.get("tenantId"));
  }

  @Test
  void testCreateCustomAttributesSendsNewFields() throws Exception {
    UserCustomAttributesService service = services().getUserCustomAttributesService();
    CustomAttribute attribute = CustomAttribute.builder().name("a").type(1)
        .viewPermissions(Arrays.asList("v1")).editPermissions(Arrays.asList("e1")).defaultValue("d").build();
    AtomicReference<CustomAttributesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest("{\"data\":[{\"name\":\"a\",\"type\":1,\"viewPermissions\":[\"v1\"],"
            + "\"editPermissions\":[\"e1\"],\"defaultValue\":\"d\"}],\"total\":\"1\"}",
        () -> res.set(service.createCustomAttributes(
            new CreateCustomAttributesRequest(Collections.singletonList(attribute)))));
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/customattribute/create"));
    assertEquals(mapOf("attributes", Collections.singletonList(mapOf("name", "a", "type", 1,
        "viewPermissions", Arrays.asList("v1"), "editPermissions", Arrays.asList("e1"), "defaultValue", "d"))),
        requestBody(request));
    CustomAttribute out = res.get().getData().get(0);
    assertEquals(Arrays.asList("v1"), out.getViewPermissions());
    assertEquals(Arrays.asList("e1"), out.getEditPermissions());
    assertEquals("d", out.getDefaultValue());
  }

  @Test
  void testFamilyScopedCustomAttributes() throws Exception {
    UserCustomAttributesService service = services().getUserCustomAttributesService();
    assertInvalid("Request", () -> service.createFamilyScopedCustomAttributes(null));
    assertInvalid("attributes", () -> service.createFamilyScopedCustomAttributes(
        new CreateCustomAttributesRequest(Collections.emptyList())));
    assertInvalid("attribute name", () -> service.createFamilyScopedCustomAttributes(
        new CreateCustomAttributesRequest(Collections.singletonList(CustomAttribute.builder().type(1).build()))));
    assertInvalid("attribute type", () -> service.createFamilyScopedCustomAttributes(
        new CreateCustomAttributesRequest(Collections.singletonList(CustomAttribute.builder().name("a").build()))));
    assertInvalid("Request", () -> service.deleteFamilyScopedCustomAttributes(null));
    assertInvalid("names", () -> service.deleteFamilyScopedCustomAttributes(
        new DeleteCustomAttributesRequest(Collections.emptyList())));

    String response = "{\"data\":[{\"name\":\"a\",\"type\":1,\"displayName\":\"A\"}],\"total\":\"1\"}";
    AtomicReference<CustomAttributesResponse> res = new AtomicReference<>();
    ClassicHttpRequest request = captureRequest(response, () -> res.set(service.getFamilyScopedCustomAttributes()));
    assertEquals("GET", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/families/customattributes"));
    assertEquals("a", res.get().getData().get(0).getName());
    assertEquals(1, res.get().getTotal());

    CustomAttribute attribute = CustomAttribute.builder().name("a").type(1).displayName("A").build();
    request = captureRequest(response, () -> res.set(service.createFamilyScopedCustomAttributes(
        new CreateCustomAttributesRequest(Collections.singletonList(attribute)))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/families/customattribute/create"));
    assertEquals(mapOf("attributes", Collections.singletonList(mapOf("name", "a", "type", 1, "displayName", "A"))),
        requestBody(request));
    assertEquals("A", res.get().getData().get(0).getDisplayName());

    request = captureRequest(response, () -> res.set(service.deleteFamilyScopedCustomAttributes(
        new DeleteCustomAttributesRequest(Arrays.asList("a")))));
    assertEquals("POST", request.getMethod());
    assertTrue(request.getRequestUri().endsWith("/v1/mgmt/user/families/customattribute/delete"));
    assertEquals(mapOf("names", Arrays.asList("a")), requestBody(request));
    assertEquals("a", res.get().getData().get(0).getName());
  }

  @Test
  void testUserStatusValue() {
    assertNull(UserStatusValue.of(""));
    assertNull(UserStatusValue.of(null));
    assertEquals(UserStatusValue.ENABLED, UserStatusValue.of("enabled"));
    assertEquals("future", UserStatusValue.of("future").getValue());
  }
}
