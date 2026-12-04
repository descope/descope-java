package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class AnalyticsGroupByCreated extends OpenEnum {
  public static final AnalyticsGroupByCreated HOUR = new AnalyticsGroupByCreated("h");
  public static final AnalyticsGroupByCreated DAY = new AnalyticsGroupByCreated("d");
  public static final AnalyticsGroupByCreated WEEK = new AnalyticsGroupByCreated("w");
  public static final AnalyticsGroupByCreated MONTH = new AnalyticsGroupByCreated("m");
  public static final AnalyticsGroupByCreated QUARTER = new AnalyticsGroupByCreated("q");

  private AnalyticsGroupByCreated(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static AnalyticsGroupByCreated of(String value) {
    return value == null || value.isEmpty() ? null : new AnalyticsGroupByCreated(value);
  }
}
