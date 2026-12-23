package com.descope.model.user.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.descope.model.auth.AssociatedTenant;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

public class UserResponseTest {

  private final ObjectMapper mapper =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  @Test
  public void testDeserializeApiKeys() throws JsonProcessingException {
    UserResponse user =
        mapper.readValue(
            "{\"userId\":\"U1\",\"TOTP\":true,\"SAML\":true,\"OAuth\":{\"google\":true}}",
            UserResponse.class);
    assertEquals("U1", user.getUserId());
    assertEquals(Boolean.TRUE, user.getTOTP());
    assertEquals(Boolean.TRUE, user.getSAML());
    assertEquals(Collections.singletonMap("google", true), user.getOAuth());
  }

  @Test
  public void testDeserializeLowercaseKeys() throws JsonProcessingException {
    UserResponse user =
        mapper.readValue(
            "{\"totp\":true,\"saml\":true,\"oauth\":{\"google\":true}}", UserResponse.class);
    assertEquals(Boolean.TRUE, user.getTOTP());
    assertEquals(Boolean.TRUE, user.getSAML());
    assertEquals(Collections.singletonMap("google", true), user.getOAuth());
  }

  @Test
  public void testSerializeKeysUnchanged() throws JsonProcessingException {
    UserResponse user = new UserResponse();
    user.setTOTP(true);
    user.setSAML(true);
    user.setOAuth(Collections.singletonMap("google", true));
    String json = mapper.writeValueAsString(user);
    assertTrue(json.contains("\"totp\":true"), json);
    assertTrue(json.contains("\"saml\":true"), json);
    assertTrue(json.contains("\"oauth\":{\"google\":true}"), json);
  }

  @Test
  public void testDeserializeScimAndOidcKeys() throws JsonProcessingException {
    UserResponse user = mapper.readValue("{\"SCIM\":true,\"OIDC\":true}", UserResponse.class);
    assertEquals(Boolean.TRUE, user.getSCIM());
    assertEquals(Boolean.TRUE, user.getOIDC());
  }

  // Tenants read from a user can be passed to user requests, which must not send these fields
  @Test
  public void testTenantPermissionsAndRoleIdsAreReadOnly() throws JsonProcessingException {
    AssociatedTenant tenant = mapper.readValue(
        "{\"tenantId\":\"T1\",\"roleNames\":[\"r\"],\"permissions\":[\"p\"],\"roleIds\":[\"R1\"]}",
        AssociatedTenant.class);
    assertEquals(Arrays.asList("p"), tenant.getPermissions());
    assertEquals(Arrays.asList("R1"), tenant.getRoleIds());
    String json = mapper.writeValueAsString(tenant);
    assertTrue(json.contains("\"roleNames\":[\"r\"]"), json);
    assertFalse(json.contains("permissions"), json);
    assertFalse(json.contains("roleIds"), json);
  }

  @Test
  public void testFiveArgumentConstructorStillWorks() {
    AssociatedTenant tenant = new AssociatedTenant("T1", "Acme", Arrays.asList("admin"),
        Arrays.asList("p1"), Arrays.asList("r1"));
    assertEquals("T1", tenant.getTenantId());
    assertEquals(Arrays.asList("r1"), tenant.getRoleIds());
    assertNull(tenant.getStatus());
  }

  @Test
  public void testTenantStatusIsReadOnly() throws JsonProcessingException {
    UserResponse user = mapper.readValue(
        "{\"userId\":\"U1\",\"userTenants\":["
            + "{\"tenantId\":\"T1\",\"tenantName\":\"Acme\",\"roleNames\":[\"admin\"],"
            + "\"status\":\"disabled\"},"
            + "{\"tenantId\":\"T2\",\"tenantName\":\"Beta\",\"roleNames\":[]}]}",
        UserResponse.class);
    assertEquals("disabled", user.getUserTenants().get(0).getStatus());
    assertNull(user.getUserTenants().get(1).getStatus());
    String json = mapper.writeValueAsString(user.getUserTenants().get(0));
    assertTrue(json.contains("\"tenantId\":\"T1\""), json);
    assertFalse(json.contains("status"), json);
  }

  @Test
  public void testSixArgumentConstructorStillWorks() {
    AssociatedTenant tenant = new AssociatedTenant("T1", "Acme", Arrays.asList("admin"),
        Arrays.asList("p1"), Arrays.asList("r1"), "disabled");
    assertEquals("T1", tenant.getTenantId());
    assertEquals("disabled", tenant.getStatus());
    assertNull(tenant.getCustomAttributes());
  }

  @Test
  public void testTenantCustomAttributesAreReadOnly() throws JsonProcessingException {
    UserResponse user = mapper.readValue(
        "{\"userId\":\"U1\",\"userTenants\":["
            + "{\"tenantId\":\"T1\",\"customAttributes\":{\"plan\":\"gold\"}},"
            + "{\"tenantId\":\"T2\",\"customAttributes\":null}]}",
        UserResponse.class);
    AssociatedTenant tenant = user.getUserTenants().get(0);
    assertEquals(Collections.singletonMap("plan", "gold"), tenant.getCustomAttributes());
    assertNull(user.getUserTenants().get(1).getCustomAttributes());
    // The same model is sent in user and access key requests
    String json = mapper.writeValueAsString(tenant);
    assertTrue(json.contains("\"tenantId\":\"T1\""), json);
    assertFalse(json.contains("customAttributes"), json);
  }
}
