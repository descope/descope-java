package com.descope.model.outbound;

import com.descope.enums.OutboundAppAccessType;
import com.descope.enums.OutboundAppPrompt;
import com.descope.enums.OutboundAppTokenEndpointAuthMethod;
import com.descope.enums.OutboundAppTokenEndpointAuthSigningAlg;
import com.descope.enums.OutboundAppType;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboundAppRequest {
  private String id;
  private String name;
  private String description;
  private String clientId;
  private String clientSecret;
  private String logo;
  private String discoveryUrl;
  private String authorizationUrl;
  private List<OutboundAppURLParam> authorizationUrlParams;
  private String tokenUrl;
  private List<OutboundAppURLParam> tokenUrlParams;
  private String revocationUrl;
  private List<String> defaultScopes;
  private String defaultRedirectUrl;
  private String callbackDomain;
  private Boolean pkce;
  private OutboundAppAccessType accessType;
  private List<OutboundAppPrompt> prompt;
  private OutboundAppType appType;
  private Boolean useDcr;
  private String dcrUrl;
  private String tenantId;
  private OutboundAppTokenEndpointAuthMethod tokenEndpointAuthMethod;
  // Used with private_key_jwt
  private OutboundAppTokenEndpointAuthSigningAlg tokenEndpointAuthSigningAlg;
  private Boolean useNonce;

  public OutboundAppRequest(String id, String name) {
    this.id = id;
    this.name = name;
  }
}
