package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class AuthAccessRuleEffect extends OpenEnum {
  public static final AuthAccessRuleEffect ALLOW = new AuthAccessRuleEffect("allow");
  public static final AuthAccessRuleEffect BLOCK = new AuthAccessRuleEffect("block");

  private AuthAccessRuleEffect(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static AuthAccessRuleEffect of(String value) {
    return value == null || value.isEmpty() ? null : new AuthAccessRuleEffect(value);
  }
}
