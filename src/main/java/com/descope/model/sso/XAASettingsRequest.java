package com.descope.model.sso;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Cross-App Access (XAA, ID-JAG) settings of an SSO configuration, for
 * {@link com.descope.sdk.mgmt.SsoService#configureXAASettings}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class XAASettingsRequest {
  /** Required tenant ID. */
  private String tenantId;
  /** Optional SSO configuration ID; empty means the tenant's default configuration. */
  private String ssoId;
  private Boolean enabled;
  /** Trusted issuers and JWT bearer grant configuration. */
  private JWTBearerSettings settings;
  /**
   * IdP groups to Descope roles, by role name. Shared by the SAML, OIDC, SCIM and Cross-App Access settings of
   * this SSO configuration.
   */
  private List<RoleMapping> roleMappings;
  private List<String> defaultSSORoles;
  /** FGA relations granted per IdP group, keyed by group name. */
  private Map<String, FGAGroupsMapping> fgaMappings;
  /** Group names in priority order, the first being the highest. */
  private List<String> groupsPriority;
  private Boolean groupPriorityEnabled;
  private Boolean allowOverrideRoles;
  /** Optional IdP provider template ID, kept for display only. */
  @JsonProperty("providerID")
  private String providerID;
  /**
   * Verify identity only: a login through this SSO configuration creates, updates and signs in no user. Applies to
   * the whole configuration. {@code null} keeps the stored value.
   */
  private Boolean authenticationOnly;
  /**
   * FGA relations granted to every user who logs in through this SSO configuration, used when fgaMappings is empty.
   * {@code null} keeps the stored relations; an empty list clears them.
   */
  private List<FGAGroupsMappingRelation> defaultFgaRelations;

  // Tells the server that an empty defaultFgaRelations clears the stored relations.
  @JsonProperty(value = "replaceDefaultFgaRelations", access = JsonProperty.Access.READ_ONLY)
  private Boolean replaceDefaultFgaRelations() {
    return defaultFgaRelations != null && defaultFgaRelations.isEmpty() ? Boolean.TRUE : null;
  }
}
