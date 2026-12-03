package com.descope.model.inbound;

import com.descope.enums.InboundAppIssuerSignAlgorithm;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppIssuerSettings {
  private String jwksUri;
  private InboundAppIssuerSignAlgorithm signAlgorithm;
  private String userInfoUri;
  private String externalIdFieldName;
  private Boolean jitDisabled;
  private InboundAppAttributeMapping attributeMapping;
}
