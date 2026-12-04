package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.DescopeException;
import com.descope.exception.ErrorCode;
import com.descope.exception.RateLimitExceededException;
import com.descope.exception.ServerCommonException;
import com.descope.exception.UserConflictException;
import com.descope.model.auth.AssociatedTenant;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.AuthenticationServices;
import com.descope.model.auth.InviteOptions;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.mgmt.ManagementServices;
import com.descope.model.user.User;
import com.descope.model.user.request.BatchUserPasswordHashed;
import com.descope.model.user.request.BatchUserPasswordPbkdf2;
import com.descope.model.user.request.BatchUserPasswordSha;
import com.descope.model.user.request.BatchUserRequest;
import com.descope.model.user.request.PatchUserRequest;
import com.descope.model.user.request.RolesList;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.request.UserSearchRequest;
import com.descope.model.user.response.AllUsersResponseDetails;
import com.descope.model.user.response.EnchantedLinkTestUserResponse;
import com.descope.model.user.response.GenerateEmbeddedLinkResponse;
import com.descope.model.user.response.LogoutSessionRange;
import com.descope.model.user.response.MagicLinkTestUserResponse;
import com.descope.model.user.response.OTPTestUserResponse;
import com.descope.model.user.response.ProviderTokenResponse;
import com.descope.model.user.response.UserHistoryResponse;
import com.descope.model.user.response.UserResponse;
import com.descope.model.user.response.UserResponseDetails;
import com.descope.model.user.response.UsersBatchResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.auth.AuthenticationService;
import com.descope.sdk.auth.MagicLinkService;
import com.descope.sdk.auth.PasswordService;
import com.descope.sdk.auth.impl.AuthenticationServiceBuilder;
import com.descope.sdk.mgmt.RolesService;
import com.descope.sdk.mgmt.TenantService;
import com.descope.sdk.mgmt.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junitpioneer.jupiter.RetryingTest;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

public class UserServiceImplTest {

