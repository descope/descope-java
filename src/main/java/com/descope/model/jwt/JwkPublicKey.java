package com.descope.model.jwt;

import java.security.PublicKey;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** A public key bound to the alg of the JWK it was published in, so it only verifies tokens signed with that alg. */
@Getter
@AllArgsConstructor
public final class JwkPublicKey implements PublicKey {
  private static final long serialVersionUID = 1L;
  private final String alg;
  private final PublicKey key;

  @Override
  public String getAlgorithm() {
    return key.getAlgorithm();
  }

  @Override
  public String getFormat() {
    return key.getFormat();
  }

  @Override
  public byte[] getEncoded() {
    return key.getEncoded();
  }
}
