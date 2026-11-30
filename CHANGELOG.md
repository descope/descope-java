# Changelog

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
