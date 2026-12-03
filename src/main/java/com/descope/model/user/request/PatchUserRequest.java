package com.descope.model.user.request;

import static com.descope.utils.CollectionUtils.addIfNotNull;

import com.descope.enums.UserStatusValue;
import com.descope.model.auth.AssociatedTenant;
import com.descope.model.user.AssociatedFamily;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Setter;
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
  Map<String, Object> customAttributes;
  String picture;
  Boolean verifiedEmail;
  Boolean verifiedPhone;
  List<String> ssoAppIds;
  UserStatusValue status;
  List<String> additionalIdentifiers;
  String recoveryEmail;
  String recoveryPhone;
  Boolean verifiedRecoveryEmail;
  Boolean verifiedRecoveryPhone;
  /** Session classification name: null keeps the current one, "" removes it. */
  String sessionClassification;
  /** When true, setting custom attributes the project does not declare fails the request. */
  Boolean strict;
  /** Replaces the user's tenants: null keeps them, an empty list clears them. */
  @Setter(AccessLevel.NONE)
  List<AssociatedTenant> userTenantsList;
  /** Replaces the user's families: null keeps them, an empty list clears them. */
  List<AssociatedFamily> familyAssociationsList;

  // Keeps the constructor callers used before the status, recovery, session classification and list fields
  public PatchUserRequest(String name, String givenName, String middleName, String familyName, String phone,
      String email, List<String> roleNames, List<AssociatedTenant> userTenants, Map<String, Object> customAttributes,
      String picture, Boolean verifiedEmail, Boolean verifiedPhone, List<String> ssoAppIds) {
    this.name = name;
    this.givenName = givenName;
    this.middleName = middleName;
    this.familyName = familyName;
    this.phone = phone;
    this.email = email;
    this.roleNames = roleNames;
    this.userTenantsList = userTenants;
    this.customAttributes = customAttributes;
    this.picture = picture;
    this.verifiedEmail = verifiedEmail;
    this.verifiedPhone = verifiedPhone;
    this.ssoAppIds = ssoAppIds;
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
    addIfNotNull(m, "customAttributes", customAttributes);
    addIfNotNull(m, "picture", picture);
    addIfNotNull(m, "ssoAppIDs", ssoAppIds);
    addIfNotNull(m, "status", status);
    addIfNotNull(m, "additionalIdentifiers", additionalIdentifiers);
    addIfNotNull(m, "recoveryEmail", recoveryEmail);
    addIfNotNull(m, "recoveryPhone", recoveryPhone);
    addIfNotNull(m, "verifiedRecoveryEmail", verifiedRecoveryEmail);
    addIfNotNull(m, "verifiedRecoveryPhone", verifiedRecoveryPhone);
    addIfNotNull(m, "sessionClassification", sessionClassification);
    addIfNotNull(m, "strict", strict);
    if (userTenantsList != null) {
      m.put("userTenantsList", Collections.singletonMap("items", userTenantsList));
    }
    if (familyAssociationsList != null) {
      m.put("familyAssociationsList", Collections.singletonMap("items", familyAssociationsList));
    }
    return m;
  }

  // Alias for userTenantsList
  public List<AssociatedTenant> getUserTenants() {
    return userTenantsList;
  }

  // Alias for userTenantsList
  public void setUserTenants(List<AssociatedTenant> userTenants) {
    this.userTenantsList = userTenants;
  }

  public abstract static class PatchUserRequestBuilder<C extends PatchUserRequest,
      B extends PatchUserRequestBuilder<C, B>> {
    // Private on purpose: replaces Lombok's public method, so callers use the userTenants alias
    private B userTenantsList(List<AssociatedTenant> userTenantsList) {
      this.userTenantsList = userTenantsList;
      return self();
    }

    // Alias for userTenantsList
    public B userTenants(List<AssociatedTenant> userTenants) {
      return userTenantsList(userTenants);
    }
  }
}
