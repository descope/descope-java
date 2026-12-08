package com.descope.model.magiclink.request;

import com.descope.model.magiclink.SignUpOptions;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignUpOrInRequest {

  @JsonProperty("URI")
  private String uri;

  private String loginId;
  private SignUpOptions loginOptions;
  private String providerId;
  private String ssoAppId;
}
