package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonValue;

// An enum-like string type that also keeps values the server adds later
public abstract class OpenEnum {
  private final String value;

  protected OpenEnum(String value) {
    this.value = value;
  }

  @JsonValue
  public String getValue() {
    return value;
  }

  @Override
  public boolean equals(Object o) {
    return o != null && o.getClass() == getClass() && value.equals(((OpenEnum) o).value);
  }

  @Override
  public int hashCode() {
    return value.hashCode();
  }

  @Override
  public String toString() {
    return value;
  }
}
