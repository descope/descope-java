package com.descope.model.user.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.descope.model.family.UserFamily;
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
  public void testDeserializeMeFields() throws JsonProcessingException {
    UserResponse user =
        mapper.readValue(
            "{\"externalIds\":[\"e1\"],\"webauthn\":true,\"password\":true,\"SCIM\":true,\"push\":true,"
                + "\"permissions\":[\"p1\"],\"OIDC\":true,\"consentExpiration\":11,\"recoveryEmail\":\"r@x.com\","
                + "\"verifiedRecoveryEmail\":true,\"recoveryPhone\":\"+15555555555\",\"verifiedRecoveryPhone\":true,"
                + "\"modifiedTime\":12,\"roleIds\":[\"ri1\"],\"recoveryCodes\":true,\"dependent\":true,"
                + "\"userFamilies\":[{\"familyId\":\"f1\",\"roleNames\":[\"fr\"],\"permissions\":[\"fp\"],"
                + "\"familyScopedAttributes\":{\"k\":\"v\"}}],\"scimTenantId\":\"t1\",\"samlTenantId\":\"t2\","
                + "\"oidcTenantId\":\"t3\",\"consentTenantId\":\"t4\",\"lastLoginTime\":13,\"unknownField\":1}",
            UserResponse.class);
    assertEquals(Arrays.asList("e1"), user.getExternalIds());
    assertEquals(Boolean.TRUE, user.getWebauthn());
    assertEquals(Boolean.TRUE, user.getPassword());
    assertEquals(Boolean.TRUE, user.getSCIM());
    assertEquals(Boolean.TRUE, user.getPush());
    assertEquals(Arrays.asList("p1"), user.getPermissions());
    assertEquals(Boolean.TRUE, user.getOIDC());
    assertEquals(Long.valueOf(11), user.getConsentExpiration());
    assertEquals("r@x.com", user.getRecoveryEmail());
    assertEquals(Boolean.TRUE, user.getVerifiedRecoveryEmail());
    assertEquals("+15555555555", user.getRecoveryPhone());
    assertEquals(Boolean.TRUE, user.getVerifiedRecoveryPhone());
    assertEquals(Long.valueOf(12), user.getModifiedTime());
    assertEquals(Arrays.asList("ri1"), user.getRoleIds());
    assertEquals(Boolean.TRUE, user.getRecoveryCodes());
    assertEquals(Boolean.TRUE, user.getDependent());
    UserFamily family =
        new UserFamily("f1", Arrays.asList("fr"), Arrays.asList("fp"), Collections.singletonMap("k", "v"));
    assertEquals(Arrays.asList(family), user.getUserFamilies());
    assertEquals("t1", user.getScimTenantId());
    assertEquals("t2", user.getSamlTenantId());
    assertEquals("t3", user.getOidcTenantId());
    assertEquals("t4", user.getConsentTenantId());
    assertEquals(Long.valueOf(13), user.getLastLoginTime());
  }

  @Test
  public void testDeserializeNullAndLowercaseMeFields() throws JsonProcessingException {
    UserResponse user =
        mapper.readValue("{\"scim\":true,\"oidc\":true,\"userFamilies\":null}", UserResponse.class);
    assertEquals(Boolean.TRUE, user.getSCIM());
    assertEquals(Boolean.TRUE, user.getOIDC());
    assertNull(user.getUserFamilies());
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
}
