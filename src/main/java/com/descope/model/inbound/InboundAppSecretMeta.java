package com.descope.model.inbound;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppSecretMeta {
  private String id;
  private String name;
  private String status;
  private Long expireTime;
  private Long createdTime;
}
