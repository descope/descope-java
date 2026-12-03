package com.descope.model.auth;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InviteOptions {
  private String inviteUrl;
  private String templateId;
  private Map<String, String> templateOptions;
  private Boolean sendEmail;
  private Boolean sendSMS;
  private String locale;

  // Keeps the constructor callers used before locale
  public InviteOptions(String inviteUrl, String templateId, Map<String, String> templateOptions, Boolean sendEmail,
      Boolean sendSMS) {
    this.inviteUrl = inviteUrl;
    this.templateId = templateId;
    this.templateOptions = templateOptions;
    this.sendEmail = sendEmail;
    this.sendSMS = sendSMS;
  }
}
