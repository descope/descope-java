package com.descope.model.user.request;

import static com.descope.utils.CollectionUtils.addIfNotNull;

import com.descope.model.auth.AssociatedTenant;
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
  /** Replaces the user's tenants: null keeps them, an empty list clears them. */
  @Setter(AccessLevel.NONE)
  List<AssociatedTenant> userTenantsList;
  Map<String, Object> customAttributes;
  String picture;
  Boolean verifiedEmail;
  Boolean verifiedPhone;
  List<String> ssoAppIds;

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
    if (userTenantsList != null) {
      m.put("userTenantsList", Collections.singletonMap("items", userTenantsList));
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
