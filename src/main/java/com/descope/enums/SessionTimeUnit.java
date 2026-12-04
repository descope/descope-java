package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SessionTimeUnit extends OpenEnum {
  public static final SessionTimeUnit SECONDS = new SessionTimeUnit("seconds");
  public static final SessionTimeUnit MINUTES = new SessionTimeUnit("minutes");
  public static final SessionTimeUnit HOURS = new SessionTimeUnit("hours");
  public static final SessionTimeUnit DAYS = new SessionTimeUnit("days");
  public static final SessionTimeUnit WEEKS = new SessionTimeUnit("weeks");

  private SessionTimeUnit(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SessionTimeUnit of(String value) {
    return value == null || value.isEmpty() ? null : new SessionTimeUnit(value);
  }
}
