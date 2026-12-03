package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppCibaNotificationMethod extends OpenEnum {
  public static final InboundAppCibaNotificationMethod EMAIL = new InboundAppCibaNotificationMethod("email");
  public static final InboundAppCibaNotificationMethod PUSH = new InboundAppCibaNotificationMethod("push");

  private InboundAppCibaNotificationMethod(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppCibaNotificationMethod of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppCibaNotificationMethod(value);
  }
}
