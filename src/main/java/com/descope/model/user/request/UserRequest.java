package com.descope.model.user.request;

import static com.descope.utils.CollectionUtils.addIfNotNull;

import com.descope.enums.UserStatusValue;
import com.descope.model.auth.AssociatedTenant;
import com.descope.model.user.AssociatedFamily;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class UserRequest {
  String email;
  Boolean verifiedEmail;
  String phone;
  Boolean verifiedPhone;
  String displayName;
  String givenName;
  String middleName;
  String familyName;
  List<String> roleNames;
  List<AssociatedTenant> userTenants;
  Map<String, Object> customAttributes;
  String picture;
  Boolean test;
  List<String> additionalIdentifiers;
  List<String> ssoAppIds;
  UserStatusValue status;
  String recoveryEmail;
  String recoveryPhone;
  Boolean verifiedRecoveryEmail;
  Boolean verifiedRecoveryPhone;
  List<AssociatedFamily> familyAssociations;
  /** When true, setting custom attributes the project does not declare fails the request. */
  Boolean strict;

  // Keeps the constructor callers used before the recovery, status, family and strict fields
  public UserRequest(String email, Boolean verifiedEmail, String phone, Boolean verifiedPhone, String displayName,
      String givenName, String middleName, String familyName, List<String> roleNames,
      List<AssociatedTenant> userTenants, Map<String, Object> customAttributes, String picture, Boolean test,
      List<String> additionalIdentifiers, List<String> ssoAppIds) {
    this.email = email;
    this.verifiedEmail = verifiedEmail;
    this.phone = phone;
    this.verifiedPhone = verifiedPhone;
    this.displayName = displayName;
    this.givenName = givenName;
    this.middleName = middleName;
    this.familyName = familyName;
    this.roleNames = roleNames;
    this.userTenants = userTenants;
    this.customAttributes = customAttributes;
    this.picture = picture;
    this.test = test;
    this.additionalIdentifiers = additionalIdentifiers;
    this.ssoAppIds = ssoAppIds;
  }

  public Map<String, Object> toMap() {
    Map<String, Object> m = new HashMap<>();
    addIfNotNull(m, "email", email);
    addIfNotNull(m, "verifiedEmail", verifiedEmail);
    addIfNotNull(m, "phone", phone);
    addIfNotNull(m, "verifiedPhone", verifiedPhone);
    addIfNotNull(m, "displayName", displayName);
    addIfNotNull(m, "givenName", givenName);
    addIfNotNull(m, "middleName", middleName);
    addIfNotNull(m, "familyName", familyName);
    addIfNotNull(m, "roleNames", roleNames);
    addIfNotNull(m, "userTenants", userTenants);
    addIfNotNull(m, "customAttributes", customAttributes);
    addIfNotNull(m, "picture", picture);
    addIfNotNull(m, "test", test);
    addIfNotNull(m, "additionalIdentifiers", additionalIdentifiers);
    addIfNotNull(m, "ssoAppIDs", ssoAppIds);
    addIfNotNull(m, "status", status);
    addIfNotNull(m, "recoveryEmail", recoveryEmail);
    addIfNotNull(m, "recoveryPhone", recoveryPhone);
    addIfNotNull(m, "verifiedRecoveryEmail", verifiedRecoveryEmail);
    addIfNotNull(m, "verifiedRecoveryPhone", verifiedRecoveryPhone);
    addIfNotNull(m, "familyAssociations", familyAssociations);
    addIfNotNull(m, "strict", strict);
    return m;
  }
}
