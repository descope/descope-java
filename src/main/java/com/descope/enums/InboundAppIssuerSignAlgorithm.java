package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppIssuerSignAlgorithm extends OpenEnum {
  public static final InboundAppIssuerSignAlgorithm RS256 = new InboundAppIssuerSignAlgorithm("RS256");
  public static final InboundAppIssuerSignAlgorithm ES256 = new InboundAppIssuerSignAlgorithm("ES256");
  public static final InboundAppIssuerSignAlgorithm ES384 = new InboundAppIssuerSignAlgorithm("ES384");
  public static final InboundAppIssuerSignAlgorithm ES512 = new InboundAppIssuerSignAlgorithm("ES512");

  private InboundAppIssuerSignAlgorithm(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppIssuerSignAlgorithm of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppIssuerSignAlgorithm(value);
  }
}
