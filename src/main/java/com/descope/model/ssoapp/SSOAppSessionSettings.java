package com.descope.model.ssoapp;

import com.descope.enums.SSOAppTimeUnit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The app's own token lifetimes and JWT templates.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOAppSessionSettings {
  /** Use these settings; false uses the project's. */
  private Boolean enabled;
  private Integer refreshTokenExpiration;
  /** Required. */
  private SSOAppTimeUnit refreshTokenExpirationUnit;
  private Integer sessionTokenExpiration;
  /** Required. */
  private SSOAppTimeUnit sessionTokenExpirationUnit;
  private String userTemplateId;
  private String keyTemplateId;
  private Integer keySessionTokenExpiration;
  /** Required. */
  private SSOAppTimeUnit keySessionTokenExpirationUnit;
  /** Inbound apps and MCP servers only; ignored on SSO applications. */
  private Boolean enableInactivity;
  /** Inbound apps and MCP servers only; ignored on SSO applications. */
  private Integer inactivityTime;
  /** Inbound apps and MCP servers only; ignored on SSO applications. */
  private SSOAppTimeUnit inactivityTimeUnit;
}
