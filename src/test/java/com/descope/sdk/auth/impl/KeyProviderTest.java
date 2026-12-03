package com.descope.sdk.auth.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.exception.ClientFunctionalException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.jwt.SigningKey;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import java.math.BigInteger;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class KeyProviderTest {
  private static KeyPair rsaPair;
  private static KeyPair p256Pair;
  private static KeyPair p384Pair;

  @BeforeAll
  static void generateKeys() throws Exception {
    KeyPairGenerator rsa = KeyPairGenerator.getInstance("RSA");
    rsa.initialize(2048);
    rsaPair = rsa.generateKeyPair();
    p256Pair = generateEcPair("secp256r1");
    p384Pair = generateEcPair("secp384r1");
  }

  private static KeyPair generateEcPair(String curveName) throws Exception {
    KeyPairGenerator ec = KeyPairGenerator.getInstance("EC");
    ec.initialize(new ECGenParameterSpec(curveName));
    return ec.generateKeyPair();
  }

  private static String encodeFixedLength(BigInteger value, int length) {
    byte[] raw = value.toByteArray();
    byte[] padded = new byte[length];
    int copied = Math.min(raw.length, length);
    System.arraycopy(raw, raw.length - copied, padded, length - copied, copied);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(padded);
  }

  private static String encodeMinimal(BigInteger value) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray());
  }

  private static SigningKey rsaJwk(String keyId) {
    RSAPublicKey publicKey = (RSAPublicKey) rsaPair.getPublic();
    return SigningKey.builder().kid(keyId).kty("RSA").alg("RS256")
        .n(encodeMinimal(publicKey.getModulus()))
        .e(encodeMinimal(publicKey.getPublicExponent()))
        .build();
  }

  private static SigningKey ecJwk(String keyId, KeyPair pair, String curve, int coordinateLength) {
    ECPublicKey publicKey = (ECPublicKey) pair.getPublic();
    return SigningKey.builder().kid(keyId).kty("EC").crv(curve)
        .x(encodeFixedLength(publicKey.getW().getAffineX(), coordinateLength))
        .y(encodeFixedLength(publicKey.getW().getAffineY(), coordinateLength))
        .build();
  }

  private static <T> T withJwks(Supplier<T> call, SigningKey... jwks) {
    ApiProxy proxy = mock(ApiProxy.class);
    when(proxy.get(any(), eq(SigningKeysResponse.class)))
        .thenReturn(new SigningKeysResponse(Arrays.asList(jwks)));
    try (MockedStatic<ApiProxyBuilder> builder = mockStatic(ApiProxyBuilder.class)) {
      builder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(proxy);
      return call.get();
    }
  }

  private static Map<String, Key> loadKeysFromJwks(SigningKey... jwks) {
    return withJwks(() -> KeyProvider.getKeys("P123", "https://api.descope.com", mock(Client.class)), jwks);
  }

  private static Jws<Claims> parseThroughSdk(String jwt, SigningKey... jwks) {
    Client client = Client.builder().projectId("P123").uri("https://api.descope.com").build();
    return withJwks(() -> JwtUtils.getClaimsJws(jwt, client), jwks);
  }

  private static String signedToken(String keyId, KeyPair signer) {
    return Jwts.builder().subject("user").header().keyId(keyId).and().signWith(signer.getPrivate()).compact();
  }

  @Test
  void rsaKeyValidatesPs256() {
    String jwt = Jwts.builder().subject("user").header().keyId("rsa").and()
        .signWith(rsaPair.getPrivate(), Jwts.SIG.PS256).compact();
    assertEquals("user", parseThroughSdk(jwt, rsaJwk("rsa")).getPayload().getSubject());
  }

  @Test
  void rsaAndEcKeysTogetherValidateRs256() {
    SigningKey[] jwks = {rsaJwk("rsa"), ecJwk("ec256", p256Pair, "P-256", 32)};
    assertEquals(2, loadKeysFromJwks(jwks).size());
    assertEquals("user", parseThroughSdk(signedToken("rsa", rsaPair), jwks).getPayload().getSubject());
  }

  @Test
  void ecKeysValidateEs256AndEs384() {
    SigningKey[] jwks = {ecJwk("ec256", p256Pair, "P-256", 32), ecJwk("ec384", p384Pair, "P-384", 48)};
    assertEquals("user", parseThroughSdk(signedToken("ec256", p256Pair), jwks).getPayload().getSubject());
    assertEquals("user", parseThroughSdk(signedToken("ec384", p384Pair), jwks).getPayload().getSubject());
  }

  @Test
  void unknownOrBrokenKeysAreSkippedAndRs256StillValidates() {
    SigningKey unknownType = SigningKey.builder().kid("okp").kty("OKP").crv("Ed25519").x("AAAA").build();
    SigningKey unknownCurve = SigningKey.builder().kid("broken").kty("EC").crv("P-999").build();
    Map<String, Key> keys = loadKeysFromJwks(unknownType, unknownCurve, rsaJwk("rsa"));
    assertEquals(1, keys.size());
    assertTrue(keys.containsKey("rsa"));
    assertEquals("user", parseThroughSdk(signedToken("rsa", rsaPair), unknownType, unknownCurve, rsaJwk("rsa"))
        .getPayload().getSubject());
  }

  @Test
  void ecKeyWithPointOffCurveIsSkippedAndRs256StillValidates() {
    SigningKey validP256 = ecJwk("offcurve", p256Pair, "P-256", 32);
    SigningKey offCurve = SigningKey.builder().kid("offcurve").kty("EC").crv("P-256")
        .x(validP256.getX()).y(validP256.getX()).build();
    Map<String, Key> keys = loadKeysFromJwks(offCurve, rsaJwk("rsa"));
    assertEquals(1, keys.size());
    assertTrue(keys.containsKey("rsa"));
    String offCurveToken = signedToken("offcurve", p256Pair);
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(offCurveToken, offCurve, rsaJwk("rsa")));
    assertEquals("user", parseThroughSdk(signedToken("rsa", rsaPair), offCurve, rsaJwk("rsa"))
        .getPayload().getSubject());
  }

  @Test
  void jwksWithOnlyUnparseableKeysThrows() {
    SigningKey unknownType = SigningKey.builder().kid("okp").kty("OKP").build();
    SigningKey unknownCurve = SigningKey.builder().kid("broken").kty("EC").crv("P-999").build();
    assertThrows(ServerCommonException.class, () -> loadKeysFromJwks(unknownType, unknownCurve));
    String jwt = signedToken("okp", rsaPair);
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(jwt, unknownType, unknownCurve));
  }

  @Test
  void es256SessionTokenValidatesThroughSdk() {
    Jws<Claims> claims = parseThroughSdk(signedToken("ec256", p256Pair),
        rsaJwk("rsa"), ecJwk("ec256", p256Pair, "P-256", 32));
    assertEquals("ES256", claims.getHeader().getAlgorithm());
    assertEquals("user", claims.getPayload().getSubject());
  }

  @Test
  void es256TokenWithKidOfRsaKeyIsRejectedThroughSdk() {
    String jwt = signedToken("rsa", p256Pair);
    assertThrows(ClientFunctionalException.class,
        () -> parseThroughSdk(jwt, rsaJwk("rsa"), ecJwk("ec256", p256Pair, "P-256", 32)));
  }

  @Test
  void es384TokenWithKidOfP256KeyIsRejectedThroughSdk() {
    String jwt = signedToken("ec256", p384Pair);
    assertThrows(ClientFunctionalException.class,
        () -> parseThroughSdk(jwt, ecJwk("ec256", p256Pair, "P-256", 32), ecJwk("ec384", p384Pair, "P-384", 48)));
  }
}
