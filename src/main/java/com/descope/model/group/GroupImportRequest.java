package com.descope.model.group;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A custom group to import: created, or added to if the tenant already has one with that name. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GroupImportRequest {
  private String tenantId;
  private String name;
  private String description;
  private List<String> roleNames;
  // The members; they must already be members of the tenant
  private List<String> userIds;
  private List<String> loginIds;
}
