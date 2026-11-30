package com.descope.model.agentic;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class XaaAgenticIdentitiesResponse {
  private List<AgenticIdentity> identities;
  private List<String> skippedConsentIds;
}
