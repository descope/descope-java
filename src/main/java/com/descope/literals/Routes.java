package com.descope.literals;

import lombok.experimental.UtilityClass;

@UtilityClass
public class Routes {

  @UtilityClass
  public static class AuthEndPoints {
    // Log out
    public static final String LOG_OUT_LINK = "/v1/auth/logout";
    public static final String LOG_OUT_ALL_LINK = "/v1/auth/logoutall";

    // My details
    public static final String ME_LINK = "/v1/auth/me";
    public static final String HISTORY_LINK = "/v1/auth/me/history";
    public static final String MY_TENANTS_LINK = "/v1/auth/me/tenants";

    // MagicLink
    public static final String SIGN_IN_MAGIC_LINK = "/v1/auth/magiclink/signin";
    public static final String SIGN_UP_MAGIC_LINK = "/v1/auth/magiclink/signup";
    public static final String VERIFY_MAGIC_LINK = "/v1/auth/magiclink/verify";
    public static final String SIGN_UP_OR_IN_MAGIC_LINK = "/v1/auth/magiclink/signup-in";
    public static final String UPDATE_EMAIL_MAGIC_LINK = "/v1/auth/magiclink/update/email";
    public static final String UPDATE_USER_PHONE_MAGIC_LINK = "/v1/auth/magiclink/update/phone";

    // OTP
    public static final String SIGN_IN_OTP_LINK = "/v1/auth/otp/signin";
    public static final String SIGN_UP_OTP_LINK = "/v1/auth/otp/signup";
    public static final String SIGN_UP_OR_IN_OTP_LINK = "/v1/auth/otp/signup-in";
    public static final String VERIFY_OTP_LINK = "/v1/auth/otp/verify";
    public static final String OTP_UPDATE_EMAIL_LINK = "/v1/auth/otp/update/email";
    public static final String OTP_UPDATE_PHONE_LINK = "/v1/auth/otp/update/phone";

    // EnchantedLink
    public static final String SIGN_IN_ENCHANTED_LINK = "/v1/auth/enchantedlink/signin";
    public static final String SIGN_UP_ENCHANTED_LINK = "/v1/auth/enchantedlink/signup";
    public static final String SIGN_UP_OR_IN_ENCHANTED_LINK = "/v1/auth/enchantedlink/signup-in";
    public static final String VERIFY_ENCHANTED_LINK = "/v1/auth/enchantedlink/verify";
    public static final String ENCHANTED_LINK_SESSION = "/v1/auth/enchantedlink/pending-session";
    public static final String UPDATE_EMAIL_ENCHANTED_LINK = "/v1/auth/enchantedlink/update/email";
    public static final String UPDATE_PHONE_ENCHANTED_LINK = "/v1/auth/enchantedlink/update/phone";

    // NOTP, %s is the provider
    public static final String SIGN_IN_NOTP_LINK = "/v1/auth/notp/%s/signin";
    public static final String SIGN_UP_NOTP_LINK = "/v1/auth/notp/%s/signup";
    public static final String SIGN_UP_OR_IN_NOTP_LINK = "/v1/auth/notp/%s/signup-in";
    public static final String UPDATE_USER_NOTP_LINK = "/v1/auth/notp/%s/update";
    public static final String NOTP_SESSION_LINK = "/v1/auth/notp/pending-session";

    // TOTP
    public static final String SIGN_UP_TOTP_LINK = "/v1/auth/totp/signup";
    public static final String UPDATE_USER_TOTP_LINK = "/v1/auth/totp/update";
    public static final String VERIFY_TOTP_LINK = "/v1/auth/totp/verify";

    // Recovery codes
    public static final String GENERATE_RECOVERY_CODES_LINK = "/v1/auth/recovery-codes";

    // Email Verification
    public static final String EMAIL_VERIFICATION_START_LINK = "/v1/auth/emailverification/start";

    // OAuth
    public static final String COMPOSE_OAUTH_LINK = "/v1/auth/oauth/authorize";
    public static final String COMPOSE_OAUTH_LINK_SIGN_IN = "/v1/auth/oauth/authorize/signin";
    public static final String COMPOSE_OAUTH_LINK_SIGN_UP = "/v1/auth/oauth/authorize/signup";
    public static final String COMPOSE_OAUTH_LINK_UPDATE_USER = "/v1/auth/oauth/authorize/update";
    public static final String EXCHANGE_OAUTH_LINK = "/v1/auth/oauth/exchange";

    // SAML
    public static final String COMPOSE_SAML_START_LINK = "/v1/auth/saml/authorize";
    public static final String EXCHANGE_SAML_LINK = "/v1/auth/saml/exchange";

    // SSO
    public static final String COMPOSE_SSO_START_LINK = "/v1/auth/sso/authorize";
    public static final String EXCHANGE_SSO_LINK = "/v1/auth/sso/exchange";

    // Password
    public static final String SIGN_UP_PASSWORD_LINK = "/v1/auth/password/signup";
    public static final String SIGN_IN_PASSWORD_LINK = "/v1/auth/password/signin";
    public static final String SEND_RESET_PASSWORD_LINK = "/v1/auth/password/reset";
    public static final String UPDATE_USER_PASSWORD_LINK = "/v1/auth/password/update";
    public static final String REPLACE_USER_PASSWORD_LINK = "/v1/auth/password/replace";
    public static final String PASSWORD_POLICY_LINK = "/v1/auth/password/policy";

