package com.descope.model.inbound;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppMtlsClientAuth {
  private List<InboundAppMtlsCredential> credentials;
}
