package com.descope.sdk.mgmt.impl;

import static com.descope.sdk.TestUtils.MOCK_URL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.descope.enums.ProjectTag;
import com.descope.exception.ServerCommonException;
import com.descope.model.audit.AuditSearchRequest;
import com.descope.model.authz.Node;
import com.descope.model.authz.NodeExpression;
import com.descope.model.authz.Relation;
import com.descope.model.authz.ResourcesResponse;
import com.descope.model.customattributes.CustomAttribute;
import com.descope.model.group.Group;
import com.descope.model.inbound.InboundAppRequest;
import com.descope.model.mgmt.AccessKeyResponseDetails;
import com.descope.model.mgmt.ManagementServices;
import com.descope.model.roles.Role;
import com.descope.model.ssoapp.SAMLApplicationRequest;
import com.descope.model.ssoapp.SSOApplicationSAMLSettings;
import com.descope.model.tenant.TenantSettings;
import com.descope.model.tenant.request.GenerateTenantLinkRequest;
import com.descope.model.user.request.UserSearchRequest;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

// Management models as the spec names and types them
public class MgmtModelWireFormatTest {

  private static final ObjectMapper WRITER = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
  private static final ObjectMapper READER =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  private ManagementServices mgmt;

  @BeforeEach
  void setUp() {
    mgmt = ManagementServiceBuilder.buildServices(TestUtils.getClient());
  }

