package com.descope.model.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssociatedTenant {
  private String tenantId;
  private String tenantName;
  private List<String> roleNames;
  // Read-only: never sent back when the tenant is reused in a request
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private List<String> permissions;
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private List<String> roleIds;
  // "disabled" when the user is disabled in this tenant, empty otherwise
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String status;
  // This tenant's values of tenant level custom attributes
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private Map<String, Object> customAttributes;

  public AssociatedTenant(String tenantId, String tenantName, List<String> roleNames) {
    this.tenantId = tenantId;
    this.tenantName = tenantName;
    this.roleNames = roleNames;
  }

  // Kept so that adding status does not change the existing all-fields constructor
  public AssociatedTenant(String tenantId, String tenantName, List<String> roleNames,
      List<String> permissions, List<String> roleIds) {
    this(tenantId, tenantName, roleNames, permissions, roleIds, null);
  }

  // Kept so that adding customAttributes does not change the existing all-fields constructor
  public AssociatedTenant(String tenantId, String tenantName, List<String> roleNames,
      List<String> permissions, List<String> roleIds, String status) {
    this(tenantId, tenantName, roleNames, permissions, roleIds, status, null);
  }
}
