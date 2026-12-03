package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class JwtTemplateIssuerType extends OpenEnum {
  public static final JwtTemplateIssuerType LEGACY = new JwtTemplateIssuerType("legacy");
  public static final JwtTemplateIssuerType INBOUND = new JwtTemplateIssuerType("inbound");
  public static final JwtTemplateIssuerType FEDERATED = new JwtTemplateIssuerType("federated");

  private JwtTemplateIssuerType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static JwtTemplateIssuerType of(String value) {
    return value == null || value.isEmpty() ? null : new JwtTemplateIssuerType(value);
  }
}
