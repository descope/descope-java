package com.descope.model.group;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** The settings of a custom group, for creating or updating it. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupRequest {
  // The group name, unique among the tenant's custom groups (required)
  private String name;
  private String description;
  // The roles the group's members get in the group's tenant: project roles or roles of that tenant
  private List<String> roleNames;
  // The members to create the group with; they must already be members of the tenant.
  // Used on create only: change the members of an existing group with addMembers / removeMembers.
  private List<String> userIds;
  private List<String> loginIds;
  private List<GroupFGARelation> fgaRelations;
}
