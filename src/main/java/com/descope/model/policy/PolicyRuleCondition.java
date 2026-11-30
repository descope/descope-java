package com.descope.model.policy;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyRuleCondition {
  // Required
  private String key;
  // equal, notEqual, contains, notContains, in or notIn
  private String operator;
  // A scalar for equal/contains, a list for in/notIn
  private Object value;
}