    // WebAuthn
    public static final String WEBAUTHN_SIGN_UP_START = "/v1/auth/webauthn/signup/start";
    public static final String WEBAUTHN_SIGN_UP_FINISH = "/v1/auth/webauthn/signup/finish";
    public static final String WEBAUTHN_SIGN_IN_START = "/v1/auth/webauthn/signin/start";
    public static final String WEBAUTHN_SIGN_IN_FINISH = "/v1/auth/webauthn/signin/finish";
    public static final String WEBAUTHN_SIGN_UP_OR_IN_START = "/v1/auth/webauthn/signup-in/start";
    public static final String WEBAUTHN_UPDATE_START = "/v1/auth/webauthn/update/start";
    public static final String WEBAUTHN_UPDATE_FINISH = "/v1/auth/webauthn/update/finish";

    public static final String GET_KEYS_LINK = "/v2/keys";
    public static final String GET_KEYS_V3_LINK = "/v3/keys";
    public static final String REFRESH_TOKEN_LINK = "/v1/auth/refresh";
    public static final String EXCHANGE_ACCESS_KEY_LINK = "/v1/auth/accesskey/exchange";

    // Tenant
    public static final String TENANT_SELECT_LINK = "/v1/auth/tenant/select";
  }

  @UtilityClass
  public static class ManagementEndPoints {
    // User
    public static final String CREATE_USER_LINK = "/v1/mgmt/user/create";
    public static final String CREATE_USERS_BATCH_LINK = "/v1/mgmt/user/create/batch";
    public static final String PATCH_USER_LINK = "/v1/mgmt/user/patch";
    public static final String UPDATE_USER_LINK = "/v1/mgmt/user/update";
    public static final String DELETE_USER_LINK = "/v1/mgmt/user/delete";
    public static final String DELETE_ALL_TEST_USERS_LINK = "/v1/mgmt/user/test/delete/all";
    public static final String LOAD_USER_LINK = "/v1/mgmt/user";
    public static final String LOGOUT_USER_LINK = "/v1/mgmt/user/logout";
    public static final String LOGOUT_SESSIONS_LINK = "/v1/mgmt/user/logout/sessions";
    public static final String LIST_LOGOUT_SESSION_RANGES_LINK = "/v1/mgmt/user/logout/sessions/list";
    public static final String DELETE_LOGOUT_SESSION_RANGE_LINK = "/v1/mgmt/user/logout/sessions/delete";
    public static final String USER_SEARCH_ALL_LINK = "/v2/mgmt/user/search";
    public static final String USER_UPDATE_STATUS_LINK = "/v1/mgmt/user/update/status";
    public static final String USER_UPDATE_EMAIL_LINK = "/v1/mgmt/user/update/email";
    public static final String USER_UPDATE_PHONE_LINK = "/v1/mgmt/user/update/phone";
    public static final String UPDATE_USER_NAME_LINK = "/v1/mgmt/user/update/name";
    public static final String UPDATE_PICTURE_LINK = "/v1/mgmt/user/update/picture";
    public static final String UPDATE_CUSTOM_ATTRIBUTE_LINK = "/v1/mgmt/user/update/customAttribute";
    public static final String UPDATE_USER_LOGIN_ID_LINK = "/v1/mgmt/user/update/loginid";
    public static final String USER_SET_ROLES_LINK = "/v1/mgmt/user/update/role/set";
    public static final String USER_ADD_ROLES_LINK = "/v2/mgmt/user/update/role/add";
    public static final String USER_REMOVE_ROLES_LINK = "/v1/mgmt/user/update/role/remove";
    public static final String USER_SET_SSO_APPS_LINK = "/v1/mgmt/user/update/ssoapp/set";
    public static final String USER_ADD_SSO_APPS_LINK = "/v1/mgmt/user/update/ssoapp/add";
    public static final String USER_REMOVE_SSO_APPS_LINK = "/v1/mgmt/user/update/ssoapp/remove";
    public static final String USER_ADD_TENANT_LINK = "/v1/mgmt/user/update/tenant/add";
    public static final String USER_REMOVE_TENANT_LINK = "/v1/mgmt/user/update/tenant/remove";
    public static final String GET_PROVIDER_TOKEN = "/v1/mgmt/user/provider/token";
    public static final String COMPOSE_OTP_FOR_TEST_LINK = "/v1/mgmt/tests/generate/otp";
    public static final String MAGIC_LINK_FOR_TEST_LINK = "/v1/mgmt/tests/generate/magiclink";
    public static final String ENCHANTED_LINK_FOR_TEST_LINK = "/v1/mgmt/tests/generate/enchantedlink";
    public static final String USER_SET_ACTIVE_PASSWORD_LINK = "/v1/mgmt/user/password/set/active";
    public static final String USER_SET_PASSWORD_LINK = "/v1/mgmt/user/password/set";
    public static final String USER_SET_TEMPORARY_PASSWORD_LINK = "/v1/mgmt/user/password/set/temporary";
    public static final String USER_EXPIRE_PASSWORD_LINK = "/v1/mgmt/user/password/expire";
    public static final String USER_CREATE_EMBEDDED_LINK = "/v1/mgmt/user/signin/embeddedlink";
    public static final String USER_SIGNUP_EMBEDDED_LINK = "/v1/mgmt/user/signup/embeddedlink";
    public static final String USER_HISTORY_LINK = "/v1/mgmt/user/history";

