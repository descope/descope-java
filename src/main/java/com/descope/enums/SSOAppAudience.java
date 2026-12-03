package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppAudience extends OpenEnum {
  public static final SSOAppAudience PROJECT_ID = new SSOAppAudience("projectId");
  public static final SSOAppAudience CLIENT_ID = new SSOAppAudience("clientId");
  public static final SSOAppAudience APP_ID = new SSOAppAudience("appId");
  public static final SSOAppAudience EMPTY = new SSOAppAudience("empty");

  private SSOAppAudience(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppAudience of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppAudience(value);
  }
}
