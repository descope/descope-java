package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class ListType extends OpenEnum {
  public static final ListType TEXTS = new ListType("texts");
  public static final ListType IPS = new ListType("ips");
  public static final ListType JSON = new ListType("json");

  private ListType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static ListType of(String value) {
    return value == null || value.isEmpty() ? null : new ListType(value);
  }
}