    // Tenant
    public static final String CREATE_TENANT_LINK = "/v1/mgmt/tenant/create";
    public static final String UPDATE_TENANT_LINK = "/v1/mgmt/tenant/update";
    public static final String DELETE_TENANT_LINK = "/v1/mgmt/tenant/delete";
    public static final String CREATE_TENANTS_BATCH_LINK = "/v1/mgmt/tenant/create/batch";
    public static final String UPDATE_TENANTS_BATCH_LINK = "/v1/mgmt/tenant/update/batch";
    public static final String DELETE_TENANTS_BATCH_LINK = "/v1/mgmt/tenant/delete/batch";
    public static final String PATCH_TENANT_LINK = "/v1/mgmt/tenant/patch";
    public static final String LOAD_TENANT_LINK = "/v1/mgmt/tenant";
    public static final String LOAD_ALL_TENANTS_LINK = "/v1/mgmt/tenant/all";
    public static final String TENANT_SEARCH_ALL_LINK = "/v1/mgmt/tenant/search";
    public static final String GET_TENANT_SETTINGS_LINK = "/v1/mgmt/tenant/settings";
    public static final String GENERATE_SSO_CONFIGURATION_LINK = "/v2/mgmt/tenant/adminlinks/sso/generate";
    public static final String REVOKE_SSO_CONFIGURATION_LINK = "/v1/mgmt/tenant/adminlinks/sso/revoke";

    // SSO
    public static final String SSO_GET_SETTINGS_LINK = "/v1/mgmt/sso/settings";
    public static final String SSO_DELETE_SETTINGS_LINK = "/v1/mgmt/sso/settings";
    public static final String SSO_CONFIGURE_SETTINGS_LINK = "/v1/mgmt/sso/settings";
    public static final String SSO_CONFIGURE_METADATA_LINK = "/v1/mgmt/sso/metadata";
    public static final String SSO_CONFIGURE_MAPPING_LINK = "/v1/mgmt/sso/mapping";
    public static final String SSO_GET_SETTINGS_V2_LINK = "/v2/mgmt/sso/settings";
    public static final String SSO_GET_ALL_SETTINGS_V2_LINK = "/v2/mgmt/sso/settings/all";
    public static final String SSO_CONFIGURE_SAML_SETTINGS_LINK = "/v1/mgmt/sso/saml";
    public static final String SSO_CONFIGURE_SAML_SETTINGS_BY_MD_LINK = "/v1/mgmt/sso/saml/metadata";
    public static final String SSO_CONFIGURE_OIDC_SETTINGS_LINK = "/v1/mgmt/sso/oidc";

    // SSO Application
    public static final String SSO_APPLICATION_OIDC_CREATE_LINK = "/v1/mgmt/sso/idp/app/oidc/create";
    public static final String SSO_APPLICATION_SAML_CREATE_LINK = "/v1/mgmt/sso/idp/app/saml/create";
    public static final String SSO_APPLICATION_OIDC_UPDATE_LINK = "/v1/mgmt/sso/idp/app/oidc/update";
    public static final String SSO_APPLICATION_SAML_UPDATE_LINK = "/v1/mgmt/sso/idp/app/saml/update";
    public static final String SSO_APPLICATION_DELETE_LINK = "/v1/mgmt/sso/idp/app/delete";
    public static final String SSO_APPLICATION_LOAD_LINK = "/v1/mgmt/sso/idp/app/load";
    public static final String SSO_APPLICATION_LOAD_ALL_LINK = "/v1/mgmt/sso/idp/apps/load";

    // Group
    public static final String GROUP_LOAD_ALL_LINK = "/v1/mgmt/group/all";
    public static final String LOAD_ALL_FOR_GROUP_MEMBERS_LINK = "/v1/mgmt/group/member/all";
    public static final String LOAD_ALL_GROUP_MEMBERS_LINK = "/v1/mgmt/group/members";
    public static final String GROUP_CREATE_LINK = "/v1/mgmt/group/create";
    public static final String GROUP_UPDATE_LINK = "/v1/mgmt/group/update";
    public static final String GROUP_DELETE_LINK = "/v1/mgmt/group/delete";
    public static final String GROUP_ADD_MEMBERS_LINK = "/v1/mgmt/group/update/member/add";
    public static final String GROUP_REMOVE_MEMBERS_LINK = "/v1/mgmt/group/update/member/remove";
    public static final String GROUP_ADD_ROLES_LINK = "/v1/mgmt/group/update/role/add";
    public static final String GROUP_REMOVE_ROLES_LINK = "/v1/mgmt/group/update/role/remove";
    public static final String GROUP_IMPORT_LINK = "/v1/mgmt/group/import";

