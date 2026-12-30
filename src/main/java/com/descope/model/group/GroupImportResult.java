package com.descope.model.group;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** The outcome of importing one custom group. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupImportResult {
  private String tenantId;
  private String name;
  private String groupId;
  // true if the group was created, false if an existing group was updated
  private boolean created;
  // Why importing this group failed; empty when it succeeded
  private String failure;
}
