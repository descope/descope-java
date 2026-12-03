package com.descope.model.sso;

import com.descope.model.tenant.Tenant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOTenantSettingsResponse {
  private Tenant tenant;
  private SSOSAMLSettingsResponse saml;
  private SSOOIDCSettings oidc;
  private String ssoId;
  // Read these, not the ones under oidc
  private Boolean authenticationOnly;
  private Boolean jitDisabled;

  public SSOTenantSettingsResponse(Tenant tenant, SSOSAMLSettingsResponse saml, SSOOIDCSettings oidc) {
    this(tenant, saml, oidc, null, null, null);
  }
}