    // FLOW
    public static final String FLOW_LIST_LINK = "/v1/mgmt/flow/list";
    public static final String FLOW_EXPORT_LINK = "/v1/mgmt/flow/export";
    public static final String FLOW_IMPORT_LINK = "/v1/mgmt/flow/import";
    public static final String FLOW_EXPORT_V2_LINK = "/v2/mgmt/flow/export";
    public static final String FLOW_IMPORT_V2_LINK = "/v2/mgmt/flow/import";
    public static final String FLOW_RUN_LINK = "/v1/mgmt/flow/run";
    public static final String FLOW_ASYNC_RUN_LINK = "/v1/mgmt/flow/async/run";
    public static final String FLOW_ASYNC_RESULT_LINK = "/v1/mgmt/flow/async/result";
    public static final String THEME_EXPORT_LINK = "/v1/mgmt/theme/export";
    public static final String THEME_IMPORT_LINK = "/v1/mgmt/theme/import";
    public static final String THEME_EXPORT_V2_LINK = "/v2/mgmt/theme/export";
    public static final String THEME_IMPORT_V2_LINK = "/v2/mgmt/theme/import";
    public static final String THEME_TENANT_LINK = "/v1/mgmt/theme/tenant/";

    // JWT
    public static final String UPDATE_JWT_LINK = "/v1/mgmt/jwt/update";
    public static final String CLIENT_ASSERTION = "/v1/mgmt/token/clientassertion";
    public static final String MANAGEMENT_SIGN_IN = "/v1/mgmt/auth/signin";
    public static final String MANAGEMENT_SIGN_UP = "/v1/mgmt/auth/signup";
    public static final String MANAGEMENT_SIGN_UP_OR_IN = "/v1/mgmt/auth/signup-in";
    public static final String MANAGEMENT_ANONYMOUS_USER = "/v1/mgmt/auth/anonymous";

    // Access key
    public static final String MANAGEMENT_ACCESS_KEY_CREATE_LINK = "/v1/mgmt/accesskey/create";
    public static final String MANAGEMENT_ACCESS_KEY_LOAD_LINK = "/v1/mgmt/accesskey";
    public static final String MANAGEMENT_ACCESS_KEY_SEARCH_ALL_LINK = "/v1/mgmt/accesskey/search";
    public static final String MANAGEMENT_ACCESS_KEY_UPDATE_LINK = "/v1/mgmt/accesskey/update";
    public static final String MANAGEMENT_ACCESS_KEY_DEACTIVATE_LINK = "/v1/mgmt/accesskey/deactivate";
    public static final String MANAGEMENT_ACCESS_KEY_ACTIVE_LINK = "/v1/mgmt/accesskey/activate";
    public static final String MANAGEMENT_ACCESS_KEY_DELETE_LINK = "/v1/mgmt/accesskey/delete";

    // Permission
    public static final String MANAGEMENT_PERMISSION_CREATE_LINK = "/v1/mgmt/permission/create";
    public static final String MANAGEMENT_PERMISSION_UPDATE_LINK = "/v1/mgmt/permission/update";
    public static final String MANAGEMENT_PERMISSION_DELETE_LINK = "/v1/mgmt/permission/delete";
    public static final String MANAGEMENT_PERMISSION_LOAD_ALL_LINK = "/v1/mgmt/permission/all";

    // Roles
    public static final String MANAGEMENT_ROLES_CREATE_LINK = "/v1/mgmt/role/create";
    public static final String MANAGEMENT_ROLES_UPDATE_LINK = "/v1/mgmt/role/update";
    public static final String MANAGEMENT_ROLES_DELETE_LINK = "/v1/mgmt/role/delete";
    public static final String MANAGEMENT_ROLES_LOAD_ALL_LINK = "/v1/mgmt/role/all";
    public static final String MANAGEMENT_ROLES_SEARCH_LINK = "/v1/mgmt/role/search";

    // Project
    public static final String MANAGEMENT_PROJECT_UPDATE_NAME = "/v1/mgmt/project/update/name";
    public static final String MANAGEMENT_PROJECT_CLONE = "/v1/mgmt/project/clone";
    public static final String MANAGEMENT_PROJECT_EXPORT = "/v1/mgmt/project/export";
    public static final String MANAGEMENT_PROJECT_IMPORT = "/v1/mgmt/project/import";

    // Audit
    public static final String MANAGEMENT_AUDIT_SEARCH_LINK = "/v1/mgmt/audit/search";
    public static final String MANAGEMENT_AUDIT_CREATE_EVENT = "/v1/mgmt/audit/event";

    // Analytics
    public static final String MANAGEMENT_ANALYTICS_SEARCH_LINK = "/v1/mgmt/analytics/search";

