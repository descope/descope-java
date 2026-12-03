package com.descope.model.ssoapp;

import com.descope.enums.SSOAppClaimTokenTarget;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The claims an app scope adds to its tokens.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOAppScopeClaimMapping {
  private String scope;
  /** Used only when useProjectMapping is false. */
  private Map<String, String> claims;
  private String description;
  /** Reuse the project-wide mapping's entry for this scope. */
  private Boolean useProjectMapping;
  /** The scope is always granted and cannot be deselected. */
  private Boolean mandatory;
  /** The tokens each claim is written to, by claim. */
  private Map<String, SSOAppClaimTokenTargets> claimTargets;
}
