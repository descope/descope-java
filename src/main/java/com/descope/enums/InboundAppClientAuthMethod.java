package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppClientAuthMethod extends OpenEnum {
  public static final InboundAppClientAuthMethod CLIENT_SECRET = new InboundAppClientAuthMethod("clientSecret");
  public static final InboundAppClientAuthMethod PRIVATE_KEY_JWT = new InboundAppClientAuthMethod("privateKeyJwt");
  public static final InboundAppClientAuthMethod WORKLOAD_IDENTITY = new InboundAppClientAuthMethod("workloadIdentity");
  public static final InboundAppClientAuthMethod MTLS = new InboundAppClientAuthMethod("mtls");

  private InboundAppClientAuthMethod(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppClientAuthMethod of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppClientAuthMethod(value);
  }
}