    // Authz
    public static final String MANAGEMENT_AUTHZ_SCHEMA_SAVE = "/v1/mgmt/authz/schema/save";
    public static final String MANAGEMENT_AUTHZ_SCHEMA_DELETE = "/v1/mgmt/authz/schema/delete";
    public static final String MANAGEMENT_AUTHZ_SCHEMA_LOAD = "/v1/mgmt/authz/schema/load";
    public static final String MANAGEMENT_AUTHZ_NS_SAVE = "/v1/mgmt/authz/ns/save";
    public static final String MANAGEMENT_AUTHZ_NS_DELETE = "/v1/mgmt/authz/ns/delete";
    public static final String MANAGEMENT_AUTHZ_RD_SAVE = "/v1/mgmt/authz/rd/save";
    public static final String MANAGEMENT_AUTHZ_RD_DELETE = "/v1/mgmt/authz/rd/delete";
    public static final String MANAGEMENT_AUTHZ_RE_CREATE = "/v1/mgmt/authz/re/create";
    public static final String MANAGEMENT_AUTHZ_RE_DELETE = "/v1/mgmt/authz/re/delete";
    public static final String MANAGEMENT_AUTHZ_RE_DELETE_RESOURCES = "/v1/mgmt/authz/re/deleteresources";
    public static final String MANAGEMENT_AUTHZ_RE_DELETE_RESOURCES_RELATIONS =
        "/v1/mgmt/authz/re/deleteresourcesrelations";
    public static final String MANAGEMENT_AUTHZ_RE_HAS_RELATIONS = "/v1/mgmt/authz/re/has";
    public static final String MANAGEMENT_AUTHZ_RE_WHO = "/v1/mgmt/authz/re/who";
    public static final String MANAGEMENT_AUTHZ_RE_RESOURCE = "/v1/mgmt/authz/re/resource";
    public static final String MANAGEMENT_AUTHZ_RE_TARGETS = "/v1/mgmt/authz/re/targets";
    public static final String MANAGEMENT_AUTHZ_RE_TARGET_ALL = "/v1/mgmt/authz/re/targetall";
    public static final String MANAGEMENT_AUTHZ_RE_TARGET_WITH_RELATION = "/v1/mgmt/authz/re/targetwithrelation";
    public static final String MANAGEMENT_AUTHZ_GET_MODIFIED = "/v1/mgmt/authz/getmodified";

    // FGA (Fine-grained Authorization)
    public static final String MANAGEMENT_FGA_SAVE_SCHEMA = "/v1/mgmt/fga/schema";
    public static final String MANAGEMENT_FGA_LOAD_SCHEMA = "/v1/mgmt/fga/schema";
    public static final String MANAGEMENT_FGA_CREATE_RELATIONS = "/v1/mgmt/fga/relations";
    public static final String MANAGEMENT_FGA_DELETE_RELATIONS = "/v1/mgmt/fga/relations/delete";
    public static final String MANAGEMENT_FGA_CHECK = "/v1/mgmt/fga/check";
    public static final String MANAGEMENT_FGA_RESOURCES_LOAD = "/v1/mgmt/fga/resources/load";
    public static final String MANAGEMENT_FGA_RESOURCES_SAVE = "/v1/mgmt/fga/resources/save";
    public static final String MANAGEMENT_FGA_SCHEMA_DRY_RUN = "/v1/mgmt/fga/schema/dryrun";

    // Password settings
    public static final String MANAGEMENT_PASSWORD_SETTINGS = "/v1/mgmt/password/settings";

    // custom attributes
    public static final String MANAGEMENT_GET_USER_CUSTOM_ATTRIBUTES = "/v1/mgmt/user/customattributes";
    public static final String MANAGEMENT_CREATE_USER_CUSTOM_ATTRIBUTES = "/v1/mgmt/user/customattribute/create";
    public static final String MANAGEMENT_DELETE_USER_CUSTOM_ATTRIBUTES = "/v1/mgmt/user/customattribute/delete";

    // Outbound
    public static final String MANAGEMENT_FETCH_OUTBOUND_APP_USER_TOKEN = "/v1/mgmt/outbound/app/user/token";
    public static final String MANAGEMENT_DELETE_OUTBOUND_APP_USER_TOKEN_BY_ID = "/v1/mgmt/outbound/token";
    public static final String MANAGEMENT_DELETE_OUTBOUND_APP_USER_TOKENS = "/v1/mgmt/outbound/tokens";
    public static final String MANAGEMENT_DELETE_OUTBOUND_USER_TOKENS = "/v1/mgmt/outbound/user/tokens";

    // Outbound App CRUD
    public static final String MANAGEMENT_OUTBOUND_APP_CREATE_LINK = "/v1/mgmt/outbound/app/create";
    public static final String MANAGEMENT_OUTBOUND_APP_UPDATE_LINK = "/v1/mgmt/outbound/app/update";
    public static final String MANAGEMENT_OUTBOUND_APP_DELETE_LINK = "/v1/mgmt/outbound/app/delete";
    public static final String MANAGEMENT_OUTBOUND_APP_LOAD_LINK = "/v1/mgmt/outbound/app";
    public static final String MANAGEMENT_OUTBOUND_APP_LOAD_BY_ID_LINK = "/v1/mgmt/outbound/app/";
    public static final String MANAGEMENT_OUTBOUND_APP_LOAD_ALL_LINK = "/v1/mgmt/outbound/apps";
  
    // Outbound App token fetch (latest + tenant)
    public static final String MANAGEMENT_FETCH_OUTBOUND_APP_USER_TOKEN_LATEST =
        "/v1/mgmt/outbound/app/user/token/latest";
    public static final String MANAGEMENT_FETCH_OUTBOUND_APP_TENANT_TOKEN =
        "/v1/mgmt/outbound/app/tenant/token";
    public static final String MANAGEMENT_FETCH_OUTBOUND_APP_TENANT_TOKEN_LATEST =
        "/v1/mgmt/outbound/app/tenant/token/latest";
    public static final String MANAGEMENT_OUTBOUND_APP_CREATE_BY_TEMPLATE_LINK =
        "/v1/mgmt/outbound/app/create/bytemplate";
    public static final String MANAGEMENT_OUTBOUND_APP_LIST_WITH_USER_TOKEN_LINK =
        "/v1/mgmt/outbound/apps-with-user-token";

