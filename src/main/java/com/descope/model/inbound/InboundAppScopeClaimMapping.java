package com.descope.model.inbound;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppScopeClaimMapping {
  private String scope;
  private Map<String, String> claims;
  private String description;
  private Boolean useProjectMapping;
  private Boolean mandatory;
  private Map<String, InboundAppClaimTokenTargets> claimTargets;
}
