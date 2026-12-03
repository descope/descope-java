package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class JwtTemplateAuthSchema extends OpenEnum {
  public static final JwtTemplateAuthSchema DEFAULT = new JwtTemplateAuthSchema("default");
  public static final JwtTemplateAuthSchema TENANT_ONLY = new JwtTemplateAuthSchema("tenantOnly");
  public static final JwtTemplateAuthSchema NONE = new JwtTemplateAuthSchema("none");

  private JwtTemplateAuthSchema(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static JwtTemplateAuthSchema of(String value) {
    return value == null || value.isEmpty() ? null : new JwtTemplateAuthSchema(value);
  }
}
