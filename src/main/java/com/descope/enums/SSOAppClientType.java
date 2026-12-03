package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppClientType extends OpenEnum {
  public static final SSOAppClientType CONFIDENTIAL = new SSOAppClientType("confidential");
  public static final SSOAppClientType PUBLIC = new SSOAppClientType("public");

  private SSOAppClientType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppClientType of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppClientType(value);
  }
}
