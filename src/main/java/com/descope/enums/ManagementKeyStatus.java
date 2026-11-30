package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class ManagementKeyStatus extends OpenEnum {
  public static final ManagementKeyStatus ACTIVE = new ManagementKeyStatus("active");
  public static final ManagementKeyStatus INACTIVE = new ManagementKeyStatus("inactive");

  private ManagementKeyStatus(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static ManagementKeyStatus of(String value) {
    return value == null || value.isEmpty() ? null : new ManagementKeyStatus(value);
  }
}
