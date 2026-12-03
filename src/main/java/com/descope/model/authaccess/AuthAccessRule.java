package com.descope.model.authaccess;

import com.descope.enums.AuthAccessRuleEffect;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthAccessRule {
  // Server-generated: rejected on create, required on update
  private String id;
  private String name;
  private String description;
  // Defaults to true on create
  private Boolean enabled;
  // Required on create; evaluation is first-match
  private AuthAccessRuleEffect effect;
  private Integer createdTime;
  private Integer modifiedTime;
  // 1-based, set through reorder and settings
  private Integer evaluationOrder;
  // Epoch seconds; 0 means never
  private Integer expireTime;
  // All must match; null keeps the current conditions, empty items clear them
  private AuthAccessConditionList conditionsList;
}
