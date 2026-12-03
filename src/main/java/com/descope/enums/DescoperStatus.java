package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class DescoperStatus extends OpenEnum {
  public static final DescoperStatus ENABLED = new DescoperStatus("enabled");
  public static final DescoperStatus DISABLED = new DescoperStatus("disabled");
  public static final DescoperStatus INVITED = new DescoperStatus("invited");
  public static final DescoperStatus EXPIRED = new DescoperStatus("expired");

  private DescoperStatus(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static DescoperStatus of(String value) {
    return value == null || value.isEmpty() ? null : new DescoperStatus(value);
  }
}
