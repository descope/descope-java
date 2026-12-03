package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class JwtTemplateType extends OpenEnum {
  public static final JwtTemplateType KEY = new JwtTemplateType("key");
  public static final JwtTemplateType USER = new JwtTemplateType("user");

  private JwtTemplateType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static JwtTemplateType of(String value) {
    return value == null || value.isEmpty() ? null : new JwtTemplateType(value);
  }
}
