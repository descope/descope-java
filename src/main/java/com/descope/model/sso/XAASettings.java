package com.descope.model.sso;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Cross-App Access (XAA / ID-JAG) settings of a single SSO configuration. The group and role mapping fields are
 * the configuration's shared mapping, used by its SAML, OIDC, SCIM and XAA settings alike.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class XAASettings {
  private Boolean enabled;
  /**
   * The trusted issuers and jwt-bearer grant configuration.
   */
  private JWTBearerSettings settings;
  /**
   * Maps IdP groups to Descope roles by role name.
   */
  private List<RoleMapping> roleMappings;
  private List<String> defaultSSORoles;
  private Map<String, FGAGroupMapping> fgaMappings;
  /**
   * FGA relations granted on login when fgaMappings is empty. {@code null} keeps the stored ones and an empty
   * list clears them.
   */
  private List<FGAGroupMappingRelation> defaultFgaRelations;
  /**
   * Group names in priority order, highest first.
   */
  private List<String> groupsPriority;
  private Boolean groupPriorityEnabled;
  private Boolean allowOverrideRoles;
  /**
   * Selected IdP provider template ID, for display only.
   */
  private String providerID;
  /**
   * Verify identity only: logins through this SSO configuration do not create, update or sign in a user. It
   * applies to the whole configuration. {@code null} keeps the stored value and false clears it.
   */
  private Boolean authenticationOnly;

  // An empty defaultFgaRelations only clears the stored ones with this flag
  @JsonProperty(value = "replaceDefaultFgaRelations", access = JsonProperty.Access.READ_ONLY)
  private Boolean replaceDefaultFgaRelations() {
    return defaultFgaRelations != null && defaultFgaRelations.isEmpty() ? Boolean.TRUE : null;
  }
}
