package com.descope.sdk.auth.impl;

import static com.descope.literals.Routes.AuthEndPoints.GET_KEYS_LINK;
import static com.descope.literals.Routes.AuthEndPoints.GET_KEYS_V3_LINK;
import static com.descope.utils.UriUtils.addPath;

import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.jwt.JwkPublicKey;
import com.descope.model.jwt.SigningKey;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.utils.AuthUtils;
import com.descope.utils.MlDsa44;
import com.descope.utils.UriUtils;
import io.jsonwebtoken.security.Jwks;
import java.math.BigInteger;
import java.security.Key;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

@Slf4j
@UtilityClass
public class KeyProvider {

  public static Map<String, Key> getKeys(String projectId, String url, Client client) {
    ApiProxy apiProxy = ApiProxyBuilder.buildProxy(() -> AuthUtils.getBearerHeader(projectId), client);
    SigningKeysResponse signingKeys = null;
    try {
      signingKeys = apiProxy.get(addPath(UriUtils.getUri(url, GET_KEYS_V3_LINK), projectId), SigningKeysResponse.class);
    } catch (ServerCommonException e) {
      if (!servesNoKeySet(e.getStatusCode())) {
        throw e;
      }
    }
    if (signingKeys == null || signingKeys.getKeys() == null) {
      log.debug("Keys not served on v3, falling back to v2");
      signingKeys = apiProxy.get(addPath(UriUtils.getUri(url, GET_KEYS_LINK), projectId), SigningKeysResponse.class);
    }

    if (signingKeys == null || signingKeys.getKeys() == null || signingKeys.getKeys().size() < 1) {
      throw ServerCommonException.invalidSigningKey("No keys were found in the response");
    }
    Map<String, Key> keys = new HashMap<>();
    for (SigningKey sk : signingKeys.getKeys()) {
      try {
        keys.put(sk.getKid(), getSigningKey(sk));
      } catch (Exception e) {
        log.warn("Skipping unusable signing key: kid={} kty={} crv={} error={}",
            sk.getKid(), sk.getKty(), sk.getCrv(), e.getMessage());
      } catch (LinkageError e) {
        log.warn("Skipping signing key: kid={} kty={}: ML-DSA keys need BouncyCastle 1.79 or later, error={}",
            sk.getKid(), sk.getKty(), e.toString());
      }
    }
    if (keys.isEmpty()) {
      throw ServerCommonException.invalidSigningKey("No usable keys were found in the response");
    }
    return keys;
  }

  // A 404, or a 2xx body that isn't a key set (such as an HTML page from an edge without the v3 route).
  private static boolean servesNoKeySet(int statusCode) {
    return statusCode == 404 || statusCode >= 200 && statusCode <= 299;
  }

  /** Returns the public key of the JWK, bound to the JWK's alg when it has one. */
  public static Key getSigningKey(SigningKey signingKey) {
    PublicKey key = getPublicKey(signingKey);
    return StringUtils.isBlank(signingKey.getAlg()) ? key : new JwkPublicKey(signingKey.getAlg(), key);
  }

  @SneakyThrows
  // https://mojoauth.com/blog/jwt-validation-with-jwks-java/
  public static PublicKey getPublicKey(SigningKey signingKey) {
    if ("EC".equals(signingKey.getKty())) {
      return getEcPublicKey(signingKey);
    }
    if ("AKP".equals(signingKey.getKty())) {
      if (!MlDsa44.ALGORITHM.equals(signingKey.getAlg())) {
        throw new IllegalArgumentException("Unsupported AKP key algorithm: " + signingKey.getAlg());
      }
      return MlDsa44.publicKey(Base64.getUrlDecoder().decode(signingKey.getPub()));
    }
    if (!"RSA".equals(signingKey.getKty())) {
      throw new IllegalArgumentException("Unsupported key type: " + signingKey.getKty());
    }
    byte[] exponentB = Base64.getUrlDecoder().decode(signingKey.getE());
    byte[] modulusB = Base64.getUrlDecoder().decode(signingKey.getN());
    BigInteger bigExponent = new BigInteger(1, exponentB);
    BigInteger bigModulus = new BigInteger(1, modulusB);

    return KeyFactory.getInstance(signingKey.getKty())
        .generatePublic(new RSAPublicKeySpec(bigModulus, bigExponent));
  }

  private static PublicKey getEcPublicKey(SigningKey signingKey) {
    Map<String, String> jwk = new HashMap<>();
    jwk.put("kty", signingKey.getKty());
    jwk.put("crv", signingKey.getCrv());
    jwk.put("x", signingKey.getX());
    jwk.put("y", signingKey.getY());
    return (PublicKey) Jwks.builder().add(jwk).build().toKey();
  }
}
