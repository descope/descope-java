package com.descope.model.inbound;

import com.descope.enums.InboundAppClientAssertionKeySource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppClientAssertion {
  private InboundAppClientAssertionKeySource keySource;
  private String jwksUri;
  private String publicKey;
  private String signAlgorithm;
}
