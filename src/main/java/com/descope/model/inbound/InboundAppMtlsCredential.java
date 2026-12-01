package com.descope.model.inbound;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppMtlsCredential {
  private String id;
  private String name;
  private String subjectDn;
  private String pem;
  private String thumbprint;
  private Integer createdAt;
}
