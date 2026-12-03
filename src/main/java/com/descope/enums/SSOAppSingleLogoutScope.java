package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppSingleLogoutScope extends OpenEnum {
  public static final SSOAppSingleLogoutScope SESSION = new SSOAppSingleLogoutScope("session");
  public static final SSOAppSingleLogoutScope ALL_SESSIONS = new SSOAppSingleLogoutScope("allSessions");

  private SSOAppSingleLogoutScope(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppSingleLogoutScope of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppSingleLogoutScope(value);
  }
}
