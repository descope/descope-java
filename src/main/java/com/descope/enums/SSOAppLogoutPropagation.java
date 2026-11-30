package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppLogoutPropagation extends OpenEnum {
  public static final SSOAppLogoutPropagation NONE = new SSOAppLogoutPropagation("none");
  public static final SSOAppLogoutPropagation ALL_APPS = new SSOAppLogoutPropagation("allApps");

  private SSOAppLogoutPropagation(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppLogoutPropagation of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppLogoutPropagation(value);
  }
}
