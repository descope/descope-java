package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppDefaultAudience extends OpenEnum {
  public static final InboundAppDefaultAudience PROJECT_ID = new InboundAppDefaultAudience("projectId");
  public static final InboundAppDefaultAudience CLIENT_ID = new InboundAppDefaultAudience("clientId");

  private InboundAppDefaultAudience(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppDefaultAudience of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppDefaultAudience(value);
  }
}
