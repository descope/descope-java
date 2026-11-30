package com.descope.model.scopeclaimmapping;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScopeClaimMappingEntry {
  private String scope;
  // Claim name to a static value or a {{...}} template
  private Map<String, String> claims;
  // Documentation only, not used at token generation
  private String description;
  // Keyed by claim name; a claim without an entry goes to every token
  private Map<String, ClaimTokenTargets> claimTargets;
  // Applied only to applications created afterwards
  private Boolean addToNewApplications;
}
