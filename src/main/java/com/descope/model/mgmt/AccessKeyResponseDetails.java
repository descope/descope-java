package com.descope.model.mgmt;

import com.descope.model.auth.AssociatedTenant;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AccessKeyResponseDetails {
  private String id;
  private String name;
  private String description;
  private List<String> roleNames;
  private List<AssociatedTenant> keyTenants;
  private String status;
  private long createdTime;
  private long expireTime;
  private String createdBy;
  private String clientId;
  private String userId;
  private List<String> permittedIps;
  private String boundUserId;
  private Map<String, Object> customClaims;
  private Map<String, Object> customAttributes;
  /** When the key was last used, in epoch seconds. It can be behind by about 15 minutes. 0 means no use was recorded. */
  private long lastUsedTime;

  // Keep the previous all-args constructors for binary compatibility
  public AccessKeyResponseDetails(String id, String name, String description, List<String> roleNames,
      List<AssociatedTenant> keyTenants, String status, long createdTime, long expireTime, String createdBy,
      String clientId, String userId, List<String> permittedIps) {
    this(id, name, description, roleNames, keyTenants, status, createdTime, expireTime, createdBy, clientId, userId,
        permittedIps, null, null, null);
  }

  public AccessKeyResponseDetails(String id, String name, String description, List<String> roleNames,
      List<AssociatedTenant> keyTenants, String status, long createdTime, long expireTime, String createdBy,
      String clientId, String userId, List<String> permittedIps, String boundUserId, Map<String, Object> customClaims,
      Map<String, Object> customAttributes) {
    this(id, name, description, roleNames, keyTenants, status, createdTime, expireTime, createdBy, clientId, userId,
        permittedIps, boundUserId, customClaims, customAttributes, 0);
  }
}
