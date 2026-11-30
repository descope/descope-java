package com.descope.model.policy;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyRule {
  private String id;
  @JsonSerialize(using = ToStringSerializer.class)
  private Long version;
  // Required
  private String name;
  private String description;
  private Boolean enabled;
  private String ruleFamily;
  private List<String> actionKinds;
  private String effect;
  private String principalType;
  private List<String> principalSelector;
  private List<RuleResourceTarget> resourceTargets;
  private List<PolicyRuleGrant> grants;
  // AND-ed, at most 255
  private List<PolicyRuleCondition> conditions;
  private Integer createdTime;
  private Integer modifiedTime;
  // Server-assigned 1-based position, changed only by reorder
  private Integer evaluationOrder;
  // Epoch seconds, 0 means never
  private Integer expireTime;
}
