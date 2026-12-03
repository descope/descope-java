package com.descope.model.ssoapp;

import com.descope.enums.SSOAppClaimTokenTarget;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The tokens a mapped claim is written to.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOAppClaimTokenTargets {
  /** Empty means every token. */
  private List<SSOAppClaimTokenTarget> tokens;
}
