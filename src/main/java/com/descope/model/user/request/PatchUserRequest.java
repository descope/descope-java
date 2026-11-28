package com.descope.model.user.request;

import static com.descope.utils.CollectionUtils.addIfNotNull;

import com.descope.model.auth.AssociatedFamily;
import com.descope.model.auth.AssociatedTenant;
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
public class PatchUserRequest {
  String name;
  String givenName;
  String middleName;
  String familyName;
  String phone;
  String email;
  List<String> roleNames;
  List<AssociatedTenant> userTenants;
  Map<String, Object> customAttributes;
  String picture;
  Boolean verifiedEmail;
  Boolean verifiedPhone;
  List<String> ssoAppIds;
  String status;
  List<String> additionalIdentifiers;
  String recoveryEmail;
  Boolean verifiedRecoveryEmail;
  String recoveryPhone;
  Boolean verifiedRecoveryPhone;
  /** Replaces the user's families when set, even when empty. */
  List<AssociatedFamily> familyAssociations;
  /** A name assigns that classification, an empty string removes it. */
  String sessionClassification;
  /** Fail on custom attributes the project does not declare, instead of ignoring them. */
  Boolean strict;

  // Keeps the old all-args constructor
  public PatchUserRequest(String name, String givenName, String middleName, String familyName, String phone,
      String email, List<String> roleNames, List<AssociatedTenant> userTenants, Map<String, Object> customAttributes,
      String picture, Boolean verifiedEmail, Boolean verifiedPhone, List<String> ssoAppIds) {
    this(name, givenName, middleName, familyName, phone, email, roleNames, userTenants, customAttributes, picture,
        verifiedEmail, verifiedPhone, ssoAppIds, null, null, null, null, null, null, null, null, null);
  }

  public Map<String, Object> toMap() {
    Map<String, Object> m = new HashMap<>();
    addIfNotNull(m, "email", email);
    addIfNotNull(m, "verifiedEmail", verifiedEmail);
    addIfNotNull(m, "phone", phone);
    addIfNotNull(m, "verifiedPhone", verifiedPhone);
    addIfNotNull(m, "name", name);
    addIfNotNull(m, "givenName", givenName);
    addIfNotNull(m, "middleName", middleName);
    addIfNotNull(m, "familyName", familyName);
    addIfNotNull(m, "roleNames", roleNames);
    addIfNotNull(m, "userTenants", userTenants);
    addIfNotNull(m, "customAttributes", customAttributes);
    addIfNotNull(m, "picture", picture);
    addIfNotNull(m, "ssoAppIds", ssoAppIds);
    addIfNotNull(m, "status", status);
    addIfNotNull(m, "additionalIdentifiers", additionalIdentifiers);
    addIfNotNull(m, "recoveryEmail", recoveryEmail);
    addIfNotNull(m, "verifiedRecoveryEmail", verifiedRecoveryEmail);
    addIfNotNull(m, "recoveryPhone", recoveryPhone);
    addIfNotNull(m, "verifiedRecoveryPhone", verifiedRecoveryPhone);
    addIfNotNull(m, "familyAssociations", familyAssociations);
    addIfNotNull(m, "sessionClassification", sessionClassification);
    addIfNotNull(m, "strict", strict);
    return m;
  }
}