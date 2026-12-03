package com.descope.model.jwt;

import com.descope.model.user.User;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MgmtSignUpUser {
  private User user;
  boolean verifiedEmail;
  boolean verifiedPhone;
  String ssoAppId;
  Map<String, Object> customClaims;
  private Integer refreshDuration;
  private String selectedTenantId;
  private Boolean ignoreEnforceSSO;

  public MgmtSignUpUser(User user, boolean verifiedEmail, boolean verifiedPhone, String ssoAppId,
      Map<String, Object> customClaims) {
    this(user, verifiedEmail, verifiedPhone, ssoAppId, customClaims, null, null, null);
  }
}
