package com.descope.model.outbound;

import com.descope.enums.OpenEnum;
import com.fasterxml.jackson.annotation.JsonCreator;

public final class OutboundAppTokenEndpointAuthMethod extends OpenEnum {
  public static final OutboundAppTokenEndpointAuthMethod CLIENT_SECRET =
      new OutboundAppTokenEndpointAuthMethod("client_secret");
  public static final OutboundAppTokenEndpointAuthMethod PRIVATE_KEY_JWT =
      new OutboundAppTokenEndpointAuthMethod("private_key_jwt");

  private OutboundAppTokenEndpointAuthMethod(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static OutboundAppTokenEndpointAuthMethod of(String value) {
    return value == null || value.isEmpty() ? null : new OutboundAppTokenEndpointAuthMethod(value);
  }
}
