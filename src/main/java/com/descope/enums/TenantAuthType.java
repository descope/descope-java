package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

public enum TenantAuthType {
  OIDC("oidc"),
  SAML("saml"),
  NONE("none");

  @Getter
  @JsonValue
  private final String value;

  TenantAuthType(String value) {
    this.value = value;
  }

  // Unknown values parse as null
  @JsonCreator
  public static TenantAuthType fromValue(String value) {
    for (TenantAuthType t : values()) {
      if (t.value.equals(value)) {
        return t;
      }
    }
    return null;
  }
}
