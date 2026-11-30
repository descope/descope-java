package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class OutboundAppAccessType extends OpenEnum {
  public static final OutboundAppAccessType OFFLINE = new OutboundAppAccessType("offline");
  public static final OutboundAppAccessType ONLINE = new OutboundAppAccessType("online");

  private OutboundAppAccessType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static OutboundAppAccessType of(String value) {
    return value == null || value.isEmpty() ? null : new OutboundAppAccessType(value);
  }
}
