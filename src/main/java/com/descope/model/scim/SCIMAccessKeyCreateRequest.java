package com.descope.model.scim;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SCIMAccessKeyCreateRequest {
  private String tenantId;
  private String ssoId;
  private String name;
  private String description;
  // 0, the default, means never expires
  @JsonInclude(JsonInclude.Include.NON_DEFAULT)
  @JsonSerialize(using = ToStringSerializer.class)
  private Long expireTime;
}
