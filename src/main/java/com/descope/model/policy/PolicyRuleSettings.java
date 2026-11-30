package com.descope.model.policy;

import com.descope.enums.PolicyRuleDefaultAction;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyRuleSettings {
  // Required on update; null while unconfigured
  private PolicyRuleDefaultAction defaultAction;
  @JsonSerialize(using = ToStringSerializer.class)
  private Long version;
}
