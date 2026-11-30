package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class JWTBearerSignAlgorithm extends OpenEnum {
  public static final JWTBearerSignAlgorithm RS256 = new JWTBearerSignAlgorithm("RS256");
  public static final JWTBearerSignAlgorithm ES256 = new JWTBearerSignAlgorithm("ES256");
  public static final JWTBearerSignAlgorithm ES384 = new JWTBearerSignAlgorithm("ES384");
  public static final JWTBearerSignAlgorithm ES512 = new JWTBearerSignAlgorithm("ES512");

  private JWTBearerSignAlgorithm(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static JWTBearerSignAlgorithm of(String value) {
    return value == null || value.isEmpty() ? null : new JWTBearerSignAlgorithm(value);
  }
}
