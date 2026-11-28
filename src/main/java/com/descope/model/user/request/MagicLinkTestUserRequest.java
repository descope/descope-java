package com.descope.model.user.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("checkstyle:MemberName")
public class MagicLinkTestUserRequest {
  private String loginId;
  private String deliveryMethod;
  private String URI;

  // Lombok's getURI would serialize as "uri", which the server drops
  @JsonProperty("redirectUrl")
  public String getURI() {
    return URI;
  }
}
