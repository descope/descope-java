package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppSingleLogoutBinding extends OpenEnum {
  public static final SSOAppSingleLogoutBinding REDIRECT = new SSOAppSingleLogoutBinding("redirect");
  public static final SSOAppSingleLogoutBinding POST = new SSOAppSingleLogoutBinding("post");
  public static final SSOAppSingleLogoutBinding SOAP = new SSOAppSingleLogoutBinding("soap");

  private SSOAppSingleLogoutBinding(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppSingleLogoutBinding of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppSingleLogoutBinding(value);
  }
}
