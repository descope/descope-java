package com.descope.model.permission;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission {
  private String name;
  private String description;
  private boolean systemDefault;
  // Response only: createBatch must not send it
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String id;

  // Keeps the pre-id constructor for existing callers
  public Permission(String name, String description, boolean systemDefault) {
    this(name, description, systemDefault, null);
  }
}
