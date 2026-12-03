package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppSignatureAlgorithm extends OpenEnum {
  public static final SSOAppSignatureAlgorithm SHA256 = new SSOAppSignatureAlgorithm("sha256");

  private SSOAppSignatureAlgorithm(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppSignatureAlgorithm of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppSignatureAlgorithm(value);
  }
}
