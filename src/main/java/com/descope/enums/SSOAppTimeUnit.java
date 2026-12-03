package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppTimeUnit extends OpenEnum {
  public static final SSOAppTimeUnit SECONDS = new SSOAppTimeUnit("seconds");
  public static final SSOAppTimeUnit MINUTES = new SSOAppTimeUnit("minutes");
  public static final SSOAppTimeUnit HOURS = new SSOAppTimeUnit("hours");
  public static final SSOAppTimeUnit DAYS = new SSOAppTimeUnit("days");
  public static final SSOAppTimeUnit WEEKS = new SSOAppTimeUnit("weeks");

  private SSOAppTimeUnit(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppTimeUnit of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppTimeUnit(value);
  }
}
