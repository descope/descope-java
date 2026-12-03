package com.descope.model.sso;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Cross-App Access (XAA, ID-JAG) settings of an SSO configuration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class XAASettingsResponse {
  private String ssoId;
  private Boolean enabled;
  /** Trusted issuers and JWT bearer grant configuration. */
  private JWTBearerSettings settings;
  /** IdP groups to Descope roles, shared by all the settings of this SSO configuration. */
  private List<GroupsMapping> groupsMapping;
  private List<String> defaultSSORoles;
  private Map<String, FGAGroupsMapping> fgaMappings;
  private List<String> groupsPriority;
  private Boolean groupPriorityEnabled;
  private Boolean allowOverrideRoles;
  @JsonProperty("providerID")
  private String providerID;
  /**
   * The project-level audience a requesting application must present in its ID-JAG token. It has no tenant
   * segment, so the IdP must send the tenant ID in the token's aud_tenant claim.
   */
  private String audience;
  private List<FGAGroupsMappingRelation> defaultFgaRelations;
}
