package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class UserStatusValue extends OpenEnum {
  public static final UserStatusValue ENABLED = new UserStatusValue("enabled");
  public static final UserStatusValue DISABLED = new UserStatusValue("disabled");
  public static final UserStatusValue INVITED = new UserStatusValue("invited");
  public static final UserStatusValue EXPIRED = new UserStatusValue("expired");

  private UserStatusValue(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static UserStatusValue of(String value) {
    return value == null || value.isEmpty() ? null : new UserStatusValue(value);
  }
}
