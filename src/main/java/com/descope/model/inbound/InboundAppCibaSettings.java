package com.descope.model.inbound;

import com.descope.enums.InboundAppCibaNotificationMethod;
import com.descope.enums.InboundAppTimeUnit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppCibaSettings {
  private Boolean enabled;
  private Integer expirationTime;
  private InboundAppTimeUnit expirationTimeUnit;
  private String emailServiceProvider;
  private String emailServiceProviderFallback;
  private String emailServiceTemplateId;
  private String loginPageURL;
  private InboundAppCibaNotificationMethod notificationMethod;
  private String pushAppleServiceProvider;
  private String pushAndroidServiceProvider;
  private Boolean pushEmailFallback;
}
