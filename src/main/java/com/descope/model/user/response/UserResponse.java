package com.descope.model.user.response;

import com.descope.model.auth.AssociatedTenant;
import com.fasterxml.jackson.annotation.JsonAlias;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("checkstyle:MemberName")
public class UserResponse {
  String userId;
  List<String> loginIds;
  String email;
  Boolean verifiedEmail;
  String phone;
  Boolean verifiedPhone;
  String name;
  String givenName;
  String middleName;
  String familyName;
  List<String> roleNames;
  List<AssociatedTenant> userTenants;
  String status;
  String picture;
  Boolean test;
  Long createdTime;
  Map<String, Object> customAttributes;
  Boolean TOTP;
  Boolean SAML;
  Map<String, Boolean> oAuth;
  List<String> ssoAppIds;
  /** Auth method that triggered brute-force protection, empty when none. */
  String lockReason;
  /**
   * When a temporary lock ends, in unix seconds (0 when none). The user is temporarily locked while
   * this is greater than now.
   */
  Long tempLockExpiration;
  Boolean webauthn;
  Boolean password;
  Boolean SCIM;
  Boolean push;
  Boolean OIDC;
  List<String> permissions;
  Integer consentExpiration;
  String recoveryEmail;
  Boolean verifiedRecoveryEmail;
  String recoveryPhone;
  Boolean verifiedRecoveryPhone;
  Long modifiedTime;
  List<String> roleIds;
  /** Whether the user has set up recovery codes. */
  Boolean recoveryCodes;
  Boolean dependent;
  List<UserFamily> userFamilies;
  String scimTenantId;
  String samlTenantId;
  String oidcTenantId;
  String consentTenantId;
  /** Last sign-in time in unix seconds, 0 when the user never signed in. */
  Long lastLoginTime;
  List<String> externalIds;

  // Keeps the old all-args constructor
  public UserResponse(String userId, List<String> loginIds, String email, Boolean verifiedEmail, String phone,
      Boolean verifiedPhone, String name, String givenName, String middleName, String familyName,
      List<String> roleNames, List<AssociatedTenant> userTenants, String status, String picture, Boolean test,
      Long createdTime, Map<String, Object> customAttributes, Boolean totp, Boolean saml,
      Map<String, Boolean> oauth, List<String> ssoAppIds, String lockReason, Long tempLockExpiration) {
    this(userId, loginIds, email, verifiedEmail, phone, verifiedPhone, name, givenName, middleName, familyName,
        roleNames, userTenants, status, picture, test, createdTime, customAttributes, totp, saml, oauth, ssoAppIds,
        lockReason, tempLockExpiration, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null, null, null, null, null);
  }

  // API sends these keys; Lombok won't copy JsonAlias to setters
  @JsonAlias({"TOTP"})
  public void setTOTP(Boolean totp) {
    this.TOTP = totp;
  }

  @JsonAlias({"SAML"})
  public void setSAML(Boolean saml) {
    this.SAML = saml;
  }

  @JsonAlias({"OAuth"})
  public void setOAuth(Map<String, Boolean> oauth) {
    this.oAuth = oauth;
  }

  @JsonAlias({"SCIM"})
  public void setSCIM(Boolean scim) {
    this.SCIM = scim;
  }

  @JsonAlias({"OIDC"})
  public void setOIDC(Boolean oidc) {
    this.OIDC = oidc;
  }
}
