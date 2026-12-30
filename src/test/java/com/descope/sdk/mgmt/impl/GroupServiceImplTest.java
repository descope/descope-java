package com.descope.sdk.mgmt.impl;

import static com.descope.utils.CollectionUtils.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.client.SdkInfo;
import com.descope.model.group.Group;
import com.descope.model.group.GroupFGARelation;
import com.descope.model.group.GroupImportRequest;
import com.descope.model.group.GroupImportResponse;
import com.descope.model.group.GroupImportResult;
import com.descope.model.group.GroupMember;
import com.descope.model.group.GroupRequest;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.proxy.impl.HttpClientsStub;
import com.descope.sdk.TestUtils;
import com.descope.sdk.mgmt.GroupService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class GroupServiceImplTest {

  private final Group mockGroup = Mockito.mock(Group.class);
  private final List<Group> groups = Arrays.asList(mockGroup);
  private GroupService groupService;

  @BeforeEach
  void setUp() {
    Client client = TestUtils.getClient();
    this.groupService =
        ManagementServiceBuilder.buildServices(client).getGroupService();
  }

  @Test
  void testLoadAllGroupsForEmptyTenantID() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> groupService.loadAllGroups(""));
    assertNotNull(thrown);
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllGroupsForSuccess() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(groups).when(apiProxy).postAndGetArray(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      List<Group> response = groupService.loadAllGroups("someTenantId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testLoadAllGroupsForMembersForEmptyTenantID() {
    List<String> userIds = Arrays.asList("user1", "user2");
    List<String> loginIds = Arrays.asList("loginId1", "loginId2");
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> groupService.loadAllGroupsForMembers("", userIds, loginIds));
    assertNotNull(thrown);
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllGroupsForMembersForEmptyUserIds() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () ->
                groupService.loadAllGroupsForMembers(
                    "someTenantId", new ArrayList<>(), new ArrayList<>()));
    assertNotNull(thrown);
    assertEquals("The userIDs and loginIDs argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllGroupsForMembersForSuccess() {
    List<String> userIds = Arrays.asList("user1", "user2");
    List<String> loginIds = Arrays.asList("loginId1", "loginId2");
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(groups).when(apiProxy).postAndGetArray(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      List<Group> response = groupService.loadAllGroupsForMembers("someTenantId", userIds, loginIds);
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testLoadAllGroupMembersForEmptyTenantID() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class, () -> groupService.loadAllGroupMembers("", "groupId"));
    assertNotNull(thrown);
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllGroupMembersForEmptyGroupId() {
    ServerCommonException thrown =
        assertThrows(
            ServerCommonException.class,
            () -> groupService.loadAllGroupMembers("someTenantId", ""));
    assertNotNull(thrown);
    assertEquals("The GroupID argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllGroupMembers() {
    ApiProxy apiProxy = mock(ApiProxy.class);
    doReturn(groups).when(apiProxy).postAndGetArray(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      List<Group> response = groupService.loadAllGroupMembers("someTenantId", "groupId");
      Assertions.assertThat(response).isNotNull();
    }
  }

  @Test
  void testLoadAllGroupsReturnsGroups() {
    assertGroups(loadFromServerJson(() -> groupService.loadAllGroups("someTenantId")));
  }

  @Test
  void testLoadAllGroupsForMembersReturnsGroups() {
    assertGroups(loadFromServerJson(() -> groupService.loadAllGroupsForMembers(
        "someTenantId", Arrays.asList("user1"), Arrays.asList("loginId1"))));
  }

  @Test
  void testLoadAllGroupMembersReturnsGroups() {
    assertGroups(
        loadFromServerJson(() -> groupService.loadAllGroupMembers("someTenantId", "groupId")));
  }

  // The endpoints return a bare JSON array of groups
  private static final String GROUPS_JSON = "[{\"id\":\"g1\",\"display\":\"Group 1\","
      + "\"source\":\"scim\",\"ssoId\":\"default_ssoid\","
      + "\"members\":[{\"loginId\":\"l1\",\"userId\":\"u1\",\"display\":\"User 1\"}]}]";

  private List<Group> loadFromServerJson(Supplier<List<Group>> call) {
    // Deserialize like the real proxy does, for whichever proxy method is called
    ObjectMapper objectMapper =
        new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    ApiProxy apiProxy = mock(ApiProxy.class);
    doAnswer(inv -> objectMapper.readValue(GROUPS_JSON, (Class<?>) inv.getArgument(2)))
        .when(apiProxy).post(any(), any(), any());
    doAnswer(inv -> objectMapper.readValue(GROUPS_JSON, (TypeReference<?>) inv.getArgument(2)))
        .when(apiProxy).postAndGetArray(any(), any(), any());
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      return call.get();
    }
  }

  private static void assertGroups(List<Group> response) {
    Assertions.assertThat(response).hasSize(1);
    Group group = response.get(0);
    assertEquals("g1", group.getId());
    assertEquals("Group 1", group.getDisplay());
    Assertions.assertThat(group.getMembers()).hasSize(1);
    GroupMember member = group.getMembers().get(0);
    assertEquals("l1", member.getLoginID());
    assertEquals("u1", member.getUserID());
    assertEquals("User 1", member.getDisplay());
    assertEquals("default_ssoid", group.getSsoId());
    assertEquals("scim", group.getSource());
  }

  @Test
  void testLoadAllGroupsWithSsoId() throws Exception {
    ClassicHttpRequest request =
        sendRequest(gs -> assertGroups(gs.loadAllGroups("someTenantId", "sso-1")));
    Map<?, ?> body = assertRequest(request, "/v1/mgmt/group/all");
    assertEquals("someTenantId", body.get("tenantId"));
    assertEquals("sso-1", body.get("ssoId"));
  }

  @Test
  void testLoadAllGroupsWithoutSsoIdOmitsIt() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> gs.loadAllGroups("someTenantId"));
    assertFalse(assertRequest(request, "/v1/mgmt/group/all").containsKey("ssoId"));
    request = sendRequest(gs -> gs.loadAllGroups("someTenantId", ""));
    assertFalse(assertRequest(request, "/v1/mgmt/group/all").containsKey("ssoId"));
  }

  @Test
  void testLoadAllGroupsWithSsoIdForEmptyTenantID() {
    ServerCommonException thrown =
        assertThrows(ServerCommonException.class, () -> groupService.loadAllGroups("", "sso-1"));
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllGroupsForMembersWithSsoId() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> assertGroups(gs.loadAllGroupsForMembers(
        "someTenantId", Arrays.asList("user1"), Arrays.asList("loginId1"), "sso-1")));
    Map<?, ?> body = assertRequest(request, "/v1/mgmt/group/member/all");
    assertEquals("someTenantId", body.get("tenantId"));
    assertEquals(Arrays.asList("user1"), body.get("userIds"));
    assertEquals(Arrays.asList("loginId1"), body.get("loginIds"));
    assertEquals("sso-1", body.get("ssoId"));
  }

  @Test
  void testLoadAllGroupsForMembersWithoutSsoIdOmitsIt() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> gs.loadAllGroupsForMembers(
        "someTenantId", Arrays.asList("user1"), Collections.emptyList()));
    assertFalse(assertRequest(request, "/v1/mgmt/group/member/all").containsKey("ssoId"));
  }

  @Test
  void testLoadAllGroupsForMembersWithSsoIdForInvalidArguments() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> groupService.loadAllGroupsForMembers("", Arrays.asList("user1"), Arrays.asList("l1"), "sso-1"));
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class, () -> groupService.loadAllGroupsForMembers(
        "someTenantId", new ArrayList<>(), new ArrayList<>(), "sso-1"));
    assertEquals("The userIDs and loginIDs argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllGroupMembersWithSsoId() throws Exception {
    ClassicHttpRequest request =
        sendRequest(gs -> assertGroups(gs.loadAllGroupMembers("someTenantId", "groupId", "sso-1")));
    Map<?, ?> body = assertRequest(request, "/v1/mgmt/group/members");
    assertEquals("someTenantId", body.get("tenantId"));
    assertEquals("groupId", body.get("groupId"));
    assertEquals("sso-1", body.get("ssoId"));
  }

  @Test
  void testLoadAllGroupMembersWithoutSsoIdOmitsIt() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> gs.loadAllGroupMembers("someTenantId", "groupId"));
    assertFalse(assertRequest(request, "/v1/mgmt/group/members").containsKey("ssoId"));
  }

  @Test
  void testLoadAllGroupMembersWithSsoIdForInvalidArguments() {
    ServerCommonException thrown = assertThrows(ServerCommonException.class,
        () -> groupService.loadAllGroupMembers("", "groupId", "sso-1"));
    assertEquals("The TenantId argument is invalid", thrown.getMessage());
    thrown = assertThrows(ServerCommonException.class,
        () -> groupService.loadAllGroupMembers("someTenantId", "", "sso-1"));
    assertEquals("The GroupID argument is invalid", thrown.getMessage());
  }

  private static final String CUSTOM_GROUP_FIELDS = "\"id\":\"g2\",\"display\":\"Engineering\","
      + "\"description\":\"All engineers\",\"source\":\"custom\",\"ssoId\":\"\",\"roleNames\":[\"Editor\"],"
      + "\"fgaRelations\":[{\"resource\":\"doc1\",\"relationDefinition\":\"viewer\",\"namespace\":\"doc\"}]";
  // The write endpoints return the group under "group", without its members
  private static final String GROUP_JSON = "{\"group\":{" + CUSTOM_GROUP_FIELDS + "}}";
  private static final String IMPORT_JSON = "{\"results\":["
      + "{\"tenantId\":\"t1\",\"name\":\"Engineering\",\"groupId\":\"g2\",\"created\":true},"
      + "{\"tenantId\":\"t1\",\"name\":\"Sales\",\"groupId\":\"g3\"},"
      + "{\"tenantId\":\"t2\",\"name\":\"Ops\",\"failure\":\"role not found\"}]}";
  private static final String ERROR_JSON = "{\"errorCode\":\"E011001\",\"errorDescription\":\"bad request\"}";
  private static final GroupFGARelation FGA_RELATION = new GroupFGARelation("doc1", "viewer", "doc");
  private static final Map<String, String> FGA_RELATION_BODY =
      mapOf("resource", "doc1", "relationDefinition", "viewer", "namespace", "doc");

  private static void assertCustomGroup(Group group) {
    assertEquals("g2", group.getId());
    assertEquals("Engineering", group.getDisplay());
    assertEquals("All engineers", group.getDescription());
    assertEquals("custom", group.getSource());
    assertEquals("", group.getSsoId());
    assertEquals(Arrays.asList("Editor"), group.getRoleNames());
    assertEquals(Arrays.asList(FGA_RELATION), group.getFgaRelations());
  }

  // What a write endpoint returns: the custom group, without its members
  private static void assertWrittenGroup(Group group) {
    assertCustomGroup(group);
    assertNull(group.getMembers());
  }

  private static void assertInvalidArgument(String argument, GroupCall call, GroupService gs) {
    ServerCommonException thrown = assertThrows(ServerCommonException.class, () -> call.run(gs));
    assertEquals("The " + argument + " argument is invalid", thrown.getMessage());
  }

  @Test
  void testLoadAllGroupsReturnsCustomGroups() throws Exception {
    String json = "[{" + CUSTOM_GROUP_FIELDS
        + ",\"members\":[{\"loginId\":\"l1\",\"userId\":\"u1\",\"display\":\"\"}]}]";
    List<Group> loaded = new ArrayList<>();
    sendRequest(gs -> loaded.addAll(gs.loadAllGroups("someTenantId")), 200, json);
    Assertions.assertThat(loaded).hasSize(1);
    assertCustomGroup(loaded.get(0));
    assertEquals(Arrays.asList(new GroupMember("l1", "u1", "")), loaded.get(0).getMembers());
  }

  @Test
  void testGroupConstructorsFromBeforeCustomGroups() {
    List<GroupMember> members = Arrays.asList(new GroupMember("l1", "u1", "User 1"));
    Group group = new Group("g1", "Group 1", members);
    assertEquals("g1", group.getId());
    assertEquals("Group 1", group.getDisplay());
    assertEquals(members, group.getMembers());
    assertNull(group.getSsoId());
    group = new Group("g1", "Group 1", members, "sso-1");
    assertEquals("sso-1", group.getSsoId());
    assertNull(group.getDescription());
    assertNull(group.getSource());
    assertNull(group.getRoleNames());
    assertNull(group.getFgaRelations());
  }

  @Test
  void testCreate() throws Exception {
    GroupRequest groupRequest = GroupRequest.builder()
        .name("Engineering")
        .description("All engineers")
        .roleNames(Arrays.asList("Editor"))
        .userIds(Arrays.asList("user1"))
        .loginIds(Arrays.asList("loginId1"))
        .fgaRelations(Arrays.asList(FGA_RELATION))
        .build();
    ClassicHttpRequest request =
        sendRequest(gs -> assertWrittenGroup(gs.create("someTenantId", groupRequest)), 200, GROUP_JSON);
    Map<?, ?> body = assertRequest(request, "/v1/mgmt/group/create");
    assertEquals("someTenantId", body.get("tenantId"));
    assertEquals("Engineering", body.get("name"));
    assertEquals("All engineers", body.get("description"));
    assertEquals(Arrays.asList("Editor"), body.get("roleNames"));
    assertEquals(Arrays.asList("user1"), body.get("userIds"));
    assertEquals(Arrays.asList("loginId1"), body.get("loginIds"));
    assertEquals(Arrays.asList(FGA_RELATION_BODY), body.get("fgaRelations"));
    assertEquals(7, body.size());
  }

  @Test
  void testCreateWithOnlyNameOmitsTheRest() throws Exception {
    ClassicHttpRequest request = sendRequest(
        gs -> gs.create("someTenantId", GroupRequest.builder().name("Engineering").build()), 200, GROUP_JSON);
    assertEquals(mapOf("tenantId", "someTenantId", "name", "Engineering"),
        assertRequest(request, "/v1/mgmt/group/create"));
  }

  @Test
  void testCreateForInvalidArguments() {
    GroupRequest groupRequest = GroupRequest.builder().name("Engineering").build();
    assertInvalidArgument("TenantId", gs -> gs.create("", groupRequest), groupService);
    assertInvalidArgument("Name", gs -> gs.create("someTenantId", null), groupService);
    assertInvalidArgument("Name", gs -> gs.create("someTenantId", new GroupRequest()), groupService);
    assertInvalidArgument("Name",
        gs -> gs.create("someTenantId", GroupRequest.builder().name(" ").build()), groupService);
  }

  @Test
  void testUpdate() throws Exception {
    GroupRequest groupRequest = GroupRequest.builder()
        .name("Engineering")
        .description("All engineers")
        .roleNames(Arrays.asList("Editor"))
        .fgaRelations(Arrays.asList(FGA_RELATION))
        .build();
    ClassicHttpRequest request =
        sendRequest(gs -> assertWrittenGroup(gs.update("someTenantId", "g2", groupRequest)), 200, GROUP_JSON);
    Map<?, ?> body = assertRequest(request, "/v1/mgmt/group/update");
    assertEquals("someTenantId", body.get("tenantId"));
    assertEquals("g2", body.get("groupId"));
    assertEquals("Engineering", body.get("name"));
    assertEquals("All engineers", body.get("description"));
    assertEquals(Arrays.asList("Editor"), body.get("roleNames"));
    assertEquals(Arrays.asList(FGA_RELATION_BODY), body.get("fgaRelations"));
    assertEquals(6, body.size());
  }

  @Test
  void testUpdateWithOnlyNameOmitsTheRest() throws Exception {
    ClassicHttpRequest request = sendRequest(
        gs -> gs.update("someTenantId", "g2", GroupRequest.builder().name("Engineering").build()), 200, GROUP_JSON);
    assertEquals(mapOf("tenantId", "someTenantId", "groupId", "g2", "name", "Engineering"),
        assertRequest(request, "/v1/mgmt/group/update"));
  }

  @Test
  void testUpdateForInvalidArguments() {
    GroupRequest groupRequest = GroupRequest.builder().name("Engineering").build();
    assertInvalidArgument("TenantId", gs -> gs.update("", "g2", groupRequest), groupService);
    assertInvalidArgument("GroupID", gs -> gs.update("someTenantId", "", groupRequest), groupService);
    assertInvalidArgument("Name", gs -> gs.update("someTenantId", "g2", null), groupService);
    assertInvalidArgument("Name", gs -> gs.update("someTenantId", "g2", new GroupRequest()), groupService);
    // An update does not change the members, so a request that has them is rejected
    assertInvalidArgument("userIds and loginIds", gs -> gs.update("someTenantId", "g2",
        GroupRequest.builder().name("Engineering").userIds(Arrays.asList("user1")).build()), groupService);
    assertInvalidArgument("userIds and loginIds", gs -> gs.update("someTenantId", "g2",
        GroupRequest.builder().name("Engineering").loginIds(Arrays.asList("loginId1")).build()), groupService);
  }

  @Test
  void testDelete() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> gs.delete("someTenantId", "g2"), 200, "{}");
    assertEquals(mapOf("tenantId", "someTenantId", "groupId", "g2"),
        assertRequest(request, "/v1/mgmt/group/delete"));
  }

  @Test
  void testDeleteForInvalidArguments() {
    assertInvalidArgument("TenantId", gs -> gs.delete("", "g2"), groupService);
    assertInvalidArgument("GroupID", gs -> gs.delete("someTenantId", ""), groupService);
  }

  @Test
  void testAddMembers() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> assertWrittenGroup(gs.addMembers(
        "someTenantId", "g2", Arrays.asList("user1"), Arrays.asList("loginId1"))), 200, GROUP_JSON);
    assertMembersRequest(request, "/v1/mgmt/group/update/member/add");
  }

  @Test
  void testRemoveMembers() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> assertWrittenGroup(gs.removeMembers(
        "someTenantId", "g2", Arrays.asList("user1"), Arrays.asList("loginId1"))), 200, GROUP_JSON);
    assertMembersRequest(request, "/v1/mgmt/group/update/member/remove");
  }

  private static void assertMembersRequest(ClassicHttpRequest request, String path) throws Exception {
    Map<?, ?> body = assertRequest(request, path);
    assertEquals("someTenantId", body.get("tenantId"));
    assertEquals("g2", body.get("groupId"));
    assertEquals(Arrays.asList("user1"), body.get("userIds"));
    assertEquals(Arrays.asList("loginId1"), body.get("loginIds"));
    assertEquals(4, body.size());
  }

  @Test
  void testAddAndRemoveMembersByUserIdsOrLoginIdsOnly() throws Exception {
    ClassicHttpRequest request = sendRequest(
        gs -> gs.addMembers("someTenantId", "g2", Arrays.asList("user1"), null), 200, GROUP_JSON);
    assertEquals(mapOf("tenantId", "someTenantId", "groupId", "g2", "userIds", Arrays.asList("user1")),
        assertRequest(request, "/v1/mgmt/group/update/member/add"));
    request = sendRequest(
        gs -> gs.removeMembers("someTenantId", "g2", null, Arrays.asList("loginId1")), 200, GROUP_JSON);
    assertEquals(mapOf("tenantId", "someTenantId", "groupId", "g2", "loginIds", Arrays.asList("loginId1")),
        assertRequest(request, "/v1/mgmt/group/update/member/remove"));
  }

  @Test
  void testAddAndRemoveMembersForInvalidArguments() {
    List<String> ids = Arrays.asList("id1");
    assertInvalidArgument("TenantId", gs -> gs.addMembers("", "g2", ids, ids), groupService);
    assertInvalidArgument("GroupID", gs -> gs.addMembers("someTenantId", "", ids, ids), groupService);
    assertInvalidArgument("userIDs and loginIDs",
        gs -> gs.addMembers("someTenantId", "g2", null, null), groupService);
    assertInvalidArgument("userIDs and loginIDs",
        gs -> gs.addMembers("someTenantId", "g2", new ArrayList<>(), new ArrayList<>()), groupService);
    assertInvalidArgument("TenantId", gs -> gs.removeMembers("", "g2", ids, ids), groupService);
    assertInvalidArgument("GroupID", gs -> gs.removeMembers("someTenantId", "", ids, ids), groupService);
    assertInvalidArgument("userIDs and loginIDs",
        gs -> gs.removeMembers("someTenantId", "g2", null, null), groupService);
    assertInvalidArgument("userIDs and loginIDs",
        gs -> gs.removeMembers("someTenantId", "g2", new ArrayList<>(), new ArrayList<>()), groupService);
  }

  @Test
  void testAddRoles() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> assertWrittenGroup(
        gs.addRoles("someTenantId", "g2", Arrays.asList("Editor"))), 200, GROUP_JSON);
    assertEquals(mapOf("tenantId", "someTenantId", "groupId", "g2", "roleNames", Arrays.asList("Editor")),
        assertRequest(request, "/v1/mgmt/group/update/role/add"));
  }

  @Test
  void testRemoveRoles() throws Exception {
    ClassicHttpRequest request = sendRequest(gs -> assertWrittenGroup(
        gs.removeRoles("someTenantId", "g2", Arrays.asList("Editor"))), 200, GROUP_JSON);
    assertEquals(mapOf("tenantId", "someTenantId", "groupId", "g2", "roleNames", Arrays.asList("Editor")),
        assertRequest(request, "/v1/mgmt/group/update/role/remove"));
  }

  @Test
  void testAddAndRemoveRolesForInvalidArguments() {
    List<String> roles = Arrays.asList("Editor");
    assertInvalidArgument("TenantId", gs -> gs.addRoles("", "g2", roles), groupService);
    assertInvalidArgument("GroupID", gs -> gs.addRoles("someTenantId", "", roles), groupService);
    assertInvalidArgument("roleNames", gs -> gs.addRoles("someTenantId", "g2", null), groupService);
    assertInvalidArgument("roleNames", gs -> gs.addRoles("someTenantId", "g2", new ArrayList<>()), groupService);
    assertInvalidArgument("TenantId", gs -> gs.removeRoles("", "g2", roles), groupService);
    assertInvalidArgument("GroupID", gs -> gs.removeRoles("someTenantId", "", roles), groupService);
    assertInvalidArgument("roleNames", gs -> gs.removeRoles("someTenantId", "g2", null), groupService);
    assertInvalidArgument("roleNames",
        gs -> gs.removeRoles("someTenantId", "g2", new ArrayList<>()), groupService);
  }

  @Test
  void testImportGroups() throws Exception {
    List<GroupImportRequest> groups = Arrays.asList(
        GroupImportRequest.builder()
            .tenantId("t1")
            .name("Engineering")
            .description("All engineers")
            .roleNames(Arrays.asList("Editor"))
            .userIds(Arrays.asList("user1"))
            .loginIds(Arrays.asList("loginId1"))
            .build(),
        GroupImportRequest.builder().tenantId("t1").name("Sales").build(),
        GroupImportRequest.builder().tenantId("t2").name("Ops").roleNames(Arrays.asList("Missing")).build());
    List<GroupImportResult> results = new ArrayList<>();
    ClassicHttpRequest request = sendRequest(gs -> results.addAll(gs.importGroups(groups)), 200, IMPORT_JSON);
    Map<?, ?> body = assertRequest(request, "/v1/mgmt/group/import");
    assertEquals(1, body.size());
    List<?> sent = (List<?>) body.get("groups");
    Assertions.assertThat(sent).hasSize(3);
    Map<?, ?> first = (Map<?, ?>) sent.get(0);
    assertEquals("t1", first.get("tenantId"));
    assertEquals("Engineering", first.get("name"));
    assertEquals("All engineers", first.get("description"));
    assertEquals(Arrays.asList("Editor"), first.get("roleNames"));
    assertEquals(Arrays.asList("user1"), first.get("userIds"));
    assertEquals(Arrays.asList("loginId1"), first.get("loginIds"));
    assertEquals(6, first.size());
    // Unset fields are not sent
    assertEquals(mapOf("tenantId", "t1", "name", "Sales"), sent.get(1));
    assertEquals(mapOf("tenantId", "t2", "name", "Ops", "roleNames", Arrays.asList("Missing")), sent.get(2));
    // One result per group, in the same order: created, updated and failed
    assertEquals(Arrays.asList(
        new GroupImportResult("t1", "Engineering", "g2", true, null),
        new GroupImportResult("t1", "Sales", "g3", false, null),
        new GroupImportResult("t2", "Ops", null, false, "role not found")), results);
  }

  @Test
  void testImportGroupsForInvalidArguments() {
    assertInvalidArgument("groups", gs -> gs.importGroups(null), groupService);
    assertInvalidArgument("groups", gs -> gs.importGroups(new ArrayList<>()), groupService);
  }

  @Test
  void testCustomGroupCallsForEmptyResponse() {
    List<GroupImportRequest> groups = Arrays.asList(GroupImportRequest.builder().tenantId("t1").name("Sales").build());
    ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mockedApiProxyBuilder = mockStatic(ApiProxyBuilder.class)) {
      mockedApiProxyBuilder.when(
        () -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      assertNull(groupService.addRoles("someTenantId", "g2", Arrays.asList("Editor")));
      Assertions.assertThat(groupService.importGroups(groups)).isEmpty();
      doReturn(new GroupImportResponse()).when(apiProxy).post(any(), any(), any());
      Assertions.assertThat(groupService.importGroups(groups)).isEmpty();
    }
  }

  @Test
  void testCustomGroupCallsForServerError() {
    GroupRequest groupRequest = GroupRequest.builder().name("Engineering").build();
    List<String> ids = Arrays.asList("id1");
    List<GroupCall> calls = Arrays.asList(
        gs -> gs.create("someTenantId", groupRequest),
        gs -> gs.update("someTenantId", "g2", groupRequest),
        gs -> gs.delete("someTenantId", "g2"),
        gs -> gs.addMembers("someTenantId", "g2", ids, ids),
        gs -> gs.removeMembers("someTenantId", "g2", ids, ids),
        gs -> gs.addRoles("someTenantId", "g2", ids),
        gs -> gs.removeRoles("someTenantId", "g2", ids),
        gs -> gs.importGroups(Arrays.asList(GroupImportRequest.builder().tenantId("t1").name("Sales").build())));
    for (GroupCall call : calls) {
      ServerCommonException thrown =
          assertThrows(ServerCommonException.class, () -> sendRequest(call, 400, ERROR_JSON));
      assertEquals("E011001", thrown.getCode());
      assertEquals("bad request", thrown.getMessage());
      assertEquals(400, thrown.getStatusCode());
    }
  }

  private interface GroupCall {
    void run(GroupService gs);
  }

  // Runs the call through a mocked HTTP client answering GROUPS_JSON and returns the sent request
  private static ClassicHttpRequest sendRequest(GroupCall call) throws IOException {
    return sendRequest(call, 200, GROUPS_JSON);
  }

  // Same, with the mocked HTTP client answering the given status and body
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static ClassicHttpRequest sendRequest(GroupCall call, int status, String json) throws IOException {
    Client client = Client.builder()
        .uri("https://api.descope.com")
        .projectId(TestUtils.PROJECT_ID)
        .managementKey("test-key")
        .sdkInfo(SdkInfo.builder().name("java").build())
        .build();
    ArgumentCaptor<ClassicHttpRequest> captor = ArgumentCaptor.forClass(ClassicHttpRequest.class);
    CloseableHttpClient httpClient = mock(CloseableHttpClient.class);
    doAnswer(inv -> {
      ClassicHttpResponse response = mock(ClassicHttpResponse.class);
      when(response.getCode()).thenReturn(status);
      HttpEntity entity = mock(HttpEntity.class);
      when(entity.getContent())
          .thenReturn(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
      when(response.getEntity()).thenReturn(entity);
      return ((HttpClientResponseHandler) inv.getArgument(1)).handleResponse(response);
    }).when(httpClient).execute(captor.capture(), any(HttpClientResponseHandler.class));
    try (MockedStatic<HttpClients> mockedHttpClients = mockStatic(HttpClients.class)) {
      // built before stubbing so the license handshake stays offline
      GroupService gs = ManagementServiceBuilder.buildServices(client).getGroupService();
      HttpClientsStub.stub(mockedHttpClients, httpClient);
      call.run(gs);
    }
    return captor.getValue();
  }

  private static Map<?, ?> assertRequest(ClassicHttpRequest request, String path) throws Exception {
    assertEquals("POST", request.getMethod());
    Assertions.assertThat(request.getRequestUri()).endsWith(path);
    assertEquals("Bearer " + TestUtils.PROJECT_ID + ":test-key", request.getHeader("Authorization").getValue());
    ByteArrayOutputStream bs = new ByteArrayOutputStream();
    request.getEntity().writeTo(bs);
    return new ObjectMapper().readValue(bs.toByteArray(), Map.class);
  }
}
