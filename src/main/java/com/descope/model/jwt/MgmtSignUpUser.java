package com.descope.model.jwt;

import com.descope.model.auth.AssociatedTenant;
import com.descope.model.user.User;
import java.util.List;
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
  /** Refresh token duration in seconds. */
  Integer refreshDuration;
  /** The tenant to select in the generated JWT. */
  String selectedTenantId;
  /** Tenants to associate the user with. Only the tenant ID and role names are sent. */
  List<AssociatedTenant> userTenants;
  /** Keep the tenants the user already belongs to that enforce SSO, they are left out of the JWT by default. */
  Boolean ignoreEnforceSSO;

  public MgmtSignUpUser(User user, boolean verifiedEmail, boolean verifiedPhone, String ssoAppId,
      Map<String, Object> customClaims) {
    this(user, verifiedEmail, verifiedPhone, ssoAppId, customClaims, null, null, null, null);
  }
}
