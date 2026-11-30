package com.descope.model.ssoapp;

import com.descope.enums.SessionExpirationUnit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOApplicationSessionSettings {
  /**
   * When false, the project's session settings apply instead of the ones below.
   */
  private Boolean enabled;
  private Integer refreshTokenExpiration;
  private SessionExpirationUnit refreshTokenExpirationUnit;
  private Integer sessionTokenExpiration;
  private SessionExpirationUnit sessionTokenExpirationUnit;
  private String userTemplateId;
  private String keyTemplateId;
  private Integer keySessionTokenExpiration;
  private SessionExpirationUnit keySessionTokenExpirationUnit;
  /**
   * Inbound apps and MCP servers only; ignored on SSO applications.
   */
  private Boolean enableInactivity;
  /**
   * Inbound apps and MCP servers only; ignored on SSO applications.
   */
  private Integer inactivityTime;
  /**
   * Inbound apps and MCP servers only; ignored on SSO applications.
   */
  private SessionExpirationUnit inactivityTimeUnit;
}
