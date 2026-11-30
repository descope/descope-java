package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SAMLSingleLogoutScope extends OpenEnum {
  public static final SAMLSingleLogoutScope SESSION = new SAMLSingleLogoutScope("session");
  public static final SAMLSingleLogoutScope ALL_SESSIONS = new SAMLSingleLogoutScope("allSessions");

  private SAMLSingleLogoutScope(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SAMLSingleLogoutScope of(String value) {
    return value == null || value.isEmpty() ? null : new SAMLSingleLogoutScope(value);
  }
}
