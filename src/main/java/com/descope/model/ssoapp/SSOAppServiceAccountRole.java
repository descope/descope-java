package com.descope.model.ssoapp;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Application roles this app holds, as a client_credentials service account, in another federated app.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOAppServiceAccountRole {
  /** Required ID of the app that defines the roles. */
  private String targetAppId;
  /** Role IDs defined on the target app. */
  private List<String> roleIds;
}