    // Outbound App token upload
    public static final String MANAGEMENT_OUTBOUND_APP_UPLOAD_USER_API_KEY =
        "/v1/mgmt/outbound/app/user/apikey/upload";
    public static final String MANAGEMENT_OUTBOUND_APP_UPLOAD_TENANT_API_KEY =
        "/v1/mgmt/outbound/app/tenant/apikey/upload";
    public static final String MANAGEMENT_OUTBOUND_APP_UPLOAD_USER_TOKEN =
        "/v1/mgmt/outbound/app/user/oauthtoken/upload";
    public static final String MANAGEMENT_OUTBOUND_APP_UPLOAD_TENANT_TOKEN =
        "/v1/mgmt/outbound/app/tenant/oauthtoken/upload";
    public static final String MANAGEMENT_OUTBOUND_APP_BATCH_UPLOAD_USER_TOKENS =
        "/v1/mgmt/outbound/app/user/oauthtoken/batch/upload";
    public static final String MANAGEMENT_OUTBOUND_APP_BATCH_UPLOAD_TENANT_TOKENS =
        "/v1/mgmt/outbound/app/tenant/oauthtoken/batch/upload";

    // Outbound SCIM
    public static final String MANAGEMENT_OUTBOUND_SCIM_CREATE = "/v1/mgmt/outbound/scim/create";
    public static final String MANAGEMENT_OUTBOUND_SCIM_UPDATE = "/v1/mgmt/outbound/scim/update";
    public static final String MANAGEMENT_OUTBOUND_SCIM_SET_ENABLED = "/v1/mgmt/outbound/scim/enabled/set";
    public static final String MANAGEMENT_OUTBOUND_SCIM_LOAD = "/v1/mgmt/outbound/scim/";
    public static final String MANAGEMENT_OUTBOUND_SCIM_DELETE = "/v1/mgmt/outbound/scim/delete";

    // License
    public static final String MANAGEMENT_LICENSE_LINK = "/v1/mgmt/license";

    // Project secrets
    public static final String MANAGEMENT_SECRET_CREATE_LINK = "/v1/mgmt/secret";
    public static final String MANAGEMENT_SECRET_UPDATE_LINK = "/v1/mgmt/secret/update";
    public static final String MANAGEMENT_SECRET_DELETE_LINK = "/v1/mgmt/secret/delete";
    public static final String MANAGEMENT_SECRET_LOAD_LINK = "/v1/mgmt/secret/";
    public static final String MANAGEMENT_SECRET_LOAD_ALL_LINK = "/v1/mgmt/secret/all";

    // Inbound
    public static final String MANAGEMENT_INBOUND_CREATE_APP = "/v1/mgmt/thirdparty/app/create";
    public static final String MANAGEMENT_INBOUND_UPDATE_APP = "/v1/mgmt/thirdparty/app/update";
    public static final String MANAGEMENT_INBOUND_PATCH_APP = "/v1/mgmt/thirdparty/app/patch";
    public static final String MANAGEMENT_INBOUND_DELETE_APP = "/v1/mgmt/thirdparty/app/delete";
    public static final String MANAGEMENT_INBOUND_LOAD_APP = "/v1/mgmt/thirdparty/app/load";
    public static final String MANAGEMENT_INBOUND_LOAD_APPS = "/v1/mgmt/thirdparty/apps/load";
    public static final String MANAGEMENT_INBOUND_GET_SECRET = "/v1/mgmt/thirdparty/app/secret";
    public static final String MANAGEMENT_INBOUND_ROTATE_SECRET = "/v1/mgmt/thirdparty/app/rotate";
    public static final String MANAGEMENT_INBOUND_DELETE_CONSENT = "/v1/mgmt/thirdparty/consents/delete";
    public static final String MANAGEMENT_INBOUND_DELETE_TENANT_CONSENT = "/v1/mgmt/thirdparty/consents/delete/tenant";
    public static final String MANAGEMENT_INBOUND_SEARCH_CONSENT = "/v1/mgmt/thirdparty/consents/search";

    // Descoper
    public static final String MANAGEMENT_DESCOPER_LINK = "/v1/mgmt/descoper";
    public static final String MANAGEMENT_DESCOPER_LIST_LINK = "/v1/mgmt/descoper/list";

