package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SessionTimeLimitRule extends OpenEnum {
  // The group does not override the limit: members are treated like users with no group
  public static final SessionTimeLimitRule UNSPECIFIED =
      new SessionTimeLimitRule("SESSION_TIME_LIMIT_RULE_UNSPECIFIED");
  // The shortest limit among all the tenants the user belongs to
  public static final SessionTimeLimitRule MIN_OF_TENANTS =
      new SessionTimeLimitRule("SESSION_TIME_LIMIT_RULE_MIN_OF_TENANTS");
  // The project-wide session time limit
  public static final SessionTimeLimitRule PROJECT_SETTINGS =
      new SessionTimeLimitRule("SESSION_TIME_LIMIT_RULE_PROJECT_SETTINGS");
  // The limit of the tenant the session is currently in
  public static final SessionTimeLimitRule CURRENT_TENANT =
      new SessionTimeLimitRule("SESSION_TIME_LIMIT_RULE_CURRENT_TENANT");

  private SessionTimeLimitRule(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SessionTimeLimitRule of(String value) {
    return value == null || value.isEmpty() ? null : new SessionTimeLimitRule(value);
  }
}
