package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class PolicyRuleDefaultAction extends OpenEnum {
  public static final PolicyRuleDefaultAction ALLOW = new PolicyRuleDefaultAction("allow");
  public static final PolicyRuleDefaultAction BLOCK = new PolicyRuleDefaultAction("block");

  private PolicyRuleDefaultAction(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static PolicyRuleDefaultAction of(String value) {
    return value == null || value.isEmpty() ? null : new PolicyRuleDefaultAction(value);
  }
}
