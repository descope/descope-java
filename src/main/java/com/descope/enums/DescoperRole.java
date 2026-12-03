package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class DescoperRole extends OpenEnum {
  public static final DescoperRole ADMIN = new DescoperRole("admin");
  public static final DescoperRole DEVELOPER = new DescoperRole("developer");
  public static final DescoperRole SUPPORT = new DescoperRole("support");
  public static final DescoperRole AUDITOR = new DescoperRole("auditor");

  private DescoperRole(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static DescoperRole of(String value) {
    return value == null || value.isEmpty() ? null : new DescoperRole(value);
  }
}
