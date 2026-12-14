package com.descope.model.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Test;

public class AssociatedTenantTest {
  @Test
  @SneakyThrows
  void testResponseOnlyFieldsAreReadButNotSent() {
    ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
    AssociatedTenant tenant = mapper.readValue(
        "{\"tenantId\":\"t1\",\"roleNames\":[\"r1\"],\"permissions\":[\"p1\"],\"roleIds\":[\"ri1\"]}",
        AssociatedTenant.class);
    assertThat(tenant.getPermissions()).containsExactly("p1");
    assertThat(tenant.getRoleIds()).containsExactly("ri1");
    // A loaded user's tenants passed back to create or update a user send what they did before
    assertThat(mapper.writeValueAsString(tenant)).isEqualTo("{\"tenantId\":\"t1\",\"roleNames\":[\"r1\"]}");
    assertThat(new AssociatedTenant("t1", null, Collections.singletonList("r1")).getRoleIds()).isNull();
  }
}
