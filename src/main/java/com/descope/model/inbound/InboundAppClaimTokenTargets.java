package com.descope.model.inbound;

import com.descope.enums.InboundAppClaimTokenTarget;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppClaimTokenTargets {
  private List<InboundAppClaimTokenTarget> tokens;
}
