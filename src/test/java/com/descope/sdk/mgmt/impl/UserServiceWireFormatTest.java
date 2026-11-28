package com.descope.sdk.mgmt.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AssociatedFamily;
import com.descope.model.auth.InviteOptions;
import com.descope.model.mgmt.ManagementServices;
import com.descope.model.user.request.PatchUserRequest;
import com.descope.model.user.request.UserRequest;
import com.descope.model.user.response.UserResponse;
import com.descope.model.user.response.UserResponseDetails;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

// User management requests and responses as the spec names them
public class UserServiceWireFormatTest {

  private static final ObjectMapper WRITER = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
  private static final ObjectMapper READER =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  private ManagementServices mgmt;

  @BeforeEach
  void setUp() {
    mgmt = ManagementServiceBuilder.buildServices(TestUtils.getClient());
  }

  private static final class Sent {
    private final URI uri;
    private final String body;

    private Sent(URI uri, String body) {
      this.uri = uri;
      this.body = body;
    }
  }

  private static Sent posted(Runnable call) throws Exception {
    return sent(call, false);
  }

  private static Sent sent(Runnable call, boolean patch) throws Exception {
    final ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      catchThrowable(call::run);
      final ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
      final ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
      if (patch) {
        verify(apiProxy).patch(uri.capture(), body.capture(), any());
      } else {
        verify(apiProxy).post(uri.capture(), body.capture(), any());
      }
      return new Sent(uri.getValue(), WRITER.writeValueAsString(body.getValue()));
    }
  }

  private static UserRequest fullUserRequest() {
    return UserRequest.builder()
        .displayName("n")
        .ssoAppIds(Collections.singletonList("app1"))
        .status("disabled")
        .recoveryEmail("r@example.com")
        .verifiedRecoveryEmail(true)
        .recoveryPhone("+12025550100")
        .verifiedRecoveryPhone(false)
        .familyAssociations(Collections.singletonList(AssociatedFamily.builder()
            .familyId("f1").roleNames(Collections.singletonList("r1"))
            .familyScopedAttributes(Collections.singletonMap("a", "b")).build()))
        .sessionClassification("high")
        .strict(true)
        .build();
  }

  @Test
  void testCreateSendsSpecNamesAndNewFields() throws Exception {
    final Sent sent = posted(() -> mgmt.getUserService().create("u1", fullUserRequest()));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/mgmt/user/create");
    assertThat(sent.body)
        .contains("\"name\":\"n\"")
        .contains("\"ssoAppIds\":[\"app1\"]")
        .contains("\"status\":\"disabled\"")
        .contains("\"recoveryEmail\":\"r@example.com\"")
        .contains("\"verifiedRecoveryEmail\":true")
        .contains("\"recoveryPhone\":\"+12025550100\"")
        .contains("\"verifiedRecoveryPhone\":false")
        .contains("\"familyAssociations\":[{\"familyId\":\"f1\",\"roleNames\":[\"r1\"],"
            + "\"familyScopedAttributes\":{\"a\":\"b\"}}]")
        .contains("\"strict\":true")
        .doesNotContain("displayName")
        .doesNotContain("ssoAppIDs");
  }

  @Test
  void testUpdateSendsSessionClassification() throws Exception {
    final Sent sent = posted(() -> mgmt.getUserService().update("u1", fullUserRequest()));
    assertThat(sent.body).contains("\"sessionClassification\":\"high\"").contains("\"name\":\"n\"");
  }

  @Test
  void testCreateTestUserUsesTestRoute() throws Exception {
    final Sent sent = posted(() -> mgmt.getUserService().createTestUser("u1", null));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/mgmt/user/create/test");
    assertThat(sent.body).contains("\"test\":true");
  }

  @Test
  void testInviteSendsLocale() throws Exception {
    final Sent sent = posted(() -> mgmt.getUserService().invite("u1", null,
        InviteOptions.builder().locale("fr").build()));
    assertThat(sent.body).contains("\"locale\":\"fr\"");
  }

  @Test
  void testPatchSendsSsoAppIdsAndNewFields() throws Exception {
    final PatchUserRequest request = PatchUserRequest.builder()
        .ssoAppIds(Collections.singletonList("app1"))
        .status("enabled")
        .additionalIdentifiers(Collections.singletonList("alt"))
        .recoveryEmail("r@example.com")
        .verifiedRecoveryEmail(true)
        .recoveryPhone("+12025550100")
        .verifiedRecoveryPhone(true)
        .familyAssociations(Collections.<AssociatedFamily>emptyList())
        .sessionClassification("")
        .strict(true)
        .build();
    final Sent sent = sent(() -> mgmt.getUserService().patch("u1", request), true);
    assertThat(sent.body)
        .contains("\"ssoAppIds\":[\"app1\"]")
        .contains("\"status\":\"enabled\"")
        .contains("\"additionalIdentifiers\":[\"alt\"]")
        .contains("\"recoveryEmail\":\"r@example.com\"")
        .contains("\"verifiedRecoveryEmail\":true")
        .contains("\"recoveryPhone\":\"+12025550100\"")
        .contains("\"verifiedRecoveryPhone\":true")
        .contains("\"familyAssociations\":[]")
        .contains("\"sessionClassification\":\"\"")
        .contains("\"strict\":true")
        .doesNotContain("ssoAppIDs");
  }

  @Test
  void testSetPasswordOmitsSetActive() throws Exception {
    final Sent active = posted(() -> mgmt.getUserService().setActivePassword("u1", "pw"));
    final Sent temporary = posted(() -> mgmt.getUserService().setTemporaryPassword("u1", "pw"));
    assertThat(active.body).doesNotContain("setActive");
    assertThat(temporary.body).doesNotContain("setActive");
  }

  @Test
  void testRemoveRecoveryCodes() throws Exception {
    final Sent sent = posted(() -> mgmt.getUserService().removeRecoveryCodes("u1"));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/mgmt/user/recovery-codes/delete");
    assertThat(sent.body).isEqualTo("{\"identifier\":\"u1\"}");
    assertThatThrownBy(() -> mgmt.getUserService().removeRecoveryCodes(""))
        .isInstanceOf(ServerCommonException.class);
  }

  @Test
  void testRemoveTrustedDevices() throws Exception {
    final Sent sent = posted(() -> mgmt.getUserService().removeTrustedDevices("u1", Arrays.asList("d1", "d2")));
    assertThat(sent.uri.getPath()).isEqualTo("/v1/mgmt/user/trusteddevices/remove");
    assertThat(sent.body).contains("\"identifier\":\"u1\"").contains("\"deviceIds\":[\"d1\",\"d2\"]");
    assertThatThrownBy(() -> mgmt.getUserService().removeTrustedDevices("u1", null))
        .isInstanceOf(ServerCommonException.class);
    assertThatThrownBy(() -> mgmt.getUserService().removeTrustedDevices("", Collections.singletonList("d1")))
        .isInstanceOf(ServerCommonException.class);
  }

  @Test
  void testUserResponseReadsNewFields() throws Exception {
    final UserResponseDetails details = READER.readValue("{\"created\":true,\"user\":{\"userId\":\"u1\","
        + "\"webauthn\":true,\"password\":true,\"SCIM\":true,\"push\":true,\"OIDC\":true,"
        + "\"permissions\":[\"p\"],\"consentExpiration\":5,\"recoveryEmail\":\"r@example.com\","
        + "\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"+1\",\"verifiedRecoveryPhone\":true,"
        + "\"modifiedTime\":7,\"roleIds\":[\"rid\"],\"recoveryCodes\":true,\"dependent\":true,"
        + "\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"r\"],\"permissions\":[\"p\"],"
        + "\"familyScopedAttributes\":{\"a\":1}}],\"scimTenantId\":\"t1\",\"samlTenantId\":\"t2\","
        + "\"oidcTenantId\":\"t3\",\"consentTenantId\":\"t4\",\"lastLoginTime\":9}}",
        UserResponseDetails.class);
    assertThat(details.getCreated()).isTrue();
    final UserResponse user = details.getUser();
    assertThat(user.getWebauthn()).isTrue();
    assertThat(user.getPassword()).isTrue();
    assertThat(user.getSCIM()).isTrue();
    assertThat(user.getPush()).isTrue();
    assertThat(user.getOIDC()).isTrue();
    assertThat(user.getPermissions()).containsExactly("p");
    assertThat(user.getConsentExpiration()).isEqualTo(5);
    assertThat(user.getRecoveryEmail()).isEqualTo("r@example.com");
    assertThat(user.getVerifiedRecoveryEmail()).isTrue();
    assertThat(user.getRecoveryPhone()).isEqualTo("+1");
    assertThat(user.getVerifiedRecoveryPhone()).isTrue();
    assertThat(user.getModifiedTime()).isEqualTo(7L);
    assertThat(user.getRoleIds()).containsExactly("rid");
    assertThat(user.getRecoveryCodes()).isTrue();
    assertThat(user.getDependent()).isTrue();
    assertThat(user.getUserFamilies()).hasSize(1);
    assertThat(user.getUserFamilies().get(0).getFamilyId()).isEqualTo("f1");
    assertThat(user.getUserFamilies().get(0).getPermissions()).containsExactly("p");
    assertThat(user.getUserFamilies().get(0).getFamilyScopedAttributes()).containsEntry("a", 1);
    assertThat(user.getScimTenantId()).isEqualTo("t1");
    assertThat(user.getSamlTenantId()).isEqualTo("t2");
    assertThat(user.getOidcTenantId()).isEqualTo("t3");
    assertThat(user.getConsentTenantId()).isEqualTo("t4");
    assertThat(user.getLastLoginTime()).isEqualTo(9L);
  }
}
