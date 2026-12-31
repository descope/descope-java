# Changelog

## [1.15.0](https://github.com/descope/descope-java/compare/java-sdk-1.14.0...java-sdk-1.15.0) (2026-12-31)


### Features

* **agentic:** expose consented resource IDs on agentic identities ([#615](https://github.com/descope/descope-java/issues/615)) ([ea11a2a](https://github.com/descope/descope-java/commit/ea11a2a9b1c5484a40e56e2eb9e39b5032cd36e1))
* **auth:** add myTenants and new user details and history fields ([#620](https://github.com/descope/descope-java/issues/620)) ([910ee51](https://github.com/descope/descope-java/commit/910ee513dc38f64407e4e766ff0bb0229443b38c))
* **auth:** add provider, template and login options to magic link ([#618](https://github.com/descope/descope-java/issues/618)) ([5acb16c](https://github.com/descope/descope-java/commit/5acb16cde484dc97206b2b5ebbc71c18199f9888))
* **auth:** support all enchanted link request options ([#616](https://github.com/descope/descope-java/issues/616)) ([9626f62](https://github.com/descope/descope-java/commit/9626f6265b22b00839a4a970dd0d222a4057ac2a))
* **auth:** support selected tenant and resource in access key exchange ([#614](https://github.com/descope/descope-java/issues/614)) ([99bdbc8](https://github.com/descope/descope-java/commit/99bdbc8e44b858880f7fb5a75bf49ddc04894f41))
* **mgmt:** add lastUsedTime to access keys ([#624](https://github.com/descope/descope-java/issues/624)) ([52ed36f](https://github.com/descope/descope-java/commit/52ed36f2d7f8a8e53e7bfe69afaed7a0ccb1dbce))
* **mgmt:** support more options in JWT sign-in, sign-up and anonymous ([#617](https://github.com/descope/descope-java/issues/617)) ([bd73d4d](https://github.com/descope/descope-java/commit/bd73d4d20fd1fae4294ce47653e3f6017103f98e))


### Bug Fixes

* **deps:** update dependency org.apache.httpcomponents.client5:httpclient5 to v5.6.6 ([#623](https://github.com/descope/descope-java/issues/623)) ([c7125aa](https://github.com/descope/descope-java/commit/c7125aa63bf1d6f67ae926062e7210553aac8755))

## [1.14.0](https://github.com/descope/descope-java/compare/java-sdk-1.13.0...java-sdk-1.14.0) (2026-12-22)


### Features

* expose user's per-tenant status in user tenant associations ([#612](https://github.com/descope/descope-java/issues/612)) ([cee81de](https://github.com/descope/descope-java/commit/cee81de9b80d0c8e0556af9096c1151f2c0c63d3))


### Bug Fixes

* **auth:** stop sending crossDevice on magic link and enchanted link update requests ([#611](https://github.com/descope/descope-java/issues/611)) ([20be064](https://github.com/descope/descope-java/commit/20be064081bcd4c07cea722683f0ef5d62debfcc))

## [1.13.0](https://github.com/descope/descope-java/compare/java-sdk-1.12.0...java-sdk-1.13.0) (2026-12-16)


### Features

* **auth:** add OAuth prompt options and OAuth user update ([#609](https://github.com/descope/descope-java/issues/609)) ([528d64f](https://github.com/descope/descope-java/commit/528d64f6d55287acff4b94555f11ba5c27999282))
* **license:** send x-descope-fga-license header on FGA requests ([#605](https://github.com/descope/descope-java/issues/605)) ([c76259d](https://github.com/descope/descope-java/commit/c76259ddb42d41339581b404f870338d129ccb10))

## [1.12.0](https://github.com/descope/descope-java/compare/java-sdk-1.11.0...java-sdk-1.12.0) (2026-12-05)


### Features

* **auth:** verify ML-DSA-44 session tokens ([#598](https://github.com/descope/descope-java/issues/598)) ([8a899dd](https://github.com/descope/descope-java/commit/8a899dd6d2df6045ad7ee8386643610be0eb8f27))

## [1.11.0](https://github.com/descope/descope-java/compare/java-sdk-1.10.0...java-sdk-1.11.0) (2026-12-04)


### Features

* **auth:** add NOTP (WhatsApp) authentication ([#497](https://github.com/descope/descope-java/issues/497)) ([2c43436](https://github.com/descope/descope-java/commit/2c43436043591f269144d95a2cc3eec03cdefb62))
* **auth:** add recovery codes generation ([#508](https://github.com/descope/descope-java/issues/508)) ([b02dbf0](https://github.com/descope/descope-java/commit/b02dbf05cac2f386204412a91a48e86693d1739d))
* **auth:** return the access key ID from access key exchange ([#479](https://github.com/descope/descope-java/issues/479)) ([3282d94](https://github.com/descope/descope-java/commit/3282d94b9a9f0df5158bf8eff41aa911872e2626))
* **auth:** support SSO logout options in logoutAll ([#490](https://github.com/descope/descope-java/issues/490)) ([67ac0f4](https://github.com/descope/descope-java/commit/67ac0f4df4f5589d476ed0478f159fd46eeb76db))
* **auth:** support SSO logout options on logout ([#488](https://github.com/descope/descope-java/issues/488)) ([c2ad568](https://github.com/descope/descope-java/commit/c2ad56849081645929191d03e94eb94970f0f45f))
* **auth:** support starting email verification ([#482](https://github.com/descope/descope-java/issues/482)) ([c96bd7f](https://github.com/descope/descope-java/commit/c96bd7f1241ed57bf6443a47e166fb439c0c3255))
* **mgmt:** add access key search filters and custom attributes ([#590](https://github.com/descope/descope-java/issues/590)) ([e1f13df](https://github.com/descope/descope-java/commit/e1f13df94e18e496e290362a9911ebb78ad0ab6b))
* **mgmt:** add agentic identities and governance management ([#549](https://github.com/descope/descope-java/issues/549)) ([63cff55](https://github.com/descope/descope-java/commit/63cff55d0def5824ca83c9e102ea1c08ff2a138d))
* **mgmt:** add analytics search ([#550](https://github.com/descope/descope-java/issues/550)) ([cd7f8e8](https://github.com/descope/descope-java/commit/cd7f8e80fcace0cb1d5b2ba74b394ecb0cae3803))
* **mgmt:** add auth access rules and settings management ([#581](https://github.com/descope/descope-java/issues/581)) ([5875850](https://github.com/descope/descope-java/commit/5875850e115cc019b00faaca01cee879f8d405dd))
* **mgmt:** add authz resource relations deletion and FGA query options ([#582](https://github.com/descope/descope-java/issues/582)) ([21c3b70](https://github.com/descope/descope-java/commit/21c3b70ebe6929b9aaee85a0e2bb87f63449042d))
* **mgmt:** add dynamic registration template management ([#555](https://github.com/descope/descope-java/issues/555)) ([37c9646](https://github.com/descope/descope-java/commit/37c96467a28c9f71ae0e0d7a8f97e2618f32bc3c))
* **mgmt:** add engine management ([#496](https://github.com/descope/descope-java/issues/496)) ([66a9655](https://github.com/descope/descope-java/commit/66a9655b74c25bdd743676eea80af8f654c547dc))
* **mgmt:** add EngineService to load all project engines ([#498](https://github.com/descope/descope-java/issues/498)) ([7912e91](https://github.com/descope/descope-java/commit/7912e919253a7bc8297136b0dd44924032f649a6))
* **mgmt:** add family management service ([#502](https://github.com/descope/descope-java/issues/502)) ([6c17f2b](https://github.com/descope/descope-java/commit/6c17f2b0ae29468abc025e1803281e3a401bc0a5))
* **mgmt:** add loadUsers to load users by IDs ([#588](https://github.com/descope/descope-java/issues/588)) ([5e61d47](https://github.com/descope/descope-java/commit/5e61d47a1d82d337fb2d26f430b7e9ef0a5cf6a1))
* **mgmt:** add outbound app update, load and token/SCIM delete ([#584](https://github.com/descope/descope-java/issues/584)) ([1597d2b](https://github.com/descope/descope-java/commit/1597d2b37cadd95c5b39dbb1e149788efa50d223))
* **mgmt:** add project secret management ([#491](https://github.com/descope/descope-java/issues/491)) ([342f7d4](https://github.com/descope/descope-java/commit/342f7d44a0cac36ee1b884a714dcf12dc8ecb8f9))
* **mgmt:** add SCIM access key management ([#556](https://github.com/descope/descope-java/issues/556)) ([1f7f3cb](https://github.com/descope/descope-java/commit/1f7f3cb533ce3cdba7d7b22bf491195790d817ec))
* **mgmt:** add scope claim mapping management ([#557](https://github.com/descope/descope-java/issues/557)) ([385278d](https://github.com/descope/descope-java/commit/385278deb736c6cd2e0a86f2dfde49b0071b0759))
* **mgmt:** add session classification management ([#558](https://github.com/descope/descope-java/issues/558)) ([a7cb860](https://github.com/descope/descope-java/commit/a7cb8606670011521e5aa3a72a005ff43aca0b06))
* **mgmt:** add tenant batch, patch and cascade delete operations ([#504](https://github.com/descope/descope-java/issues/504)) ([a1bd89b](https://github.com/descope/descope-java/commit/a1bd89bbcc23763c7f770e5cf036a11004ce3c44))
* **mgmt:** add v2 audit webhook set ([#561](https://github.com/descope/descope-java/issues/561)) ([db4efc5](https://github.com/descope/descope-java/commit/db4efc5181908e385ee833de02c8c906818e416e))
* **mgmt:** add v2 flow export and import ([#562](https://github.com/descope/descope-java/issues/562)) ([a490c80](https://github.com/descope/descope-java/commit/a490c807dd2945a7c7e68dd8fdb8a099204cc5c2))
* **mgmt:** export and import project theme via v2 routes ([#530](https://github.com/descope/descope-java/issues/530)) ([4a31948](https://github.com/descope/descope-java/commit/4a31948923d6f1dee7537914a6fc834b364ac595))
* **mgmt:** filter group loads by SSO configuration ([#512](https://github.com/descope/descope-java/issues/512)) ([756e878](https://github.com/descope/descope-java/commit/756e878bcaed7fa2e0f5b3930f4dc5246ef02377))
* **mgmt:** manage tenant themes ([#510](https://github.com/descope/descope-java/issues/510)) ([788e5aa](https://github.com/descope/descope-java/commit/788e5aa27dc1a7ccb95c47e70e003307aeddf609))
* **mgmt:** return permission id from loadAll ([#585](https://github.com/descope/descope-java/issues/585)) ([2b173da](https://github.com/descope/descope-java/commit/2b173da6bd6879c24c5d81ace07fd396c36fa24a))
* **mgmt:** run management flows and filter listed flows by ID ([#509](https://github.com/descope/descope-java/issues/509)) ([25ff8ee](https://github.com/descope/descope-java/commit/25ff8ee03e6f2ee856c0b8745f111a0e4554e07b))
* **mgmt:** send userTenantsList on user patch, keep userTenants as an alias ([#592](https://github.com/descope/descope-java/issues/592)) ([c0652d2](https://github.com/descope/descope-java/commit/c0652d27f10d052b3972b2052b97a4db080d34ed))
* **mgmt:** support default/private roles and extended role search ([#483](https://github.com/descope/descope-java/issues/483)) ([9ea43f1](https://github.com/descope/descope-java/commit/9ea43f19702534629f521a4d113c6eb153bf9eb4))
* **mgmt:** support refresh duration and cookie name on impersonation ([#515](https://github.com/descope/descope-java/issues/515)) ([c23215e](https://github.com/descope/descope-java/commit/c23215ecb6d138b9a673f077cf1f4f4957a1e8ef))
* **mgmt:** support refresh duration when stopping impersonation ([#503](https://github.com/descope/descope-java/issues/503)) ([f4b9333](https://github.com/descope/descope-java/commit/f4b933399fc260d72707d0893d340926b870f07c))
* **mgmt:** support temporary lock and strength rules in password settings ([#529](https://github.com/descope/descope-java/issues/529)) ([0e1ba93](https://github.com/descope/descope-java/commit/0e1ba93561fe8987f3e1c31bffbe54b715529128))


### Bug Fixes

* **auth:** accept only session tokens in validateSessionWithToken ([#567](https://github.com/descope/descope-java/issues/567)) ([761fbc0](https://github.com/descope/descope-java/commit/761fbc076ec8a6d8570f21e66c8b8116aa0c300b))
* **auth:** support EC signing keys in JWKS ([#593](https://github.com/descope/descope-java/issues/593)) ([232d4e2](https://github.com/descope/descope-java/commit/232d4e2b6f2533112c2f07ae74d06aa50b1b9f50))
* **deps:** update dependency org.bouncycastle:bcprov-jdk18on to v1.87 ([#568](https://github.com/descope/descope-java/issues/568)) ([6dd838e](https://github.com/descope/descope-java/commit/6dd838ef77a7969b80380e08eaafd57983233197))
* **mgmt:** drop internal skipRender from importFlowV2 ([#566](https://github.com/descope/descope-java/issues/566)) ([2d9d12b](https://github.com/descope/descope-java/commit/2d9d12b76abf1a60da90897b3b296b21723b110f))
* **security:** add jwt algorithm whitelist and http timeout ([#299](https://github.com/descope/descope-java/issues/299)) ([1db6f83](https://github.com/descope/descope-java/commit/1db6f83eebc11e53ab46db78f6611b4dd6dd3c2e))

## [1.10.0](https://github.com/descope/descope-java/compare/java-sdk-1.9.0...java-sdk-1.10.0) (2026-11-30)


### Features

* **mgmt:** add descoper management ([#546](https://github.com/descope/descope-java/issues/546)) ([e39ab8d](https://github.com/descope/descope-java/commit/e39ab8d1ceb14533de54757e7e913c53fa8b7eaf))

## [1.9.0](https://github.com/descope/descope-java/compare/java-sdk-1.8.0...java-sdk-1.9.0) (2026-11-30)


### Features

* **mgmt:** add outbound app templates, token uploads and SCIM config ([#527](https://github.com/descope/descope-java/issues/527)) ([3ea1005](https://github.com/descope/descope-java/commit/3ea1005a1e2614b98441579d2fe39fa906519038))

## [1.8.0](https://github.com/descope/descope-java/compare/java-sdk-1.7.0...java-sdk-1.8.0) (2026-11-30)


### Features

* **mgmt:** support accepted audiences in SAML SSO settings ([#476](https://github.com/descope/descope-java/issues/476)) ([619da7a](https://github.com/descope/descope-java/commit/619da7ae4d7f074f51135f08b2b37c709a7b4692))


### Bug Fixes

* **deps:** update dependency com.fasterxml.jackson.core:jackson-databind to v2.23.0 ([#541](https://github.com/descope/descope-java/issues/541)) ([67a3b86](https://github.com/descope/descope-java/commit/67a3b860416f5261b96f072090bf069cfaa8ada9))
* **deps:** update dependency org.apache.commons:commons-lang3 to v3.22.0 ([#543](https://github.com/descope/descope-java/issues/543)) ([35b45bb](https://github.com/descope/descope-java/commit/35b45bba71aef5a270ac939f1752791693e96a52))
* **proxy:** accept empty Void bodies, add PUT, parse outbound token instants ([#536](https://github.com/descope/descope-java/issues/536)) ([3ad2e23](https://github.com/descope/descope-java/commit/3ad2e239001c0f763b2364f1d382d486ae8ed0f8))

## [1.7.0](https://github.com/descope/descope-java/compare/java-sdk-1.6.2...java-sdk-1.7.0) (2026-11-22)


### Features

* **mgmt:** log out sessions by creation time ([#405](https://github.com/descope/descope-java/issues/405)) ([c54364b](https://github.com/descope/descope-java/commit/c54364b3ce482e5aa6cadaf22305c9f37d1ef31e))


### Bug Fixes

* **auth:** send the refresh JWT on OAuth step-up and MFA start ([#471](https://github.com/descope/descope-java/issues/471)) ([a327b16](https://github.com/descope/descope-java/commit/a327b1608b1e56f58a401b7c4fd62a527503a391))
* read TOTP, SAML and OAuth into UserResponse ([#470](https://github.com/descope/descope-java/issues/470)) ([179c6e2](https://github.com/descope/descope-java/commit/179c6e22cf9a522fe25c75ac9d56b4750d146b61))
* return authentication-only SSO exchange results instead of throwing ([#473](https://github.com/descope/descope-java/issues/473)) ([825481e](https://github.com/descope/descope-java/commit/825481ee16e7b765fdf74a592a4b85cf0b80304e))
* return Group objects from GroupService load methods ([#474](https://github.com/descope/descope-java/issues/474)) ([620d1fe](https://github.com/descope/descope-java/commit/620d1fec8cad44f3e4d6f736fc69144efd90696b))
* send only the access key when exchanging it with an auth management key set ([#469](https://github.com/descope/descope-java/issues/469)) ([aa9b3aa](https://github.com/descope/descope-java/commit/aa9b3aa07e9e8b479a4d972c43931dd86dadcdbc))
* send password reset redirect URL as redirectUrl ([#472](https://github.com/descope/descope-java/issues/472)) ([0d7467b](https://github.com/descope/descope-java/commit/0d7467bc3c0d1afc6f210f4c4768da5dd2b65a06))


### Documentation

* note why custom attributes total stays int ([#475](https://github.com/descope/descope-java/issues/475)) ([d7f11ee](https://github.com/descope/descope-java/commit/d7f11ee776adb2fff857f9c199033b42bf76c69f))

## [1.6.2](https://github.com/descope/descope-java/compare/java-sdk-1.6.1...java-sdk-1.6.2) (2026-11-09)


### Bug Fixes

* **auth:** refresh cached signing keys and rate limit unknown kid refetch ([#406](https://github.com/descope/descope-java/issues/406)) ([e4f2364](https://github.com/descope/descope-java/commit/e4f2364fd03448f37e822a7d40bc8010b3818e1e))


### Documentation

* add CLAUDE.md and make unit tests independent of test order ([#386](https://github.com/descope/descope-java/issues/386)) ([d6c6d2c](https://github.com/descope/descope-java/commit/d6c6d2c10ecc867fd675601fefc38631ffaee242))

## [1.6.1](https://github.com/descope/descope-java/compare/java-sdk-1.6.0...java-sdk-1.6.1) (2026-10-23)


### Bug Fixes

* **deps:** update dependency org.apache.httpcomponents.client5:httpclient5 to v5.6.5 ([#391](https://github.com/descope/descope-java/issues/391)) ([3668d0d](https://github.com/descope/descope-java/commit/3668d0de8a6effe7b3111eecafe1ffb368b75455))
* **deps:** update dependency org.bouncycastle:bcprov-jdk18on to v1.86 ([#369](https://github.com/descope/descope-java/issues/369)) ([ee341bd](https://github.com/descope/descope-java/commit/ee341bd1b73fd4105b64e53fcf9db1a08960fa8d))
* **deps:** update dependency org.projectlombok:lombok to v1.18.48 ([#376](https://github.com/descope/descope-java/issues/376)) ([6dd95a1](https://github.com/descope/descope-java/commit/6dd95a1c5db5687162e70f09a73fac9548d23a98))
* **deps:** update jackson monorepo to v2.22.4 ([#392](https://github.com/descope/descope-java/issues/392)) ([1ab4223](https://github.com/descope/descope-java/commit/1ab4223b6e9f0624684a65e5ec636eff5eb48347))

## [1.6.0](https://github.com/descope/descope-java/compare/java-sdk-1.5.0...java-sdk-1.6.0) (2026-10-22)


### Features

* **auth:** support enchanted link over SMS ([#370](https://github.com/descope/descope-java/issues/370)) ([ad62eea](https://github.com/descope/descope-java/commit/ad62eea957ddd4529f1e3e4625121fe786478fd9))
* **auth:** support forceAuthn on SSO start ([#387](https://github.com/descope/descope-java/issues/387)) ([c61a25c](https://github.com/descope/descope-java/commit/c61a25c9bd507ee6ca9c512790bce72d0c99d2ca))
* **auth:** support SSO connection and login hint on start ([#380](https://github.com/descope/descope-java/issues/380)) ([10f6cc6](https://github.com/descope/descope-java/commit/10f6cc6c9ebef79fa9921f010a29be7050542724))
* **exception:** add typed UserConflictException and conflict error codes ([#374](https://github.com/descope/descope-java/issues/374)) ([021df4a](https://github.com/descope/descope-java/commit/021df4a51bca7f88bdc9b9a737f4093371b6d7f4))
* support lock reason in user search ([#383](https://github.com/descope/descope-java/issues/383)) ([83e2526](https://github.com/descope/descope-java/commit/83e25263ffaa5473d420cb03a7129c881e5120bd))


### Bug Fixes

* **deps:** update dependency com.fasterxml.jackson.core:jackson-databind to v2.22.3 [security] ([#382](https://github.com/descope/descope-java/issues/382)) ([0b3bea9](https://github.com/descope/descope-java/commit/0b3bea91f2ff7e4ddd842800ca00099f498308bf))
* **deps:** update dependency org.apache.commons:commons-lang3 to v3.21.0 ([#385](https://github.com/descope/descope-java/issues/385)) ([0542358](https://github.com/descope/descope-java/commit/054235895e004a945facef75124ecd95c3a4829f))
* **deps:** update dependency org.slf4j:slf4j-api to v2.0.19 ([#379](https://github.com/descope/descope-java/issues/379)) ([3ebea8c](https://github.com/descope/descope-java/commit/3ebea8c0500cb4c4e467c6cad5b198327541200b))
* **deps:** update jackson monorepo to v2.22.2 ([#371](https://github.com/descope/descope-java/issues/371)) ([385415c](https://github.com/descope/descope-java/commit/385415ce5ea69cb87f3cb85496482087f6d2f8fb))

## [1.5.0](https://github.com/descope/descope-java/compare/java-sdk-1.4.0...java-sdk-1.5.0) (2026-09-01)


### Features

* **mgmt:** add failOnConflict parameter to updateEmail/updatePhone ([#360](https://github.com/descope/descope-java/issues/360)) ([65e4209](https://github.com/descope/descope-java/commit/65e4209d5e1e3af2c0973808596eaf286c096893))
* **mgmt:** send rate limit tier in license header ([#366](https://github.com/descope/descope-java/issues/366)) ([98e8b95](https://github.com/descope/descope-java/commit/98e8b95ad8096c3f0c631715cabe90177889d722))


### Bug Fixes

* **deps:** update dependency org.apache.commons:commons-collections4 to v4.6.0 ([#367](https://github.com/descope/descope-java/issues/367)) ([b50dc86](https://github.com/descope/descope-java/commit/b50dc86f22ea22b5bb38d9351130fcdf28632af3))
* **deps:** update dependency org.apache.httpcomponents.client5:httpclient5 to v5.6.3 [security] ([#359](https://github.com/descope/descope-java/issues/359)) ([5cac5d2](https://github.com/descope/descope-java/commit/5cac5d2026047597effc983584013d12071bb538))
* **deps:** update dependency org.apache.httpcomponents.client5:httpclient5 to v5.6.4 ([#368](https://github.com/descope/descope-java/issues/368)) ([612bf9f](https://github.com/descope/descope-java/commit/612bf9fb850e6c3502b8c076a3bc9bc05903d8d5))

## [1.4.0](https://github.com/descope/descope-java/compare/java-sdk-1.3.0...java-sdk-1.4.0) (2026-08-11)


### Features

* **auth:** support an auth management key for disabled auth methods ([#357](https://github.com/descope/descope-java/issues/357)) ([f167b61](https://github.com/descope/descope-java/commit/f167b61d226fae1f029d39f7891dea7f6ac952ac))

## [1.3.0](https://github.com/descope/descope-java/compare/java-sdk-1.2.0...java-sdk-1.3.0) (2026-08-10)


### Features

* **fga:** add dryRunSchema ([#347](https://github.com/descope/descope-java/issues/347)) ([16bd82b](https://github.com/descope/descope-java/commit/16bd82be56bad19cdceb16fa6730b3a835f5d0c3))
* **fga:** support ABAC context in check, whoCanAccess and whatCanTargetAccess ([#348](https://github.com/descope/descope-java/issues/348)) ([045fc17](https://github.com/descope/descope-java/commit/045fc175ddf96082c733d0b240d9c661574b51f3))
* **fga:** support routing FGA calls to an FGA cache instance ([#349](https://github.com/descope/descope-java/issues/349)) ([bf53f38](https://github.com/descope/descope-java/commit/bf53f382097755d272142aace80907d5db96cfa2))
* **mgmt:** add java sdk parity methods and models to match go sdk ([#339](https://github.com/descope/descope-java/issues/339)) ([50bec48](https://github.com/descope/descope-java/commit/50bec48d0a2f2a634dd7cd27eb98983a3ce54c64))


### Bug Fixes

* **deps:** update dependency com.fasterxml.jackson.core:jackson-databind to v2.22.1 [security] ([#342](https://github.com/descope/descope-java/issues/342)) ([a6b7a12](https://github.com/descope/descope-java/commit/a6b7a124ef6ff4236575b157c1a504558e13eac3))
* **deps:** update dependency org.apache.httpcomponents.client5:httpclient5 to v5.6.2 ([#343](https://github.com/descope/descope-java/issues/343)) ([9c21308](https://github.com/descope/descope-java/commit/9c2130871708d198a1f649edeff8aa04abf07819))
* **deps:** update dependency org.bouncycastle:bcprov-jdk18on to v1.85 ([#355](https://github.com/descope/descope-java/issues/355)) ([80cd606](https://github.com/descope/descope-java/commit/80cd6061f9d87a909bfd392da4e33a2f21a25df7))

## [1.2.0](https://github.com/descope/descope-java/compare/java-sdk-1.1.0...java-sdk-1.2.0) (2026-06-22)


### Features

* add ssoId support to loadSettings and add loadAllSettings for multi-SSO tenants ([#333](https://github.com/descope/descope-java/issues/333)) ([cdd8db2](https://github.com/descope/descope-java/commit/cdd8db2e1c4ba5a8c1e52fda1a65268bf7494609))
* **http:** also retry on transient status code 520 ([#337](https://github.com/descope/descope-java/issues/337)) ([57a26b0](https://github.com/descope/descope-java/commit/57a26b02f67a8be592bfe9c49a157d87a6098ad2))


### Bug Fixes

* **deps:** update dependency com.fasterxml.jackson.core:jackson-databind to v2.21.3 ([#329](https://github.com/descope/descope-java/issues/329)) ([993b971](https://github.com/descope/descope-java/commit/993b97148eab7ecd215d6db2781880b739719257))
* **deps:** update dependency commons-io:commons-io to v2.22.0 ([#326](https://github.com/descope/descope-java/issues/326)) ([f890791](https://github.com/descope/descope-java/commit/f8907912532dd2f3fa2976f5f3a856d26bdbc84a))
* **deps:** update dependency org.apache.httpcomponents.client5:httpclient5 to v5.6.1 [security] ([#323](https://github.com/descope/descope-java/issues/323)) ([3e2bd77](https://github.com/descope/descope-java/commit/3e2bd77df8a2ad727cabc36c97ab23c908b808c5))
* **deps:** update dependency org.projectlombok:lombok to v1.18.46 ([#327](https://github.com/descope/descope-java/issues/327)) ([23821a5](https://github.com/descope/descope-java/commit/23821a5b89cec12964084db280243c532eaa306d))
* **deps:** update dependency org.slf4j:slf4j-api to v2.0.18 ([#332](https://github.com/descope/descope-java/issues/332)) ([4905839](https://github.com/descope/descope-java/commit/4905839fd69e61f872b0bdf2f21cd0d5c73bf0fa))
* **deps:** update jackson monorepo to v2.21.4 ([#335](https://github.com/descope/descope-java/issues/335)) ([21fb6a5](https://github.com/descope/descope-java/commit/21fb6a50547185ffb7c95a18193233f2461e82ec))
* **deps:** update jackson monorepo to v2.22.0 ([#336](https://github.com/descope/descope-java/issues/336)) ([a3ab40d](https://github.com/descope/descope-java/commit/a3ab40d0161a9f90657fdec9e1caf063ca7e5f21))

## [1.1.0](https://github.com/descope/descope-java/compare/java-sdk-1.0.65...java-sdk-1.1.0) (2026-04-21)


### Features

* add IDPResponse to AuthenticationInfo for SSO exchange ([#321](https://github.com/descope/descope-java/issues/321)) ([9716b64](https://github.com/descope/descope-java/commit/9716b640151418a427272f159cb36419afb35e0a))

## [1.0.65](https://github.com/descope/descope-java/compare/java-sdk-1.0.64...java-sdk-1.0.65) (2026-04-20)


### Bug Fixes

* **deps:** update dependency org.bouncycastle:bcprov-jdk18on to v1.84 [security] ([#317](https://github.com/descope/descope-java/issues/317)) ([87bee0c](https://github.com/descope/descope-java/commit/87bee0c7d7bc06e833b750c4571f74400ebbe6c4))

## [1.0.64](https://github.com/descope/descope-java/compare/java-sdk-1.0.63...java-sdk-1.0.64) (2026-04-15)


### Features

* add release-please for automated releases ([#306](https://github.com/descope/descope-java/issues/306)) ([43a7bcb](https://github.com/descope/descope-java/commit/43a7bcbf6a6065f55f7ab56a51a732148b17bf5c))


### Bug Fixes

* **deps:** update dependency org.projectlombok:lombok to v1.18.44 ([#309](https://github.com/descope/descope-java/issues/309)) ([22c72d8](https://github.com/descope/descope-java/commit/22c72d87d446c2b245ce7a1f84b8cb92c559f84e))
* **deps:** update jackson monorepo to v2.21.2 ([#312](https://github.com/descope/descope-java/issues/312)) ([748dc76](https://github.com/descope/descope-java/commit/748dc760b7dfff3b3473ab4bb8eaef040c36c987))


### Miscellaneous Chores

* reset release-please state and force 1.0.64 cut ([#313](https://github.com/descope/descope-java/issues/313)) ([9ebaad8](https://github.com/descope/descope-java/commit/9ebaad849086df140097d1ba2783d056fcc7ce7b))
