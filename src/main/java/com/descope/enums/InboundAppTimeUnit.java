package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppTimeUnit extends OpenEnum {
  public static final InboundAppTimeUnit SECONDS = new InboundAppTimeUnit("seconds");
  public static final InboundAppTimeUnit MINUTES = new InboundAppTimeUnit("minutes");
  public static final InboundAppTimeUnit HOURS = new InboundAppTimeUnit("hours");
  public static final InboundAppTimeUnit DAYS = new InboundAppTimeUnit("days");
  public static final InboundAppTimeUnit WEEKS = new InboundAppTimeUnit("weeks");

  private InboundAppTimeUnit(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppTimeUnit of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppTimeUnit(value);
  }
}
