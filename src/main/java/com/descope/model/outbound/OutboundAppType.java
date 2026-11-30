package com.descope.model.outbound;

import com.descope.enums.OpenEnum;
import com.fasterxml.jackson.annotation.JsonCreator;

public final class OutboundAppType extends OpenEnum {
  public static final OutboundAppType OAUTH = new OutboundAppType("oauth");
  public static final OutboundAppType API_KEY = new OutboundAppType("apikey");

  private OutboundAppType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static OutboundAppType of(String value) {
    return value == null || value.isEmpty() ? null : new OutboundAppType(value);
  }
}
