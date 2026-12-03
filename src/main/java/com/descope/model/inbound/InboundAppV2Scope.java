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
public class InboundAppV2Scope {
  private String name;
  private String description;
  private Boolean optional;
  private List<String> values;
}
