package com.descope.model.inbound;

import com.descope.enums.InboundAppWorkloadFederationType;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppWorkloadClientAssertion {
  private InboundAppWorkloadFederationType federationType;
  private String trustDomain;
  private String issuer;
  private String jwksUri;
  private List<String> allowedSubjects;
  private String signAlgorithm;
}
