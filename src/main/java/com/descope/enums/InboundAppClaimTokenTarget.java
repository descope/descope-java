package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppClaimTokenTarget extends OpenEnum {
  public static final InboundAppClaimTokenTarget ACCESS_TOKEN = new InboundAppClaimTokenTarget("accessToken");
  public static final InboundAppClaimTokenTarget ID_TOKEN = new InboundAppClaimTokenTarget("idToken");
  public static final InboundAppClaimTokenTarget USER_INFO = new InboundAppClaimTokenTarget("userInfo");

  private InboundAppClaimTokenTarget(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppClaimTokenTarget of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppClaimTokenTarget(value);
  }
}
