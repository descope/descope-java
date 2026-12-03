package com.descope.sdk.auth.impl;

import static com.descope.literals.Routes.AuthEndPoints.GET_KEYS_LINK;
import static com.descope.utils.UriUtils.addPath;

import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.jwt.SigningKey;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.utils.AuthUtils;
import com.descope.utils.UriUtils;
import java.math.BigInteger;
import java.net.URI;
import java.security.AlgorithmParameters;
import java.security.Key;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UtilityClass
public class KeyProvider {

  public static Map<String, Key> getKeys(String projectId, String url, Client client) {
    ApiProxy apiProxy = ApiProxyBuilder.buildProxy(() -> AuthUtils.getBearerHeader(projectId), client);
    URI uri = addPath(UriUtils.getUri(url, GET_KEYS_LINK), projectId);
    SigningKeysResponse signingKeys = apiProxy.get(uri, SigningKeysResponse.class);

    if (signingKeys == null || signingKeys.getKeys() == null || signingKeys.getKeys().size() < 1) {
      throw ServerCommonException.invalidSigningKey("No keys were found in the response");
    }
    Map<String, Key> keys = new HashMap<>();
    for (SigningKey sk : signingKeys.getKeys()) {
      try {
        keys.put(sk.getKid(), getPublicKey(sk));
      } catch (Exception e) {
        log.warn("Skipping unusable signing key: kid={} kty={} crv={} error={}",
            sk.getKid(), sk.getKty(), sk.getCrv(), e.getMessage());
      }
    }
    if (keys.isEmpty()) {
      throw ServerCommonException.invalidSigningKey("No usable keys were found in the response");
    }
    return keys;
  }

  @SneakyThrows
  // https://mojoauth.com/blog/jwt-validation-with-jwks-java/
  public static PublicKey getPublicKey(SigningKey signingKey) {
    if ("EC".equals(signingKey.getKty())) {
      return getEcPublicKey(signingKey);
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

  @SneakyThrows
  private static PublicKey getEcPublicKey(SigningKey signingKey) {
    AlgorithmParameters parameters = AlgorithmParameters.getInstance("EC");
    parameters.init(new ECGenParameterSpec(getJcaCurveName(signingKey.getCrv())));
    ECPoint point = new ECPoint(
        new BigInteger(1, Base64.getUrlDecoder().decode(signingKey.getX())),
        new BigInteger(1, Base64.getUrlDecoder().decode(signingKey.getY())));
    return KeyFactory.getInstance("EC")
        .generatePublic(new ECPublicKeySpec(point, parameters.getParameterSpec(ECParameterSpec.class)));
  }

  private static String getJcaCurveName(String curve) {
    switch (String.valueOf(curve)) {
      case "P-256":
        return "secp256r1";
      case "P-384":
        return "secp384r1";
      case "P-521":
        return "secp521r1";
      default:
        throw new IllegalArgumentException("Unsupported curve: " + curve);
    }
  }
}
