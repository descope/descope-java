package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppTokenTarget extends OpenEnum {
  public static final InboundAppTokenTarget ACCESS_TOKEN = new InboundAppTokenTarget("accessToken");
  public static final InboundAppTokenTarget ID_TOKEN = new InboundAppTokenTarget("idToken");
  public static final InboundAppTokenTarget USER_INFO = new InboundAppTokenTarget("userInfo");

  private InboundAppTokenTarget(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppTokenTarget of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppTokenTarget(value);
  }
}
