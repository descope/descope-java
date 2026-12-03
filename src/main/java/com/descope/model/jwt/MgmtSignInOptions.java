package com.descope.model.jwt;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MgmtSignInOptions {
  private String ssoAppId;
  private Integer refreshDuration;
  private String selectedTenantId;
  /** Keep the user's existing tenants that enforce SSO in the JWT; they are left out by default. */
  private Boolean ignoreEnforceSSO;
}
