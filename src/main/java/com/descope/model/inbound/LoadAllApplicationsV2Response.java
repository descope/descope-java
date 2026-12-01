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
public class LoadAllApplicationsV2Response {
  private List<InboundAppV2> apps;
  private Integer total;
}
