package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class PasskeyAttestation extends OpenEnum {
  public static final PasskeyAttestation NONE = new PasskeyAttestation("none");
  public static final PasskeyAttestation INDIRECT = new PasskeyAttestation("indirect");
  public static final PasskeyAttestation DIRECT = new PasskeyAttestation("direct");

  private PasskeyAttestation(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static PasskeyAttestation of(String value) {
    return value == null || value.isEmpty() ? null : new PasskeyAttestation(value);
  }
}
