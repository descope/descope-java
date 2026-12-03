package com.descope.model.mgmt;

import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Data;


@Data
@Builder
public class AccessKeyUpdateRequest {
  private String id;
  private String name;
  private String description;
  private List<String> roleNames;
  private List<Map<String, Object>> keyTenants;
  private Map<String, Object> customClaims;
  private List<String> permittedIps;
  private Map<String, Object> customAttributes;
  /** Replaces the key's tenants; an empty list clears them. Can't be combined with non-empty roleNames. */
  private AssociatedTenantList keyTenantsList;
}