    // Auth access policy; tenant routes end with the tenant ID
    public static final String MANAGEMENT_AUTH_ACCESS_RULE_LINK = "/v1/mgmt/authaccess/rule";
    public static final String MANAGEMENT_AUTH_ACCESS_TENANT_RULE_LINK = "/v1/mgmt/authaccess/rule/tenant/";
    public static final String MANAGEMENT_AUTH_ACCESS_RULES_LINK = "/v1/mgmt/authaccess/rule/all";
    public static final String MANAGEMENT_AUTH_ACCESS_TENANT_RULES_LINK = "/v1/mgmt/authaccess/rule/all/tenant/";
    public static final String MANAGEMENT_AUTH_ACCESS_REORDER_LINK = "/v1/mgmt/authaccess/rule/reorder";
    public static final String MANAGEMENT_AUTH_ACCESS_TENANT_REORDER_LINK = "/v1/mgmt/authaccess/rule/reorder/tenant/";
    public static final String MANAGEMENT_AUTH_ACCESS_SETTINGS_LINK = "/v1/mgmt/authaccess/settings";
    public static final String MANAGEMENT_AUTH_ACCESS_TENANT_SETTINGS_LINK = "/v1/mgmt/authaccess/settings/tenant/";

    // Agentic
    public static final String MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_CREATE =
        "/v1/mgmt/agentic/governance/requests/create";
    public static final String MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_GET = "/v1/mgmt/agentic/governance/requests/get";
    public static final String MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_RESOLVE =
        "/v1/mgmt/agentic/governance/requests/resolve";
    public static final String MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_SEARCH =
        "/v1/mgmt/agentic/governance/requests/search";
    public static final String MANAGEMENT_AGENTIC_GOVERNANCE_SETTINGS = "/v1/mgmt/agentic/governance/settings";
    public static final String MANAGEMENT_AGENTIC_IDENTITIES_REVOKE = "/v1/mgmt/agentic/identities/revoke";
    public static final String MANAGEMENT_AGENTIC_IDENTITIES_SEARCH = "/v1/mgmt/agentic/identities/search";
    public static final String MANAGEMENT_AGENTIC_IDENTITIES_XAA_BLOCK = "/v1/mgmt/agentic/identities/xaa/block";
    public static final String MANAGEMENT_AGENTIC_IDENTITIES_XAA_UNBLOCK = "/v1/mgmt/agentic/identities/xaa/unblock";

    // Resource
    public static final String MANAGEMENT_DYNAMIC_REGISTRATION_TEMPLATE_CREATE =
        "/v1/mgmt/resource/dynamic-registration-template/create";
    public static final String MANAGEMENT_DYNAMIC_REGISTRATION_TEMPLATE_UPDATE =
        "/v1/mgmt/resource/dynamic-registration-template/update";
    public static final String MANAGEMENT_DYNAMIC_REGISTRATION_TEMPLATE_DELETE =
        "/v1/mgmt/resource/dynamic-registration-template/delete";
    public static final String MANAGEMENT_DYNAMIC_REGISTRATION_TEMPLATE_LOAD =
        "/v1/mgmt/resource/dynamic-registration-template/load";
    public static final String MANAGEMENT_DYNAMIC_REGISTRATION_TEMPLATES_DELETE =
        "/v1/mgmt/resource/dynamic-registration-templates/delete";
    public static final String MANAGEMENT_DYNAMIC_REGISTRATION_TEMPLATES_LOAD =
        "/v1/mgmt/resource/dynamic-registration-templates/load";

    // SCIM
    public static final String MANAGEMENT_SCIM_KEY_LINK = "/v1/mgmt/scim/key";
    public static final String MANAGEMENT_SCIM_KEY_CREATE_LINK = "/v1/mgmt/scim/key/create";
    public static final String MANAGEMENT_SCIM_KEY_ROTATE_LINK = "/v1/mgmt/scim/key/rotate";
    public static final String MANAGEMENT_SCIM_KEY_REVOKE_LINK = "/v1/mgmt/scim/key/revoke";
    public static final String MANAGEMENT_SCIM_KEY_ACTIVATE_LINK = "/v1/mgmt/scim/key/activate";

    // Scope claim mapping
    public static final String MANAGEMENT_SCOPE_CLAIM_MAPPING_GET_LINK = "/v1/mgmt/scopeClaimMapping/get";
    public static final String MANAGEMENT_SCOPE_CLAIM_MAPPING_SET_LINK = "/v1/mgmt/scopeClaimMapping/set";
    public static final String MANAGEMENT_SCOPE_CLAIM_MAPPING_DELETE_LINK = "/v1/mgmt/scopeClaimMapping/delete";

    // Session Classification
    public static final String MANAGEMENT_SESSION_CLASSIFICATION_LINK = "/v1/mgmt/sessionclassification";
    public static final String MANAGEMENT_SESSION_CLASSIFICATION_ALL_LINK = "/v1/mgmt/sessionclassification/all";

    // Tenant (parity)
    public static final String TENANT_UPDATE_DEFAULT_ROLES_LINK = "/v1/mgmt/tenant/updateDefaultRoles";

    // SSO Application (parity)
    public static final String SSO_APPLICATION_SECRET_LINK = "/v1/mgmt/sso/idp/app/secret";
    public static final String SSO_APPLICATION_ROTATE_LINK = "/v1/mgmt/sso/idp/app/rotate";

    // SSO settings (parity)
    public static final String SSO_REDIRECT_URL_LINK = "/v1/mgmt/sso/redirect";
    public static final String SSO_RECALCULATE_MAPPINGS_LINK = "/v1/mgmt/sso/recalculate-mappings";

