package com.descope.model.jwt.request;

import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ManagementSignInRequest {
  private String loginId;
  private boolean stepup;
  private boolean mfa;
  private boolean revokeOtherSessions;
  private String[] revokeOtherSessionsTypes;
  private Map<String, Object> customClaims;
  private String jwt;
  private String ssoAppId;
  private Integer refreshDuration;
  private String selectedTenantId;
  private Boolean ignoreEnforceSSO;

  public ManagementSignInRequest(String loginId, boolean stepup, boolean mfa, boolean revokeOtherSessions,
      String[] revokeOtherSessionsTypes, Map<String, Object> customClaims, String jwt) {
    this.loginId = loginId;
    this.stepup = stepup;
    this.mfa = mfa;
    this.revokeOtherSessions = revokeOtherSessions;
    this.revokeOtherSessionsTypes = revokeOtherSessionsTypes;
    this.customClaims = customClaims;
    this.jwt = jwt;
  }
}