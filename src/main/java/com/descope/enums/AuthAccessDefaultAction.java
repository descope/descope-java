package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class AuthAccessDefaultAction extends OpenEnum {
  public static final AuthAccessDefaultAction ALLOW = new AuthAccessDefaultAction("allow");
  public static final AuthAccessDefaultAction BLOCK = new AuthAccessDefaultAction("block");

  private AuthAccessDefaultAction(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static AuthAccessDefaultAction of(String value) {
    return value == null || value.isEmpty() ? null : new AuthAccessDefaultAction(value);
  }
}
