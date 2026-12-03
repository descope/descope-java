package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppClaimTokenTarget extends OpenEnum {
  public static final SSOAppClaimTokenTarget ACCESS_TOKEN = new SSOAppClaimTokenTarget("accessToken");
  public static final SSOAppClaimTokenTarget ID_TOKEN = new SSOAppClaimTokenTarget("idToken");
  public static final SSOAppClaimTokenTarget USER_INFO = new SSOAppClaimTokenTarget("userInfo");

  private SSOAppClaimTokenTarget(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppClaimTokenTarget of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppClaimTokenTarget(value);
  }
}
