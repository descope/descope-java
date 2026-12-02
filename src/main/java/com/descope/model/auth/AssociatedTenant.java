package com.descope.model.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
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
  // Response-only: requests that reuse a loaded tenant must not send these
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private List<String> permissions;
  /** Role IDs; order doesn't match roleNames, so don't pair them by index. */
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private List<String> roleIds;

  // Keeps the constructor callers used before the fields above were added
  public AssociatedTenant(String tenantId, String tenantName, List<String> roleNames) {
    this(tenantId, tenantName, roleNames, null, null);
  }
}
