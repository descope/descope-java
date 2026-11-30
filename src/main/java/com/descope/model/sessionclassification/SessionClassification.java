package com.descope.model.sessionclassification;

import com.descope.enums.SessionTimeLimitRule;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionClassification {
  // Unique per project and immutable
  private String name;
  private String description;
  private SessionTimeLimitRule sessionTimeLimitRule;
  private Boolean accessAllTenants;
  // 0 means unlimited for members
  private Integer maxConcurrentSessions;
  // Server computed; ignored on write
  private Integer createdTime;
  private Integer modifiedTime;
  // Send back on update to reject conflicting writes
  private Integer version;
}
