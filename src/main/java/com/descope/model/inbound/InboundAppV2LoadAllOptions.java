package com.descope.model.inbound;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppV2LoadAllOptions {
  private Integer page;
  private Integer limit;
  private String createdBy;
  private Boolean agentic;
}
