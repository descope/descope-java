package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppWorkloadFederationType extends OpenEnum {
  public static final InboundAppWorkloadFederationType SPIFFE = new InboundAppWorkloadFederationType("spiffe");
  public static final InboundAppWorkloadFederationType OIDC = new InboundAppWorkloadFederationType("oidc");

  private InboundAppWorkloadFederationType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppWorkloadFederationType of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppWorkloadFederationType(value);
  }
}
