package com.descope.model.agentic;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchGovernanceAccessRequestsRequest {
  private Integer limit;
  private Integer page;
  private List<GovernanceSearchField> searchFields;
  private List<GovernanceSortField> sort;
  private String text;
}
