package com.descope.model.inbound;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppV2CreateResponse {
  private String id;
  @ToString.Exclude
  @JsonProperty("cleartext")
  private String secret;
  private String clientId;
}
