package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class FGACheckPathStepType extends OpenEnum {
  public static final FGACheckPathStepType UNKNOWN = new FGACheckPathStepType("UNKNOWN");
  public static final FGACheckPathStepType RELATION = new FGACheckPathStepType("RELATION");
  public static final FGACheckPathStepType INTERSECTION = new FGACheckPathStepType("INTERSECTION");

  private FGACheckPathStepType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static FGACheckPathStepType of(String value) {
    return value == null || value.isEmpty() ? null : new FGACheckPathStepType(value);
  }
}