    // JWT impersonation (parity)
    public static final String IMPERSONATE_LINK = "/v1/mgmt/impersonate";
    public static final String IMPERSONATE_STEPUP_LINK = "/v1/mgmt/impersonate/stepup";
    public static final String STOP_IMPERSONATION_LINK = "/v1/mgmt/stop/impersonation";

    // Access key batch + rotate (parity)
    public static final String MANAGEMENT_ACCESS_KEY_ACTIVATE_BATCH_LINK = "/v1/mgmt/accesskey/activate/batch";
    public static final String MANAGEMENT_ACCESS_KEY_DEACTIVATE_BATCH_LINK = "/v1/mgmt/accesskey/deactivate/batch";
    public static final String MANAGEMENT_ACCESS_KEY_DELETE_BATCH_LINK = "/v1/mgmt/accesskey/delete/batch";
    public static final String MANAGEMENT_ACCESS_KEY_ROTATE_LINK = "/v1/mgmt/accesskey/rotate";

    // Permission batch (parity)
    public static final String MANAGEMENT_PERMISSION_CREATE_BATCH_LINK = "/v1/mgmt/permission/create/batch";
    public static final String MANAGEMENT_PERMISSION_UPDATE_BATCH_LINK = "/v1/mgmt/permission/update/batch";
    public static final String MANAGEMENT_PERMISSION_DELETE_BATCH_LINK = "/v1/mgmt/permission/delete/batch";

    // Role batch (parity)
    public static final String MANAGEMENT_ROLES_CREATE_BATCH_LINK = "/v1/mgmt/role/create/batch";
    public static final String MANAGEMENT_ROLES_UPDATE_BATCH_LINK = "/v1/mgmt/role/update/batch";
    public static final String MANAGEMENT_ROLES_DELETE_BATCH_LINK = "/v1/mgmt/role/delete/batch";

    // Flow (parity)
    public static final String FLOW_DELETE_LINK = "/v1/mgmt/flow/delete";

    // Project (parity)
    public static final String MANAGEMENT_PROJECT_LIST = "/v1/mgmt/projects/list";
    public static final String MANAGEMENT_PROJECT_UPDATE_TAGS = "/v1/mgmt/project/update/tags";
    public static final String MANAGEMENT_PROJECT_DELETE = "/v1/mgmt/project/delete";

    // Audit (parity)
    public static final String MANAGEMENT_AUDIT_WEBHOOK_CREATE = "/v1/mgmt/connector/audit/web/set";
    public static final String MANAGEMENT_AUDIT_WEBHOOK_SET = "/v2/mgmt/connector/audit/web/set";

    // User (parity)
    public static final String USER_DELETE_BATCH_LINK = "/v1/mgmt/user/delete/batch";
    public static final String USERS_LOAD_LINK = "/v1/mgmt/users/load";
    public static final String USER_UPDATE_RECOVERY_EMAIL_LINK = "/v1/mgmt/user/update/recovery/email";
    public static final String USER_UPDATE_RECOVERY_PHONE_LINK = "/v1/mgmt/user/update/recovery/phone";
    public static final String USER_REMOVE_ALL_PASSKEYS_LINK = "/v1/mgmt/user/passkeys/delete";
    public static final String USER_REMOVE_PASSKEY_LINK = "/v1/mgmt/user/passkey/delete";
    public static final String USER_LIST_PASSKEYS_LINK = "/v1/mgmt/user/passkeys/list";
    public static final String USER_REMOVE_TOTP_SEED_LINK = "/v1/mgmt/user/totp/delete";

    // Engine
    public static final String MANAGEMENT_ENGINE_CREATE_LINK = "/v1/mgmt/engine/create";
    public static final String MANAGEMENT_ENGINE_UPDATE_LINK = "/v1/mgmt/engine/update";
    public static final String MANAGEMENT_ENGINE_DELETE_LINK = "/v1/mgmt/engine/delete";
    public static final String MANAGEMENT_ENGINE_LOAD_LINK = "/v1/mgmt/engine/load";
    public static final String MANAGEMENT_ENGINE_ROTATE_LINK = "/v1/mgmt/engine/rotate";
    public static final String MANAGEMENT_ENGINES_LOAD_LINK = "/v1/mgmt/engines/load";

    // Family
    public static final String MANAGEMENT_FAMILY_CREATE_LINK = "/v1/mgmt/family/create";
    public static final String MANAGEMENT_FAMILY_UPDATE_LINK = "/v1/mgmt/family/update";
    public static final String MANAGEMENT_FAMILY_DELETE_LINK = "/v1/mgmt/family/delete";
    public static final String MANAGEMENT_FAMILY_SEARCH_LINK = "/v1/mgmt/family/search";
    public static final String MANAGEMENT_FAMILY_DEPENDENT_CREATE_LINK = "/v1/mgmt/family/dependent/create";
    public static final String MANAGEMENT_FAMILY_DEPENDENT_DELETE_LINK = "/v1/mgmt/family/dependent/delete";
    public static final String MANAGEMENT_FAMILY_IMPERSONATE_LINK = "/v1/mgmt/family/impersonate";
    public static final String MANAGEMENT_FAMILY_STOP_IMPERSONATION_LINK = "/v1/mgmt/family/impersonate/stop";
    public static final String MANAGEMENT_FAMILY_SETTINGS_LINK = "/v1/mgmt/family/settings";
  }
}
