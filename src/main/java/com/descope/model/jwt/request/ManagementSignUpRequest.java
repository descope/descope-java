package com.descope.model.jwt.request;

import com.descope.model.user.User;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ManagementSignUpRequest {
  private String loginId;
  private User user;
  private boolean emailVerified;
  private boolean phoneVerified;
  private String ssoAppId;
  private Map<String, Object> customClaims;
  private Integer refreshDuration;
  private String selectedTenantId;
  private Boolean ignoreEnforceSSO;

  public ManagementSignUpRequest(String loginId, User user, boolean emailVerified, boolean phoneVerified,
      String ssoAppId, Map<String, Object> customClaims) {
    this.loginId = loginId;
    this.user = user;
    this.emailVerified = emailVerified;
    this.phoneVerified = phoneVerified;
    this.ssoAppId = ssoAppId;
    this.customClaims = customClaims;
  }
}