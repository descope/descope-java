package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class JwtTemplateEmptyClaimPolicy extends OpenEnum {
  public static final JwtTemplateEmptyClaimPolicy NONE = new JwtTemplateEmptyClaimPolicy("none");
  public static final JwtTemplateEmptyClaimPolicy NIL = new JwtTemplateEmptyClaimPolicy("nil");
  public static final JwtTemplateEmptyClaimPolicy DELETE = new JwtTemplateEmptyClaimPolicy("delete");

  private JwtTemplateEmptyClaimPolicy(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static JwtTemplateEmptyClaimPolicy of(String value) {
    return value == null || value.isEmpty() ? null : new JwtTemplateEmptyClaimPolicy(value);
  }
}
