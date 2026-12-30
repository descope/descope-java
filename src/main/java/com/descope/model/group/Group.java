package com.descope.model.group;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Group {
  private String id;
  private String display;
  private List<GroupMember> members;
  // The SSO configuration the group came from; "default_ssoid" for the tenant's default
  // (empty for custom groups)
  private String ssoId;
  private String description;
  // Where the group comes from: "scim", "jit" or "custom"
  private String source;
  // The roles the members get in the group's tenant; only set on custom groups
  private List<String> roleNames;
  // The FGA relations the members get; only set on custom groups
  private List<GroupFGARelation> fgaRelations;

  public Group(String id, String display, List<GroupMember> members) {
    this(id, display, members, null);
  }

  // Kept for binary compatibility.
  public Group(String id, String display, List<GroupMember> members, String ssoId) {
    this(id, display, members, ssoId, null, null, null, null);
  }
}
