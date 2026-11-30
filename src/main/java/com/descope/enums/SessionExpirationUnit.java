package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SessionExpirationUnit extends OpenEnum {
  public static final SessionExpirationUnit SECONDS = new SessionExpirationUnit("seconds");
  public static final SessionExpirationUnit MINUTES = new SessionExpirationUnit("minutes");
  public static final SessionExpirationUnit HOURS = new SessionExpirationUnit("hours");
  public static final SessionExpirationUnit DAYS = new SessionExpirationUnit("days");
  public static final SessionExpirationUnit WEEKS = new SessionExpirationUnit("weeks");

  private SessionExpirationUnit(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SessionExpirationUnit of(String value) {
    return value == null || value.isEmpty() ? null : new SessionExpirationUnit(value);
  }
}
