package com.descope.model.outbound;

import com.descope.enums.OpenEnum;
import com.fasterxml.jackson.annotation.JsonCreator;

public final class OutboundAppTokenEndpointAuthSigningAlg extends OpenEnum {
  public static final OutboundAppTokenEndpointAuthSigningAlg RS256 =
      new OutboundAppTokenEndpointAuthSigningAlg("RS256");
  public static final OutboundAppTokenEndpointAuthSigningAlg RS512 =
      new OutboundAppTokenEndpointAuthSigningAlg("RS512");

  private OutboundAppTokenEndpointAuthSigningAlg(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static OutboundAppTokenEndpointAuthSigningAlg of(String value) {
    return value == null || value.isEmpty() ? null : new OutboundAppTokenEndpointAuthSigningAlg(value);
  }
}
