package com.descope.model.ssoapp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The mutual-TLS client authentication methods an app accepts.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MTLSClientAuthMethods {
  private MTLSClientAuth tlsClientAuth;
  private MTLSClientAuth selfSignedTlsClientAuth;
}
