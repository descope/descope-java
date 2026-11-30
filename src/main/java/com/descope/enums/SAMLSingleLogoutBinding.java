package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SAMLSingleLogoutBinding extends OpenEnum {
  public static final SAMLSingleLogoutBinding REDIRECT = new SAMLSingleLogoutBinding("redirect");
  public static final SAMLSingleLogoutBinding POST = new SAMLSingleLogoutBinding("post");
  public static final SAMLSingleLogoutBinding SOAP = new SAMLSingleLogoutBinding("soap");

  private SAMLSingleLogoutBinding(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SAMLSingleLogoutBinding of(String value) {
    return value == null || value.isEmpty() ? null : new SAMLSingleLogoutBinding(value);
  }
}
