package com.descope.utils;

import io.jsonwebtoken.security.InvalidKeyException;
import io.jsonwebtoken.security.SecureDigestAlgorithm;
import io.jsonwebtoken.security.SecureRequest;
import io.jsonwebtoken.security.SignatureException;
import io.jsonwebtoken.security.VerifySecureDigestRequest;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

/** Verifies ML-DSA-44 (FIPS 204) JWS signatures, as specified for JOSE by RFC 9964, with BouncyCastle. */
public final class MlDsa44 implements SecureDigestAlgorithm<PrivateKey, PublicKey> {
  public static final String ALGORITHM = "ML-DSA-44";
  static final MlDsa44 INSTANCE = new MlDsa44();
  private static final int PUBLIC_KEY_BYTES = 1312;

  private MlDsa44() {
  }

  // Never registered globally, so the application's JCA provider list stays as it is. Created on first use.
  private static final class Bc {
    private static final Provider PROVIDER = new BouncyCastleProvider();
  }

  /** Returns the ML-DSA-44 public key for the raw key bytes of an AKP JWK's pub. */
  public static PublicKey publicKey(byte[] raw) throws GeneralSecurityException, IOException {
    if (raw.length != PUBLIC_KEY_BYTES) {
      throw new InvalidKeySpecException("An ML-DSA-44 public key is " + PUBLIC_KEY_BYTES + " bytes, got " + raw.length);
    }
    byte[] spki = new SubjectPublicKeyInfo(new AlgorithmIdentifier(NISTObjectIdentifiers.id_ml_dsa_44), raw)
        .getEncoded();
    return KeyFactory.getInstance(ALGORITHM, Bc.PROVIDER).generatePublic(new X509EncodedKeySpec(spki));
  }

  public static boolean isMlDsa44Key(Key key) {
    return key != null && ALGORITHM.equals(key.getAlgorithm());
  }

  @Override
  public String getId() {
    return ALGORITHM;
  }

  @Override
  public byte[] digest(SecureRequest<InputStream, PrivateKey> request) {
    throw new UnsupportedOperationException("ML-DSA-44 signing is not supported");
  }

  @Override
  public boolean verify(VerifySecureDigestRequest<PublicKey> request) {
    PublicKey key = request.getKey();
    if (!isMlDsa44Key(key)) {
      throw new InvalidKeyException("ML-DSA-44 signatures can only be verified with an ML-DSA-44 public key");
    }
    try {
      Signature verifier = Signature.getInstance(ALGORITHM, Bc.PROVIDER);
      verifier.initVerify(key);
      InputStream in = request.getPayload();
      byte[] buf = new byte[4096];
      for (int n = in.read(buf); n != -1; n = in.read(buf)) {
        verifier.update(buf, 0, n);
      }
      return verifier.verify(request.getDigest());
    } catch (GeneralSecurityException | IOException e) {
      throw new SignatureException("Unable to verify the ML-DSA-44 signature", e);
    }
  }
}
