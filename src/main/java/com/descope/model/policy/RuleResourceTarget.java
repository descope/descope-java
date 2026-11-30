package com.descope.model.policy;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleResourceTarget {
  // Required
  private String type;
  // Matches every resource of type when true, otherwise only ids
  private Boolean allOfType;
  private List<String> ids;
}
