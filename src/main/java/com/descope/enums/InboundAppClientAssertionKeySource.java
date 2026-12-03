package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppClientAssertionKeySource extends OpenEnum {
  public static final InboundAppClientAssertionKeySource JWKS = new InboundAppClientAssertionKeySource("jwks");
  public static final InboundAppClientAssertionKeySource PUBLIC_KEY =
      new InboundAppClientAssertionKeySource("publicKey");

  private InboundAppClientAssertionKeySource(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppClientAssertionKeySource of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppClientAssertionKeySource(value);
  }
}
