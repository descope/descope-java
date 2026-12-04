package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class ClaimTokenTarget extends OpenEnum {
  public static final ClaimTokenTarget ACCESS_TOKEN = new ClaimTokenTarget("accessToken");
  public static final ClaimTokenTarget ID_TOKEN = new ClaimTokenTarget("idToken");
  public static final ClaimTokenTarget USER_INFO = new ClaimTokenTarget("userInfo");

  private ClaimTokenTarget(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static ClaimTokenTarget of(String value) {
    return value == null || value.isEmpty() ? null : new ClaimTokenTarget(value);
  }
}
