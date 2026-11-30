package com.descope.model.outbound;

import com.descope.enums.OpenEnum;
import com.fasterxml.jackson.annotation.JsonCreator;

public final class OutboundAppPrompt extends OpenEnum {
  public static final OutboundAppPrompt NONE = new OutboundAppPrompt("none");
  public static final OutboundAppPrompt LOGIN = new OutboundAppPrompt("login");
  public static final OutboundAppPrompt CONSENT = new OutboundAppPrompt("consent");
  public static final OutboundAppPrompt SELECT_ACCOUNT = new OutboundAppPrompt("select_account");

  private OutboundAppPrompt(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static OutboundAppPrompt of(String value) {
    return value == null || value.isEmpty() ? null : new OutboundAppPrompt(value);
  }
}