  private final List<String> mockRoles = Arrays.asList("role1", "role2");
  private static final String TEST_USER_MANAGEMENT_KEY = "some-management-key";
  private final String mockUrl = "http://localhost.com";
  private UserService userService;
  private TenantService tenantService;
  private RolesService roleService;
  private MagicLinkService magicLinkService;
  private AuthenticationService authenticationService;
  private PasswordService passwordService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    ManagementServices mgmtServices = ManagementServiceBuilder.buildServices(client);
    this.userService = mgmtServices.getUserService();
    this.tenantService = mgmtServices.getTenantService();
    this.roleService = mgmtServices.getRolesService();
    AuthenticationServices authServices = AuthenticationServiceBuilder.buildServices(client);
    this.magicLinkService = authServices.getMagicLinkService();
    this.authenticationService = authServices.getAuthService();
    this.passwordService = authServices.getPasswordService();
  }

  @Test
  void testCreateForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    UserRequest userRequest = mock(UserRequest.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.create("someLoginId", userRequest);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testCreateBatchForSuccess() {
    UsersBatchResponse usersBatchResponse = mock(UsersBatchResponse.class);
    BatchUserRequest userRequest = mock(BatchUserRequest.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(usersBatchResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UsersBatchResponse response = userService.createBatch(Arrays.asList(userRequest));
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testCreateTestUserForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    UserRequest userRequest = mock(UserRequest.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.createTestUser("someLoginId", userRequest);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testInviteForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    UserRequest userRequest = mock(UserRequest.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    InviteOptions inviteUrl = InviteOptions.builder().inviteUrl("https://mockUrl.com").build();
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());

    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.invite("someLoginId", userRequest, inviteUrl);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testUpdateForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.update("", new UserRequest()));
    assertNotNull(thrown);
    assertEquals("The Login ID or User ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    UserRequest userRequest = mock(UserRequest.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.update("someLoginId", userRequest);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testPatchForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.patch("", new PatchUserRequest()));
    assertNotNull(thrown);
    assertEquals("The Login ID or User ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUserPatchError() {
    UserService userService = mock(UserService.class);
    PatchUserRequest user = new PatchUserRequest();
    String email = "foo@bar.com";
    user.setEmail(email);

    when(userService.patch(anyString(), any(PatchUserRequest.class))).thenThrow(new RuntimeException("Error"));

    assertThrows(RuntimeException.class, () -> userService.patch("123", user));
  }

  @Test
  void testUserPatchSuccess() {
    PatchUserRequest user = new PatchUserRequest();
    user.setName("name1");
    user.setMiddleName("middleName1");
    user.setPhone("+9724567890");
    user.setVerifiedPhone(true);
    user.setPicture("https://test.com");
    user.setRoleNames(Arrays.asList("foo", "bar"));

    UserResponseDetails expectedResponse = new UserResponseDetails();
    expectedResponse.setUser(new UserResponse());
    expectedResponse.getUser().setName("name1");
    expectedResponse.getUser().setMiddleName("middleName1");
    expectedResponse.getUser().setPhone("+9724567890");
    expectedResponse.getUser().setVerifiedPhone(true);
    expectedResponse.getUser().setPicture("https://test.com");
    expectedResponse.getUser().setRoleNames(Arrays.asList("foo", "bar"));

    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(expectedResponse).when(apiProxy).patch(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.patch("someLoginId", user);
      Assertions.assertThat(response).isNotNull();
      assertNotNull(response.getUser());
      assertEquals(expectedResponse.getUser().getName(), response.getUser().getName());
      assertEquals(expectedResponse.getUser().getMiddleName(), response.getUser().getMiddleName());
      assertEquals(expectedResponse.getUser().getPhone(), response.getUser().getPhone());
      assertTrue(response.getUser().getVerifiedPhone());
      assertEquals(expectedResponse.getUser().getPicture(), response.getUser().getPicture());
      assertEquals(expectedResponse.getUser().getRoleNames(), response.getUser().getRoleNames());
    }
  }

  @Test
  void testPatchLegacyUserTenantsSendsUserTenantsList() {
    List<AssociatedTenant> tenants = Collections.singletonList(
        AssociatedTenant.builder().tenantId("t1").roleNames(Arrays.asList("r1")).build());
    PatchUserRequest built = PatchUserRequest.builder().userTenants(tenants).build();
    assertEquals(tenants, built.getUserTenantsList());
    assertEquals(tenants, built.getUserTenants());
    PatchUserRequest set = new PatchUserRequest();
    set.setUserTenants(tenants);
    PatchUserRequest constructed = new PatchUserRequest(null, null, null, null, null, null, null, tenants, null,
        null, null, null, null);
    for (PatchUserRequest patch : Arrays.asList(built, set, constructed)) {
      Map<String, Object> body = capturePatchBody(patch);
      assertEquals(Collections.singletonMap("items", tenants), body.get("userTenantsList"));
      assertFalse(body.containsKey("userTenants"));
    }
  }

  @Test
  void testPatchUserTenantsListNullAndEmpty() {
    Map<String, Object> body = capturePatchBody(PatchUserRequest.builder().name("n").build());
    assertFalse(body.containsKey("userTenantsList"));
    assertFalse(body.containsKey("userTenants"));
    body = capturePatchBody(PatchUserRequest.builder().userTenants(Collections.emptyList()).build());
    assertEquals(Collections.singletonMap("items", Collections.emptyList()), body.get("userTenantsList"));
    assertFalse(body.containsKey("userTenants"));
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> capturePatchBody(PatchUserRequest patch) {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(new UserResponseDetails()).when(apiProxy).patch(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      userService.patch("u1", patch);
      ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).patch(any(), captor.capture(), any());
      return captor.getValue();
    }
  }

  @Test
  void testLogoutForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.logoutUser(""));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testLogoutByUserIDForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.logoutUserByUserId(""));
    assertNotNull(thrown);
    assertEquals("The User ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.delete(""));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeleteForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      userService.delete("someLoginId");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testDeleteAllTestUsersForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).delete(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      userService.deleteAllTestUsers();
      verify(apiProxy, times(1)).delete(any(), any(), any());
    }
  }

  @Test
  void testLoadForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.load(""));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.load("someLoginId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testLoadByUserIdForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.loadByUserId(""));
    assertNotNull(thrown);
    assertEquals("The User ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadByUserIdForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.loadByUserId("SomeUserId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testActivateForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.activate(""));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testActivateForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.activate("someLoginId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testDeactivateForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.deactivate(""));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testDeactivateForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.deactivate("someLoginId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testUpdateEmailForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.updateEmail("", "someEmail", false));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateEmailForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.updateEmail("someLoginId", "someEmail", false);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testUpdateEmailWithFailOnConflictForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.updateEmail("someLoginId", "someEmail", false, true);
      Assertions.assertThat(response).isNotNull();
      ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(any(), captor.capture(), any());
      assertEquals(true, captor.getValue().get("failOnConflict"));
    }
  }

  @Test
  void testUpdatePhoneForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.updatePhone("", "someEmail", false));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdatePhoneForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.updatePhone("someLoginId", "1234567890", false);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testUpdatePhoneWithFailOnConflictForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.updatePhone("someLoginId", "1234567890", false, true);
      Assertions.assertThat(response).isNotNull();
      ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
      verify(apiProxy).post(any(), captor.capture(), any());
      assertEquals(true, captor.getValue().get("failOnConflict"));
    }
  }

  @Test
  void testUpdateDisplayNameForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.updateDisplayName("", "someDisplay"));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateDisplayNameForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.updateDisplayName("someLoginId", "someDisplay");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testUpdatePictureForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.updatePicture("", "somePicture"));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdatePictureForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.updatePicture("someLoginId", "somePicture");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testUpdateCustomAttributesForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.updateCustomAttributes("", "someKey", 0));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateCustomAttributesForEmptyKey() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.updateCustomAttributes("someLoginId", "", 0));
    assertNotNull(thrown);
    assertEquals("The Key argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateCustomAttributesForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.updateCustomAttributes("someLoginId", "someKey", 0);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testUpdateLoginIdForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.updateLoginId("", "someId"));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testUpdateLoginIdForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.updateLoginId("someLoginId", "someNewLoginId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testSetRolesForEmptyKeyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.setRoles("", mockRoles));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSetRolesForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.setRoles("someLoginId", mockRoles);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testAddRolesForEmptyKeyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.addRoles("", mockRoles));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testAddRolesForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.addRoles("someLoginId", mockRoles);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testRemoveRolesForEmptyKeyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.removeRoles("", mockRoles));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testRemoveRolesForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.removeRoles("someLoginId", mockRoles);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testAddTenantForEmptyKeyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.addTenant("", "someTenantId"));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testAddTenantForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.addTenant("someLoginId", "someTenantId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testRemoveTenantForEmptyKeyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.removeTenant("", "someTenantId"));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testRemoveTenantForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.removeTenant("someLoginId", "someTenantId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testSetTenantRolesForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.setTenantRoles("", "someTenantId", mockRoles));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testSetTenantRolesForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.setTenantRoles("someLoginId", "someTenantId", mockRoles);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testAddTenantRolesForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.addTenantRoles("", "someTenantId", mockRoles));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testAddTenantRolesForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.addTenantRoles("someLoginId", "someTenantId", mockRoles);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testRemoveTenantRolesForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.removeTenantRoles("", "someTenantId", mockRoles));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testRemoveTenantRolesForSuccess() {
    UserResponseDetails userResponseDetails = mock(UserResponseDetails.class);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(userResponseDetails).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      UserResponseDetails response = userService.removeTenantRoles("someLoginId", "someTenantId", mockRoles);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  @SuppressWarnings("deprecation")
  void testSetPasswordForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.setPassword("", "somePassword"));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  @SuppressWarnings("deprecation")
  void testSetPasswordForEmptyPassword() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.setPassword("someLoginId", ""));
    assertNotNull(thrown);
    assertEquals("The Password argument is invalid", thrown.getMessage());
  }

  @Test
  @SuppressWarnings("deprecation")
  void testSetPasswordForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      userService.setPassword("someLoginId", "somePassword");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testSetTemporaryPasswordForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      userService.setTemporaryPassword("someLoginId", "somePassword");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testSetActivePasswordForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      userService.setActivePassword("someLoginId", "somePassword");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testExpirePasswordForEmpty() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> userService.expirePassword(""));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testExpirePasswordForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(Void.class).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      userService.expirePassword("someLoginId");
      verify(apiProxy, times(1)).post(any(), any(), any());
    }
  }

  @Test
  void testGetProviderTokenForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.getProviderToken("", ""));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGetProviderTokenForEmptyProvider() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.getProviderToken("x", ""));
    assertNotNull(thrown);
    assertEquals("The Provider argument is invalid", thrown.getMessage());
  }

  @Test
  void testGetProviderTokenForSuccess() {
    ProviderTokenResponse mockResponse = new ProviderTokenResponse("provider", "1", "at", 1L, Arrays.asList("a", "b"));
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockResponse).when(apiProxy).get(any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      ProviderTokenResponse response = userService.getProviderToken("xxx", "provider");
      Assertions.assertThat(response.getProvider()).isEqualTo("provider");
      Assertions.assertThat(response.getProviderUserId()).isEqualTo("1");
      Assertions.assertThat(response.getAccessToken()).isEqualTo("at");
      Assertions.assertThat(response.getExpiration()).isEqualTo(1L);
      Assertions.assertThat(response.getScopes()).containsExactly("a", "b");
    }
  }

  @Test
  void testGenerateOtpForTestUserForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.generateOtpForTestUser("", DeliveryMethod.EMAIL));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGenerateOtpForTestUserForSuccess() {
    OTPTestUserResponse mockResponse = new OTPTestUserResponse("12345", "someLogin");
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      OTPTestUserResponse response = userService.generateOtpForTestUser("someLoginId", DeliveryMethod.EMAIL);
      Assertions.assertThat(response.getCode()).isEqualTo("12345");
    }
  }

  @Test
  void testGenerateMagicLinkForTestUserForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.generateMagicLinkForTestUser("", mockUrl, DeliveryMethod.EMAIL));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGenerateMagicLinkForTestUserForSuccess() {
    MagicLinkTestUserResponse mockResponse = new MagicLinkTestUserResponse("link", "someLogin");
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      MagicLinkTestUserResponse response = userService.generateMagicLinkForTestUser("someLoginId", mockUrl,
          DeliveryMethod.EMAIL);
      Assertions.assertThat(response.getLink()).isEqualTo("link");
    }
  }

  @Test
  void testGenerateEnchantedLinkForTestUserForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.generateEnchantedLinkForTestUser("", mockUrl));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGenerateEnchantedLinkForTestUserForSuccess() {
    EnchantedLinkTestUserResponse mockResponse = new EnchantedLinkTestUserResponse("pref", "link", "someLoginId");
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      EnchantedLinkTestUserResponse response = userService.generateEnchantedLinkForTestUser("someLoginId", mockUrl);
      Assertions.assertThat(response.getLink()).isEqualTo("link");
    }
  }

  @Test
  void testGenerateOtpForTestUserWithLoginOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.generateOtpForTestUser("", DeliveryMethod.EMAIL, testUserLoginOptions()));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGenerateOtpForTestUserWithLoginOptionsForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200, "{\"loginId\":\"someLoginId\",\"code\":\"123456\"}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      OTPTestUserResponse response = testUserService().generateOtpForTestUser("someLoginId", DeliveryMethod.EMAIL,
          testUserLoginOptions());
      assertEquals("someLoginId", response.getLoginId());
      assertEquals("123456", response.getCode());
      ClassicHttpRequest request = captor.getValue();
      assertEquals("POST", request.getMethod());
      assertTrue(request.getRequestUri().endsWith("/v1/mgmt/tests/generate/otp"));
      assertEquals("Bearer " + TestUtils.PROJECT_ID + ":" + TEST_USER_MANAGEMENT_KEY,
          request.getFirstHeader("Authorization").getValue());
      Map<?, ?> body = requestBody(request);
      assertEquals(3, body.size());
      assertEquals("someLoginId", body.get("loginId"));
      assertEquals("email", body.get("deliveryMethod"));
      assertTestUserLoginOptions((Map<?, ?>) body.get("loginOptions"));
    }
  }

  @Test
  void testGenerateOtpForTestUserWithoutLoginOptionsOmitsThem() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200, "{\"loginId\":\"someLoginId\",\"code\":\"123456\"}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      testUserService().generateOtpForTestUser("someLoginId", DeliveryMethod.EMAIL, null);
      Map<?, ?> body = requestBody(captor.getValue());
      assertEquals(2, body.size());
      assertFalse(body.containsKey("loginOptions"));
    }
  }

  @Test
  void testGenerateMagicLinkForTestUserWithLoginOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.generateMagicLinkForTestUser("", mockUrl, DeliveryMethod.EMAIL, testUserLoginOptions()));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGenerateMagicLinkForTestUserWithLoginOptionsForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200, "{\"loginId\":\"someLoginId\",\"link\":\"link\"}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      MagicLinkTestUserResponse response = testUserService().generateMagicLinkForTestUser("someLoginId", mockUrl,
          DeliveryMethod.EMAIL, testUserLoginOptions());
      assertEquals("someLoginId", response.getLoginId());
      assertEquals("link", response.getLink());
      ClassicHttpRequest request = captor.getValue();
      assertEquals("POST", request.getMethod());
      assertTrue(request.getRequestUri().endsWith("/v1/mgmt/tests/generate/magiclink"));
      assertEquals("Bearer " + TestUtils.PROJECT_ID + ":" + TEST_USER_MANAGEMENT_KEY,
          request.getFirstHeader("Authorization").getValue());
      Map<?, ?> body = requestBody(request);
      assertEquals(4, body.size());
      assertEquals("someLoginId", body.get("loginId"));
      assertEquals("email", body.get("deliveryMethod"));
      assertEquals(mockUrl, body.get("redirectUrl"));
      assertFalse(body.containsKey("URI"));
      assertTestUserLoginOptions((Map<?, ?>) body.get("loginOptions"));
    }
  }

  @Test
  void testGenerateEnchantedLinkForTestUserWithLoginOptionsForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.generateEnchantedLinkForTestUser("", mockUrl, testUserLoginOptions()));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGenerateEnchantedLinkForTestUserWithLoginOptionsForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200,
        "{\"loginId\":\"someLoginId\",\"link\":\"link\",\"pendingRef\":\"pref\"}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      mockedHttpClients.when(HttpClients::createDefault).thenReturn(httpClient);
      EnchantedLinkTestUserResponse response = testUserService().generateEnchantedLinkForTestUser("someLoginId",
          mockUrl, testUserLoginOptions());
      assertEquals("someLoginId", response.getLoginId());
      assertEquals("link", response.getLink());
      assertEquals("pref", response.getPendingRef());
      ClassicHttpRequest request = captor.getValue();
      assertEquals("POST", request.getMethod());
      assertTrue(request.getRequestUri().endsWith("/v1/mgmt/tests/generate/enchantedlink"));
      assertEquals("Bearer " + TestUtils.PROJECT_ID + ":" + TEST_USER_MANAGEMENT_KEY,
          request.getFirstHeader("Authorization").getValue());
      Map<?, ?> body = requestBody(request);
      assertEquals(3, body.size());
      assertEquals("someLoginId", body.get("loginId"));
      assertEquals(mockUrl, body.get("redirectUrl"));
      assertFalse(body.containsKey("URI"));
      assertTestUserLoginOptions((Map<?, ?>) body.get("loginOptions"));
    }
  }

  private UserService testUserService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(TestUtils.PROJECT_ID)
        .managementKey(TEST_USER_MANAGEMENT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getUserService();
  }

  private static LoginOptions testUserLoginOptions() {
    return LoginOptions.builder()
        .stepup(true)
        .mfa(true)
        .customClaims(mapOf("k1", "v1"))
        .templateOptions(mapOf("t1", "v2"))
        .revokeOtherSessions(true)
        .revokeOtherSessionsTypes(new String[] {"web"})
        .locale("en")
        .templateId("tmpl")
        .tenantId("T1")
        .ssoAppId("app1")
        .pkceChallenge("Y2hhbGxlbmdl")
        .jwt("some-jwt")
        .build();
  }

  private static void assertTestUserLoginOptions(Map<?, ?> loginOptions) {
    assertEquals(11, loginOptions.size());
    assertEquals(true, loginOptions.get("stepup"));
    assertEquals(true, loginOptions.get("mfa"));
    assertEquals(mapOf("k1", "v1"), loginOptions.get("customClaims"));
    assertEquals(mapOf("t1", "v2"), loginOptions.get("templateOptions"));
    assertEquals(true, loginOptions.get("revokeOtherSessions"));
    assertEquals(Arrays.asList("web"), loginOptions.get("revokeOtherSessionsTypes"));
    assertEquals("en", loginOptions.get("locale"));
    assertEquals("tmpl", loginOptions.get("templateId"));
    assertEquals("T1", loginOptions.get("tenantId"));
    assertEquals("app1", loginOptions.get("ssoAppId"));
    assertEquals("Y2hhbGxlbmdl", loginOptions.get("pkceChallenge"));
  }

  @Test
  void testGenerateEmbeddedLinkForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.generateEmbeddedLink("", null, 0));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGenerateEmbeddedLinkForSuccess() {
    GenerateEmbeddedLinkResponse mockResponse = new GenerateEmbeddedLinkResponse("someToken");
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      String response = userService.generateEmbeddedLink("someLoginId", null, 0);
      Assertions.assertThat(response).isEqualTo("someToken");
    }
  }

  @Test
  void testSearchAllForSuccess() {
    UserResponse userResponse = mock(UserResponse.class);
    AllUsersResponseDetails allUsersResponse = new AllUsersResponseDetails(Arrays.asList(userResponse), 0);
    UserSearchRequest userSearchRequest = UserSearchRequest.builder().limit(6).page(1).build();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(allUsersResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      AllUsersResponseDetails response = userService.searchAll(userSearchRequest);
      Assertions.assertThat(response.getUsers().size()).isEqualTo(1);
    }
  }

  @Test
  void testSearchAllWithLockReasons() {
    AllUsersResponseDetails allUsersResponse = new AllUsersResponseDetails(Arrays.asList(new UserResponse()), 1);
    UserSearchRequest userSearchRequest = UserSearchRequest.builder()
        .lockReasons(Arrays.asList("password", "totp"))
        .tempLockReasons(Arrays.asList("recovery_codes"))
        .build();
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(allUsersResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      userService.searchAll(userSearchRequest);
      ArgumentCaptor<UserSearchRequest> captor = ArgumentCaptor.forClass(UserSearchRequest.class);
      verify(apiProxy).post(any(), captor.capture(), any());
      assertEquals(Arrays.asList("password", "totp"), captor.getValue().getLockReasons());
      assertEquals(Arrays.asList("recovery_codes"), captor.getValue().getTempLockReasons());
    }
  }

  @Test
  void testUserResponseDeserializesLockFields() throws Exception {
    UserResponse user = new ObjectMapper().readValue(
        "{\"userId\":\"u1\",\"lockReason\":\"password\",\"tempLockExpiration\":1791105360}",
        UserResponse.class);
    assertEquals("password", user.getLockReason());
    assertEquals(Long.valueOf(1791105360L), user.getTempLockExpiration());
    UserResponse none = new ObjectMapper().readValue("{\"userId\":\"u2\"}", UserResponse.class);
    assertNull(none.getLockReason());
    assertNull(none.getTempLockExpiration());
  }

  @Test
  void testSearchAllForInvalidLimit() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.searchAll(UserSearchRequest.builder().limit(-1).build()));
    assertNotNull(thrown);
    assertEquals("The limit argument is invalid", thrown.getMessage());
  }

  @Test
  void testSearchAllForInvalidPage() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.searchAll(UserSearchRequest.builder().page(-1).build()));
    assertNotNull(thrown);
    assertEquals("The page argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadUsersForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200,
        "{\"users\":[{\"userId\":\"u1\",\"loginIds\":[\"a@b.c\"],\"email\":\"a@b.c\","
            + "\"status\":\"enabled\"},{\"userId\":\"u2\",\"status\":\"disabled\"}],\"total\":2}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      AllUsersResponseDetails res = mgmtKeyUserService().loadUsers(Arrays.asList("u1", "u2"), true);
      assertEquals(2, res.getTotal());
      assertEquals(2, res.getUsers().size());
      assertEquals("u1", res.getUsers().get(0).getUserId());
      assertEquals(Arrays.asList("a@b.c"), res.getUsers().get(0).getLoginIds());
      assertEquals("a@b.c", res.getUsers().get(0).getEmail());
      assertEquals("enabled", res.getUsers().get(0).getStatus());
      assertEquals("u2", res.getUsers().get(1).getUserId());
      assertEquals("disabled", res.getUsers().get(1).getStatus());
      ClassicHttpRequest request = captor.getValue();
      assertEquals("POST", request.getMethod());
      assertTrue(request.getRequestUri().endsWith("/v1/mgmt/users/load"));
      assertEquals("Bearer " + MGMT_PROJECT_ID + ":" + MGMT_KEY, request.getFirstHeader("Authorization").getValue());
      assertEquals(mapOf("userIds", Arrays.asList("u1", "u2"), "includeInvalidUsers", true), requestBody(request));
    }
  }

  @Test
  void testLoadUsersSendsIncludeInvalidUsersFalse() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200, "{\"users\":null}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      AllUsersResponseDetails res = mgmtKeyUserService().loadUsers(Arrays.asList("u1"), false);
      assertEquals(mapOf("userIds", Arrays.asList("u1"), "includeInvalidUsers", false),
          requestBody(captor.getValue()));
      assertNull(res.getUsers());
      assertEquals(0, res.getTotal());
    }
  }

  @Test
  void testLoadUsersForEmptyUserIds() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.loadUsers(Collections.emptyList(), false));
    assertEquals("The User IDs argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> userService.loadUsers(null, false));
    assertEquals("The User IDs argument is invalid", thrown.getMessage());
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalFullCycle() {
    String loginId = TestUtils.getRandomName("u-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    List<String> additionalIdentifiers = Arrays.asList(TestUtils.getRandomName("u-"), TestUtils.getRandomName("u-"));
    // Create
    UserResponseDetails createResponse = userService.create(loginId,
        UserRequest.builder().email(email).verifiedEmail(true).phone(phone).verifiedPhone(true)
            .displayName("Testing Test").additionalIdentifiers(additionalIdentifiers).build());
    UserResponse user = createResponse.getUser();
    assertNotNull(user);
    Assertions.assertThat(user.getLoginIds()).contains(loginId);
    Assertions.assertThat(user.getLoginIds()).containsAll(additionalIdentifiers);
    assertEquals(email, user.getEmail());
    assertEquals("+15555555555", user.getPhone());
    assertEquals(true, user.getVerifiedEmail());
    assertEquals(true, user.getVerifiedPhone());
    assertEquals("Testing Test", user.getName());
    assertEquals("invited", user.getStatus());
    // Disable
    UserResponseDetails deactivateResponse = userService.deactivate(loginId);
    user = deactivateResponse.getUser();
    assertNotNull(user);
    assertEquals("disabled", user.getStatus());
    // Enable
    UserResponseDetails activateResponse = userService.activate(loginId);
    user = activateResponse.getUser();
    assertNotNull(user);
    assertEquals("enabled", user.getStatus());
    // Update
    UserResponseDetails updateResponse = userService.update(loginId, UserRequest.builder().email(email)
        .verifiedEmail(true).phone(phone).verifiedPhone(true).displayName("Testing Test1").build());
    user = updateResponse.getUser();
    assertNotNull(user);
    assertEquals("Testing Test1", user.getName());
    // Update individual fields
    userService.updateDisplayName(loginId, "Testing Test");
    userService.updateDisplayNames(loginId, "G Test", "M Test", "F Test");
    email = TestUtils.getRandomName("test-") + "@descope.com";
    userService.updateEmail(loginId, email, true);
    userService.updatePhone(loginId, "+1-555-555-6666", true);
    String newLoginId = TestUtils.getRandomName("u-");
    userService.updateLoginId(loginId, newLoginId);
    UserResponseDetails loadResponse = userService.load(newLoginId);
    user = loadResponse.getUser();
    assertNotNull(user);
    assertEquals(email, user.getEmail());
    assertEquals("+15555556666", user.getPhone());
    assertEquals(true, user.getVerifiedEmail());
    assertEquals(true, user.getVerifiedPhone());
    assertEquals("Testing Test", user.getName());
    assertEquals("G Test", user.getGivenName());
    assertEquals("M Test", user.getMiddleName());
    assertEquals("F Test", user.getFamilyName());
    assertEquals("enabled", user.getStatus());
    loadResponse = userService.loadByUserId(createResponse.getUser().getUserId());
    assertNotNull(user);
    assertEquals(email, user.getEmail());
    assertEquals("+15555556666", user.getPhone());
    assertEquals(true, user.getVerifiedEmail());
    assertEquals(true, user.getVerifiedPhone());
    assertEquals("Testing Test", user.getName());
    assertEquals("enabled", user.getStatus());
    AllUsersResponseDetails searchResponse = userService
        .searchAll(UserSearchRequest.builder()
          .fromCreatedTime(Instant.now().minus(Duration.ofMinutes(5)))
          .text("test")
          .build());
    boolean found = false;
    for (UserResponse u : searchResponse.getUsers()) {
      if (u.getUserId().equals(createResponse.getUser().getUserId())) {
        found = true;
        break;
      }
    }
    assertTrue(found);
    assertTrue(searchResponse.getTotal() > 0);
    PatchUserRequest pur = new PatchUserRequest();
    pur.setFamilyName("hurray patch works");
    userService.patch(newLoginId, pur);

    loadResponse = userService.loadByUserId(createResponse.getUser().getUserId());
    assertEquals(loadResponse.getUser().getFamilyName(), pur.getFamilyName());
    // Delete
    userService.delete(newLoginId);
  }

  // Conflict behavior on POST /v1/mgmt/user/update/email when the new email is already another
  // user's login ID (descope/etc#17716, #18009, #18488). Requires the login ID to be the email
  // itself, which is what makes the update hit the external-ID unique constraint.
  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalUpdateEmailWithFailOnConflictKeepsBothUsers() {
    String emailA = TestUtils.getRandomName("test-") + "@descope.com";
    String emailB = TestUtils.getRandomName("test-") + "@descope.com";
    String userIdA = userService.create(emailA,
        UserRequest.builder().email(emailA).verifiedEmail(true).build()).getUser().getUserId();
    String userIdB = userService.create(emailB,
        UserRequest.builder().email(emailB).verifiedEmail(true).build()).getUser().getUserId();
    try {
      DescopeException thrown = assertThrows(DescopeException.class,
          () -> userService.updateEmail(emailA, emailB, true, true));
      // The conflict answers E111127 / HTTP 409 once descope/backend#2657 is deployed, and the SDK
      // surfaces it as UserConflictException. Before that deploy the endpoint still answers the
      // generic E111112 / HTTP 500, so both are accepted here - drop the else branch once the
      // backend change is live everywhere.
      if (thrown instanceof UserConflictException) {
        assertEquals(ErrorCode.USER_UPDATE_CONFLICT, thrown.getCode());
      } else {
        assertNotNull(thrown.getCode());
      }
      // What must hold in any case: opting out of the merge leaves both users untouched.
      UserResponse userA = userService.loadByUserId(userIdA).getUser();
      assertEquals(emailA, userA.getEmail());
      Assertions.assertThat(userA.getLoginIds()).contains(emailA);
      UserResponse userB = userService.loadByUserId(userIdB).getUser();
      assertEquals(emailB, userB.getEmail());
      Assertions.assertThat(userB.getLoginIds()).contains(emailB);
    } finally {
      deleteUserQuietly(emailA);
      deleteUserQuietly(emailB);
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalUpdateEmailWithoutFailOnConflictDeletesTheOtherUser() {
    String emailA = TestUtils.getRandomName("test-") + "@descope.com";
    String emailB = TestUtils.getRandomName("test-") + "@descope.com";
    String userIdA = userService.create(emailA,
        UserRequest.builder().email(emailA).verifiedEmail(true).build()).getUser().getUserId();
    String userIdB = userService.create(emailB,
        UserRequest.builder().email(emailB).verifiedEmail(true).build()).getUser().getUserId();
    try {
      // Default behavior: the call succeeds and the colliding user is silently merged away.
      // This is the data loss failOnConflict exists to prevent, so it is asserted explicitly.
      UserResponse updated = userService.updateEmail(emailA, emailB, true).getUser();
      assertEquals(userIdA, updated.getUserId());
      assertEquals(emailB, updated.getEmail());
      assertThrows(DescopeException.class, () -> userService.loadByUserId(userIdB));
    } finally {
      deleteUserQuietly(emailB);
      deleteUserQuietly(emailA);
    }
  }

  private void deleteUserQuietly(String loginId) {
    try {
      userService.delete(loginId);
    } catch (DescopeException ignored) {
      // The user may already be gone - a merge deletes the colliding user.
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalTestUsers() {
    String loginId = TestUtils.getRandomName("u-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    // Create
    UserResponseDetails createResponse = userService.createTestUser(loginId, UserRequest.builder().email(email)
        .verifiedEmail(true).phone(phone).verifiedPhone(true).displayName("Testing Test").build());
    UserResponse user = createResponse.getUser();
    assertNotNull(user);
    Assertions.assertThat(user.getLoginIds()).contains(loginId);
    assertEquals(email, user.getEmail());
    assertEquals("+15555555555", user.getPhone());
    assertEquals(true, user.getVerifiedEmail());
    assertEquals(true, user.getVerifiedPhone());
    assertEquals("Testing Test", user.getName());
    assertEquals("invited", user.getStatus());
    assertEquals(true, user.getTest());
    AllUsersResponseDetails searchResponse = userService.searchAll(UserSearchRequest.builder().withTestUser(true)
        .phones(Arrays.asList(user.getPhone())).emails(Arrays.asList(user.getEmail())).build());
    boolean found = false;
    for (UserResponse u : searchResponse.getUsers()) {
      if (u.getUserId().equals(createResponse.getUser().getUserId())) {
        found = true;
        break;
      }
    }
    assertTrue(found);
    assertTrue(searchResponse.getTotal() > 0);
    searchResponse = userService
        .searchAll(UserSearchRequest.builder().testUsersOnly(true).emails(Arrays.asList(user.getEmail())).build());
    found = false;
    for (UserResponse u : searchResponse.getUsers()) {
      if (u.getUserId().equals(createResponse.getUser().getUserId())) {
        found = true;
        break;
      }
    }
    assertTrue(found);
    assertTrue(searchResponse.getTotal() > 0);
    // Delete
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalUserWithTenantAndRole() {
    String tenantName = TestUtils.getRandomName("t-");
    String tenantId = tenantService.create(tenantName, Arrays.asList(tenantName + ".com"));
    assertThat(tenantId).isNotBlank();
    String roleName1 = TestUtils.getRandomName("r-").substring(0, 20);
    roleService.create(roleName1, "", null);
    String roleName2 = TestUtils.getRandomName("r-").substring(0, 20);
    roleService.create(roleName2, "", null);
    String loginId = TestUtils.getRandomName("u-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    // Create
    UserResponseDetails createResponse = userService.create(loginId,
        UserRequest.builder().email(email).verifiedEmail(true).phone(phone).verifiedPhone(true)
            .displayName("Testing Test")
            .userTenants(
                Arrays.asList(
                  AssociatedTenant.builder().tenantId(tenantId).roleNames(Arrays.asList(roleName1, roleName2)).build()))
            .build());
    UserResponse user = createResponse.getUser();
    assertNotNull(user);
    assertThat(user.getLoginIds()).contains(loginId);
    assertEquals(email, user.getEmail());
    assertEquals("+15555555555", user.getPhone());
    assertEquals(true, user.getVerifiedEmail());
    assertEquals(true, user.getVerifiedPhone());
    assertEquals("Testing Test", user.getName());
    assertEquals("invited", user.getStatus());
    assertThat(user.getUserTenants()).containsExactly(AssociatedTenant.builder().tenantId(tenantId)
        .tenantName(tenantName).roleNames(Arrays.asList(roleName1, roleName2)).build());
    UserResponseDetails updateResponse = userService.update(loginId,
        UserRequest.builder().roleNames(
          Arrays.asList(roleName1, roleName2)).email(email).verifiedEmail(true).phone(phone)
            .verifiedPhone(true).displayName("Testing Test").build());
    user = updateResponse.getUser();
    assertNotNull(user);
    assertThat(user.getRoleNames()).containsExactlyInAnyOrder(roleName1, roleName2);
    // Patch
    UserResponseDetails patchResponse = userService.patch(loginId,
        PatchUserRequest.builder()
            .userTenants(
                Arrays.asList(AssociatedTenant.builder()
                    .tenantId(tenantId).roleNames(Arrays.asList(roleName1, roleName2)).build())).build());
    user = patchResponse.getUser();
    assertNotNull(user);
    assertThat(user.getUserTenants().size()).isEqualTo(1);
    assertThat(user.getUserTenants().get(0).getTenantId()).isEqualTo(tenantId);
    assertThat(user.getUserTenants().get(0).getTenantName()).isEqualTo(tenantName);
    assertThat(user.getUserTenants().get(0).getRoleNames()).containsExactlyInAnyOrder(roleName1, roleName2);
    // Search
    AllUsersResponseDetails searchByTenantRoleNames = userService.searchAll(
        UserSearchRequest.builder()
            .tenantRoleNames(
              mapOf(tenantId, RolesList.builder().values(
                Arrays.asList(roleName1, roleName2)).and(true).build())).build());
    boolean foundByRoleName = searchByTenantRoleNames.getUsers().stream()
        .anyMatch(u -> u.getUserId().equals(createResponse.getUser().getUserId()));
    assertTrue(foundByRoleName); 
    patchResponse = userService.patch(loginId,
        PatchUserRequest.builder()
            .userTenants(
                Arrays.asList(AssociatedTenant.builder()
                    .tenantId(tenantId).roleNames(Arrays.asList(roleName1)).build())).build());
    user = patchResponse.getUser();
    assertNotNull(user);
    searchByTenantRoleNames = userService.searchAll(
        UserSearchRequest.builder()
            .tenantRoleNames(
              mapOf(tenantId, RolesList.builder().values(
                Arrays.asList(roleName1, roleName2)).and(true).build())).build());
    foundByRoleName = searchByTenantRoleNames.getUsers().stream()
        .anyMatch(u -> u.getUserId().equals(createResponse.getUser().getUserId()));
    assertFalse(foundByRoleName); 
    // Delete
    userService.delete(loginId);
    tenantService.delete(tenantId);
    roleService.delete(roleName1);
    roleService.delete(roleName2);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalGenerateEmbeddedLink() {
    String loginId = TestUtils.getRandomName("u-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    // Create
    UserResponseDetails createResponse = userService.create(loginId, UserRequest.builder().email(email)
        .verifiedEmail(true).phone(phone).verifiedPhone(true).displayName("Testing Test").build());
    UserResponse user = createResponse.getUser();
    assertNotNull(user);
    Assertions.assertThat(user.getLoginIds()).contains(loginId);
    String token = userService.generateEmbeddedLink(loginId, null, 0);
    AuthenticationInfo authInfo = magicLinkService.verify(token);
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    token = userService.generateEmbeddedLink(loginId, mapOf("kuku", "kiki"), 0);
    final long now = System.currentTimeMillis();
    authInfo = magicLinkService.verify(token);
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    Map<String, Object> claims = authInfo.getToken().getClaims();
    // temporary
    @SuppressWarnings("unchecked")
    Map<String, Object> nsecClaims = Map.class.cast(claims.get("nsec"));
    assertEquals("kiki", nsecClaims == null ? claims.get("kuku") : nsecClaims.get("kuku"));

    // sleep till we are more than a sec than 'now'
    while ((System.currentTimeMillis() - 1000) < now) {
      try {
        Thread.sleep(100);
      } catch (Throwable thr) {
        fail("shouldn't happen");
      }
    }

    List<UserHistoryResponse> history = userService.history(Arrays.asList(user.getUserId()));
    assertThat(history).isNotEmpty();
    history = authenticationService.history(authInfo.getRefreshToken().getJwt());
    assertThat(history).isNotEmpty();
    // now logout and see that we logged out successfully
    userService.logoutUser(loginId);
    boolean gotExc = false;
    try {
      authenticationService.refreshSessionWithToken(authInfo.getToken().getJwt());
      fail("Refresh should fail after logout");
    } catch (DescopeException de) {
      gotExc = true;
    }
    assertEquals(true, gotExc);
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalGenerateEmbeddedLinkWithPhoneAsID() {
    String randomSaffix = String.valueOf(new Random().nextInt(1000));
    randomSaffix = new String(new char[4 - randomSaffix.length()]).replace("\0", "0") + randomSaffix;
    String phone = "+1-555-555-" + randomSaffix;
    String cleanPhone = "+1555555" + randomSaffix;
    // Create
    UserResponseDetails createResponse = userService.create(phone,
        UserRequest.builder().phone(phone).verifiedPhone(true).displayName("Testing Test").build());
    UserResponse user = createResponse.getUser();
    assertNotNull(user);
    Assertions.assertThat(user.getLoginIds()).contains(cleanPhone);
    String token = userService.generateEmbeddedLink(phone, null, 0);
    AuthenticationInfo authInfo = magicLinkService.verify(token);
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    UserResponseDetails userResp = userService.load(cleanPhone);
    assertNotNull(userResp.getUser());
    Assertions.assertThat(userResp.getUser().getLoginIds()).contains(cleanPhone);
    userService.delete(phone);
  }

  @Test
  void testGenerateSignUpEmbeddedLinkForEmptyLoginId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.generateSignUpEmbeddedLink("", null, false, false, null, 0));
    assertNotNull(thrown);
    assertEquals("The Login ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testGenerateSignUpEmbeddedLinkForSuccess() {
    GenerateEmbeddedLinkResponse mockResponse = new GenerateEmbeddedLinkResponse("someSignUpToken");
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(mockResponse).when(apiProxy).post(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      User user = User.builder().name("Test User").email("test@example.com").build();
      LoginOptions loginOptions = LoginOptions.builder().stepup(false).mfa(false).build();
      String response = userService.generateSignUpEmbeddedLink("someLoginId", user, true, false, loginOptions, 300);
      Assertions.assertThat(response).isEqualTo("someSignUpToken");
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalGenerateSignUpEmbeddedLink() {
    String loginId = TestUtils.getRandomName("signup-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    
    User user = User.builder()
        .name("Test Signup User")
        .email(email)
        .phone(phone)
        .build();
    
    LoginOptions loginOptions = LoginOptions.builder()
        .stepup(false)
        .mfa(false)
        .customClaims(mapOf("signup", true))
        .build();
    
    // Test generateSignUpEmbeddedLink with basic parameters
    String token = userService.generateSignUpEmbeddedLink(loginId, user, true, true, loginOptions, 300);
    assertNotNull(token);
    assertThat(token).isNotBlank();
    
    // Verify the token by using magic link verify
    AuthenticationInfo authInfo = magicLinkService.verify(token);
    assertNotNull(authInfo.getToken());
    assertThat(authInfo.getToken().getJwt()).isNotBlank();
    
    // Verify custom claims are present
    Map<String, Object> claims = authInfo.getToken().getClaims();
    assertThat(claims).containsKey("signup");
    assertEquals(true, claims.get("signup"));
    
    // Clean up - delete the created user
    try {
      userService.delete(loginId);
    } catch (DescopeException e) {
      // User might not exist if sign-up didn't complete, ignore
    }
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalBatch() throws Exception {
    String loginId = TestUtils.getRandomName("u-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    String name = "Kuku McKiki";
    // Create a password hash to test
    String password = "This is a test";
    SecureRandom random = new SecureRandom();
    byte[] salt = new byte[16];
    random.nextBytes(salt);
    KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, 128);
    SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
    byte[] hash = factory.generateSecret(spec).getEncoded();

    UsersBatchResponse res = userService.createBatch(Arrays.asList(BatchUserRequest.builder().loginId(loginId)
        .email(email).verifiedEmail(true).phone(phone).verifiedPhone(true).displayName(name)
        .hashedPassword(BatchUserPasswordHashed.builder()
            .pbkdf2(BatchUserPasswordPbkdf2.builder().type("sha1").hash(hash).salt(salt).iterations(65536).build())
            .build())
        .build()));
    assertNotNull(res);
    assertNotNull(res.getCreatedUsers());
    assertEquals(1, res.getCreatedUsers().size());
    assertTrue(res.getFailedUsers() == null || res.getFailedUsers().isEmpty());
    AuthenticationInfo authInfo = passwordService.signIn(loginId, password);
    assertNotNull(authInfo);
    assertNotNull(authInfo.getUser());
    assertEquals(email, authInfo.getUser().getEmail());
    assertEquals(name, authInfo.getUser().getName());
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalBatchWithShaPassword() throws Exception {
    String loginId = TestUtils.getRandomName("u-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    String name = "Sha User";
    String password = "This is a sha test";

    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    byte[] hashBytes = digest.digest(password.getBytes("UTF-8"));
    StringBuilder hexHash = new StringBuilder();
    for (byte b : hashBytes) {
      hexHash.append(String.format("%02x", b));
    }

    UsersBatchResponse res = userService.createBatch(Arrays.asList(BatchUserRequest.builder().loginId(loginId)
        .email(email).verifiedEmail(true).phone(phone).verifiedPhone(true).displayName(name)
        .hashedPassword(BatchUserPasswordHashed.builder()
            .sha(BatchUserPasswordSha.builder().type("sha256").hash(hexHash.toString()).build())
            .build())
        .build()));
    assertNotNull(res);
    assertNotNull(res.getCreatedUsers());
    assertEquals(1, res.getCreatedUsers().size());
    assertTrue(res.getFailedUsers() == null || res.getFailedUsers().isEmpty());
    AuthenticationInfo authInfo = passwordService.signIn(loginId, password);
    assertNotNull(authInfo);
    assertNotNull(authInfo.getUser());
    assertEquals(email, authInfo.getUser().getEmail());
    assertEquals(name, authInfo.getUser().getName());
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalBatchWithShaPasswordAndSalt() throws Exception {
    // Generate a random salt
    SecureRandom random = new SecureRandom();
    byte[] saltBytes = new byte[16];
    random.nextBytes(saltBytes);
    
    // Convert salt to hex string
    StringBuilder hexSalt = new StringBuilder();
    for (byte b : saltBytes) {
      hexSalt.append(String.format("%02x", b));
    }

    String loginId = TestUtils.getRandomName("u-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    String name = "Sha Salted User";
    String password = "This is a sha test with salt";

    // Create SHA-256 hash with salt (salt + password)
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    digest.update(password.getBytes("UTF-8"));
    byte[] hashBytes = digest.digest(saltBytes);
    StringBuilder hexHash = new StringBuilder();
    for (byte b : hashBytes) {
      hexHash.append(String.format("%02x", b));
    }

    UsersBatchResponse res = userService.createBatch(Arrays.asList(BatchUserRequest.builder().loginId(loginId)
        .email(email).verifiedEmail(true).phone(phone).verifiedPhone(true).displayName(name)
        .hashedPassword(BatchUserPasswordHashed.builder()
            .sha(BatchUserPasswordSha.builder()
                .type("sha256")
                .hash(hexHash.toString())
                .salt(hexSalt.toString())
                .build())
            .build())
        .build()));
    assertNotNull(res);
    assertNotNull(res.getCreatedUsers());
    assertEquals(1, res.getCreatedUsers().size());
    assertTrue(res.getFailedUsers() == null || res.getFailedUsers().isEmpty());
    AuthenticationInfo authInfo = passwordService.signIn(loginId, password);
    assertNotNull(authInfo);
    assertNotNull(authInfo.getUser());
    assertEquals(email, authInfo.getUser().getEmail());
    assertEquals(name, authInfo.getUser().getName());
    userService.delete(loginId);
  }

  @RetryingTest(value = 3, suspendForMs = 30000, onExceptions = RateLimitExceededException.class)
  void testFunctionalSetActivePassword() {
    String loginId = TestUtils.getRandomName("u-");
    String email = TestUtils.getRandomName("test-") + "@descope.com";
    String phone = "+1-555-555-5555";
    // Create
    UserResponseDetails createResponse = userService.create(loginId, UserRequest.builder().email(email)
        .verifiedEmail(true).phone(phone).verifiedPhone(true).displayName("Testing Test").build());
    UserResponse user = createResponse.getUser();
    assertNotNull(user);
    Assertions.assertThat(user.getLoginIds()).contains(loginId);
    assertEquals("Testing Test", user.getName());
    assertEquals("invited", user.getStatus());
    // Set password
    String password = "WASD+ijklll12!";
    userService.setActivePassword(loginId, password);
    AuthenticationInfo authInfo = passwordService.signIn(loginId, password);
    assertNotNull(authInfo);
    assertNotNull(authInfo.getUser());
    Assertions.assertThat(authInfo.getUser().getLoginIds()).contains(loginId);
    // Delete
    userService.delete(loginId);
  }

  @Test
  void testLogoutSessionsCreatedBetweenForNullBeforeAndAfter() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.logoutSessionsCreatedBetween(null, null, null));
    assertNotNull(thrown);
    assertEquals("The Before or After argument is invalid", thrown.getMessage());
  }

  @Test
  void testLogoutSessionsCreatedBetweenForNullBefore() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200,
        "{\"id\":\"r1\",\"after\":\"2026-01-01T00:00:00Z\",\"before\":\"2026-02-01T10:30:00Z\"}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      final LogoutSessionRange range = userService.logoutSessionsCreatedBetween(
          null, Instant.parse("2026-01-01T00:00:00Z"), null);
      Map<?, ?> body = requestBody(captor.getValue());
      assertEquals(1, body.size());
      assertEquals("2026-01-01T00:00:00Z", body.get("sessionsCreatedAfter"));
      assertFalse(body.containsKey("sessionsCreatedBefore"));
      assertEquals(Instant.parse("2026-01-01T00:00:00Z"), range.getAfter());
      assertEquals(Instant.parse("2026-02-01T10:30:00Z"), range.getBefore());
    }
  }

  @Test
  void testDeleteLogoutSessionRangeForEmptyId() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> userService.deleteLogoutSessionRange(""));
    assertNotNull(thrown);
    assertEquals("The ID argument is invalid", thrown.getMessage());
  }

  @Test
  void testLogoutSessionsCreatedBetweenForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200,
        "{\"id\":\"r1\",\"after\":\"2026-01-01T00:00:00Z\",\"before\":\"2026-02-01T10:30:00Z\","
            + "\"sessionTypes\":[\"web\"]}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      final LogoutSessionRange range = userService.logoutSessionsCreatedBetween(
          Instant.parse("2026-02-01T10:30:00Z"), Instant.parse("2026-01-01T00:00:00Z"), Arrays.asList("web"));
      Map<?, ?> body = requestBody(captor.getValue());
      assertTrue(captor.getValue().getRequestUri().endsWith("/v1/mgmt/user/logout/sessions"));
      assertEquals("2026-02-01T10:30:00Z", body.get("sessionsCreatedBefore"));
      assertEquals("2026-01-01T00:00:00Z", body.get("sessionsCreatedAfter"));
      assertEquals(Arrays.asList("web"), body.get("sessionTypes"));
      assertEquals("r1", range.getId());
      assertEquals(Instant.parse("2026-01-01T00:00:00Z"), range.getAfter());
      assertEquals(Instant.parse("2026-02-01T10:30:00Z"), range.getBefore());
      assertEquals(Arrays.asList("web"), range.getSessionTypes());
    }
  }

  @Test
  void testLogoutSessionsCreatedBetweenOpenEnded() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200,
        "{\"id\":\"r1\",\"after\":\"1970-01-01T00:00:00Z\",\"before\":\"2026-02-01T10:30:00Z\"}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      final LogoutSessionRange range = userService.logoutSessionsCreatedBetween(
          Instant.parse("2026-02-01T10:30:00Z"), null, null);
      Map<?, ?> body = requestBody(captor.getValue());
      assertEquals(1, body.size());
      assertEquals("2026-02-01T10:30:00Z", body.get("sessionsCreatedBefore"));
      assertFalse(body.containsKey("sessionsCreatedAfter"));
      assertFalse(body.containsKey("sessionTypes"));
      assertEquals(Instant.EPOCH, range.getAfter());
      assertEquals(Collections.emptyList(), range.getSessionTypes());
    }
  }

  @Test
  void testListLogoutSessionRangesForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200,
        "{\"ranges\":[{\"id\":\"r1\",\"after\":\"1970-01-01T00:00:00Z\",\"before\":\"2026-02-01T10:30:00Z\","
            + "\"sessionTypes\":[]},{\"id\":\"r2\",\"after\":\"2026-01-01T00:00:00Z\","
            + "\"before\":\"2026-01-02T00:00:00Z\",\"sessionTypes\":[\"web\",\"mobile\"]}]}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      List<LogoutSessionRange> ranges = userService.listLogoutSessionRanges();
      assertTrue(captor.getValue().getRequestUri().endsWith("/v1/mgmt/user/logout/sessions/list"));
      assertTrue(requestBody(captor.getValue()).isEmpty());
      assertEquals(2, ranges.size());
      assertEquals("r1", ranges.get(0).getId());
      assertEquals(Instant.EPOCH, ranges.get(0).getAfter());
      assertEquals(Instant.parse("2026-02-01T10:30:00Z"), ranges.get(0).getBefore());
      assertEquals("r2", ranges.get(1).getId());
      assertEquals(Instant.parse("2026-01-01T00:00:00Z"), ranges.get(1).getAfter());
      assertEquals(Arrays.asList("web", "mobile"), ranges.get(1).getSessionTypes());
    }
  }

  @Test
  void testDeleteLogoutSessionRangeForSuccess() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 200, "{}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      userService.deleteLogoutSessionRange("r1");
      assertTrue(captor.getValue().getRequestUri().endsWith("/v1/mgmt/user/logout/sessions/delete"));
      assertEquals(mapOf("id", "r1"), requestBody(captor.getValue()));
    }
  }

  @Test
  void testDeleteLogoutSessionRangeNotFound() throws Exception {
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mockHttpClient(captor, 404,
        "{\"errorDescription\":\"Logout session range not found\"}");
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      ServerCommonException thrown = assertThrows(ServerCommonException.class,
          () -> userService.deleteLogoutSessionRange("unknown"));
      assertEquals("404", thrown.getCode());
      assertEquals("Logout session range not found", thrown.getMessage());
    }
  }

  private static final String MGMT_PROJECT_ID = "P123456789012345678901234567";
  private static final String MGMT_KEY = "some-management-key";

  private UserService mgmtKeyUserService() {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(MGMT_PROJECT_ID)
        .managementKey(MGMT_KEY)
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    return ManagementServiceBuilder.buildServices(client).getUserService();
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private CloseableHttpClient mockHttpClient(ArgumentCaptor<ClassicHttpRequest> captor, int statusCode,
      String responseBody) throws IOException {
    CloseableHttpClient httpClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> {
      ClassicHttpResponse response = mock(ClassicHttpResponse.class);
      when(response.getCode()).thenReturn(statusCode);
      HttpEntity entity = mock(HttpEntity.class);
      when(entity.getContent())
          .thenReturn(new ByteArrayInputStream(responseBody.getBytes(StandardCharsets.UTF_8)));
      when(response.getEntity()).thenReturn(entity);
      return ((HttpClientResponseHandler) inv.getArgument(1)).handleResponse(response);
    }).when(httpClient).execute(captor.capture(), any(HttpClientResponseHandler.class));
    return httpClient;
  }

  private Map<?, ?> requestBody(ClassicHttpRequest request) throws IOException {
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new ObjectMapper().readValue(bs.toByteArray(), Map.class);
  }
}
