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
public class GovernanceAccessRequestTarget {
  private String name;
  private String kind;
  private String targetId;
  private List<String> scopes;
  private Boolean allScopes;
}
