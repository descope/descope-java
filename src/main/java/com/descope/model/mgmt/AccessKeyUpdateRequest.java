package com.descope.model.mgmt;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.Setter;


@Data
@Builder
public class AccessKeyUpdateRequest {
  private String id;
  private String name;
  private String description;
  private List<String> roleNames;
  private Map<String, Object> customClaims;
  private List<String> permittedIps;
  private Map<String, Object> customAttributes;
  /** Replaces the key's tenants; an empty list clears them. Can't be combined with non-empty roleNames. */
  @Setter(AccessLevel.NONE)
  private AssociatedTenantList keyTenantsList;

  // Alias for keyTenantsList items
  @JsonIgnore
  public List<Map<String, Object>> getKeyTenants() {
    return keyTenantsList == null ? null : keyTenantsList.getItems();
  }

  // Alias: sets keyTenantsList
  public void setKeyTenants(List<Map<String, Object>> keyTenants) {
    this.keyTenantsList = keyTenants == null ? null : new AssociatedTenantList(keyTenants);
  }

  public static class AccessKeyUpdateRequestBuilder {
    // Private on purpose: replaces Lombok's public method, so callers use the keyTenants alias
    private AccessKeyUpdateRequestBuilder keyTenantsList(AssociatedTenantList keyTenantsList) {
      this.keyTenantsList = keyTenantsList;
      return this;
    }

    // Alias: sets keyTenantsList
    public AccessKeyUpdateRequestBuilder keyTenants(List<Map<String, Object>> keyTenants) {
      return keyTenantsList(keyTenants == null ? null : new AssociatedTenantList(keyTenants));
    }
  }
}