  private static String postedBody(Runnable call) throws Exception {
    final ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      catchThrowable(call::run);
      final ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
      verify(apiProxy).post(any(), body.capture(), any());
      return WRITER.writeValueAsString(body.getValue());
    }
  }

  @Test
  void testAccessKeyCreateSendsExpireTimeAsString() throws Exception {
    final String body = postedBody(() -> mgmt.getAccessKeyService().create("key", 0, null, null));
    assertThat(body).contains("\"expireTime\":\"0\"");
  }

  @Test
  void testSSOConfigurationLinkSendsExpireTimeAsString() throws Exception {
    final String body = postedBody(() -> mgmt.getTenantService().generateSSOConfigurationLink(
        GenerateTenantLinkRequest.builder().tenantId("t1").expireDuration(60).build()));
    assertThat(body).contains("\"expireTime\":\"60\"");
  }

  @Test
  void testAuditSearchSendsTimesAsStrings() throws Exception {
    final Instant from = Instant.now().minusSeconds(60);
    final String body = postedBody(() -> mgmt.getAuditService().search(
        AuditSearchRequest.builder().from(from).build()));
    assertThat(body).contains("\"from\":\"" + from.toEpochMilli() + "\"").contains("\"to\":\"0\"");
  }

  @Test
  void testUserSearchSendsTimesAsStrings() throws Exception {
    final Instant from = Instant.ofEpochMilli(1700000000000L);
    final String body = postedBody(() -> mgmt.getUserService().searchAll(
        UserSearchRequest.builder().fromCreatedTime(from).build()));
    assertThat(body).contains("\"fromCreatedTime\":\"1700000000000\"");
  }

  @Test
  void testAccessKeyResponseReadsBoundUserId() throws Exception {
    final AccessKeyResponseDetails details =
        READER.readValue("{\"id\":\"k1\",\"boundUserId\":\"u1\"}", AccessKeyResponseDetails.class);
    assertThat(details.getUserId()).isEqualTo("u1");
  }

  @Test
  void testSAMLApplicationSendsLogoutRedirectUrl() throws Exception {
    final String body = postedBody(() -> mgmt.getSsoApplicationService().createSAMLApplication(
        SAMLApplicationRequest.builder().name("app").logoutRedirectURL(MOCK_URL).build()));
    assertThat(body).contains("\"logoutRedirectUrl\":\"" + MOCK_URL + "\"").doesNotContain("logoutRedirectURL");
  }

  @Test
  void testSAMLSettingsReadsLogoutRedirectUrl() throws Exception {
    final SSOApplicationSAMLSettings settings =
        READER.readValue("{\"logoutRedirectUrl\":\"" + MOCK_URL + "\"}", SSOApplicationSAMLSettings.class);
    assertThat(settings.getLogoutRedirectURL()).isEqualTo(MOCK_URL);
  }

  @Test
  void testCloneProjectSendsEnvironment() throws Exception {
    final String body = postedBody(() -> mgmt.getProjectService().cloneProject("p", ProjectTag.Production));
    assertThat(body).contains("\"environment\":\"production\"").doesNotContain("\"tag\"");
  }

  @Test
  void testCreateRoleBatchOmitsCreatedTime() throws Exception {
    final Role role = Role.builder().name("r").createdTime(5L).build();
    final String body = postedBody(() -> mgmt.getRolesService().createBatch(Collections.singletonList(role)));
    assertThat(body).contains("\"name\":\"r\"").doesNotContain("createdTime");
  }

  @Test
  void testRoleReadsCreatedTime() throws Exception {
    assertThat(READER.readValue("{\"name\":\"r\",\"createdTime\":5}", Role.class).getCreatedTime()).isEqualTo(5L);
  }

  @Test
  void testUnknownEnumValuesParseAsNull() throws Exception {
    final TenantSettings settings =
        READER.readValue("{\"authType\":\"future\",\"domains\":[\"a.com\"]}", TenantSettings.class);
    assertThat(settings.getAuthType()).isNull();
    assertThat(settings.getDomains()).containsExactly("a.com");
    final Node node = READER.readValue(
        "{\"nType\":\"future\",\"expression\":{\"neType\":\"future\",\"relationDefinition\":\"rd\"}}", Node.class);
    assertThat(node.getNType()).isNull();
    final NodeExpression expression = node.getExpression();
    assertThat(expression.getNeType()).isNull();
    assertThat(expression.getRelationDefinition()).isEqualTo("rd");
  }

  @Test
  void testGroupReadsSource() throws Exception {
    assertThat(READER.readValue("{\"id\":\"g\",\"source\":\"scim\"}", Group.class).getSource()).isEqualTo("scim");
  }

  @Test
  void testCustomAttributeReadsPermissions() throws Exception {
    final CustomAttribute attr = READER.readValue("{\"name\":\"a\",\"viewPermissions\":[\"v\"],"
        + "\"editPermissions\":[\"e\"],\"editable\":true,\"defaultValue\":\"d\"}", CustomAttribute.class);
    assertThat(attr.getDefaultValue()).isEqualTo("d");
    assertThat(WRITER.writeValueAsString(attr)).doesNotContain("defaultValue");
    assertThat(attr.getViewPermissions()).containsExactly("v");
    assertThat(attr.getEditPermissions()).containsExactly("e");
    assertThat(attr.getEditable()).isTrue();
  }

  @Test
  void testListFlowsSendsBody() throws Exception {
    final String body = postedBody(() -> mgmt.getFlowService().listFlows());
    assertThat(body).isEqualTo("{}");
  }

  @Test
  void testUpdateInboundAppRequiresLoginPageUrl() {
    final InboundAppRequest request = InboundAppRequest.builder().id("id").name("name").build();
    assertThatThrownBy(() -> mgmt.getInboundAppsService().updateApplication(request))
        .isInstanceOf(ServerCommonException.class).hasMessageContaining("loginPageUrl");
  }

  @Test
  void testWhatCanTargetAccessWithRelationWithoutResources() {
    final ApiProxy apiProxy = mock(ApiProxy.class);
    when(apiProxy.post(any(), any(), any())).thenReturn(new ResourcesResponse());
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      final List<Relation> relations =
          mgmt.getAuthzService().whatCanTargetAccessWithRelation("t", "rd", "ns");
      assertThat(relations).isEmpty();
    }
  }

  @Test
  void testCustomAttributeKeepsFourArgConstructor() {
    final CustomAttribute attr = new CustomAttribute("a", 1, Arrays.asList(), "A");
    assertThat(attr.getDisplayName()).isEqualTo("A");
  }

  @Test
  void testGroupKeepsThreeArgConstructor() {
    assertThat(new Group("g", "G", null).getId()).isEqualTo("g");
  }
}
