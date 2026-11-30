package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SAMLSignatureAlgorithm extends OpenEnum {
  public static final SAMLSignatureAlgorithm SHA256 = new SAMLSignatureAlgorithm("sha256");

  private SAMLSignatureAlgorithm(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SAMLSignatureAlgorithm of(String value) {
    return value == null || value.isEmpty() ? null : new SAMLSignatureAlgorithm(value);
  }
}
