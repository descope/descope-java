package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppClientType extends OpenEnum {
  public static final InboundAppClientType CONFIDENTIAL = new InboundAppClientType("confidential");
  public static final InboundAppClientType PUBLIC = new InboundAppClientType("public");

  private InboundAppClientType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppClientType of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppClientType(value);
  }
}
