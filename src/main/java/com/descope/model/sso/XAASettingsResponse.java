package com.descope.model.sso;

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
public class XAASettingsResponse {
  private String ssoId;
  private Boolean enabled;
  private JWTBearerSettings settings;
  /**
   * Role references are returned by id and name.
   */
  private List<GroupsMapping> groupsMapping;
  private List<String> defaultSSORoles;
  private Map<String, FGAGroupMapping> fgaMappings;
  /**
   * FGA relations granted to every user who logs in through this SSO configuration when fgaMappings is empty.
   */
  private List<FGAGroupMappingRelation> defaultFgaRelations;
  private List<String> groupsPriority;
  private Boolean groupPriorityEnabled;
  private Boolean allowOverrideRoles;
  private String providerID;
  /**
   * Read-only: the project-level audience a requesting application must present in its ID-JAG token. It has no
   * tenant segment, so the IdP must send the tenant ID in the token's {@code aud_tenant} claim.
   */
  private String audience;
}
