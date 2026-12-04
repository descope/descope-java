package com.descope.model.mgmt;

import com.descope.sdk.mgmt.AccessKeyService;
import com.descope.sdk.mgmt.AgenticService;
import com.descope.sdk.mgmt.AnalyticsService;
import com.descope.sdk.mgmt.AuditService;
import com.descope.sdk.mgmt.AuthAccessService;
import com.descope.sdk.mgmt.AuthzService;
import com.descope.sdk.mgmt.DescoperService;
import com.descope.sdk.mgmt.EngineService;
import com.descope.sdk.mgmt.FGAService;
import com.descope.sdk.mgmt.FamilyService;
import com.descope.sdk.mgmt.FlowService;
import com.descope.sdk.mgmt.GroupService;
import com.descope.sdk.mgmt.InboundAppsService;
import com.descope.sdk.mgmt.JwtService;
import com.descope.sdk.mgmt.OutboundAppsByTokenService;
import com.descope.sdk.mgmt.OutboundAppsService;
import com.descope.sdk.mgmt.PasswordSettingsService;
import com.descope.sdk.mgmt.PermissionService;
import com.descope.sdk.mgmt.ProjectSecretService;
import com.descope.sdk.mgmt.ProjectService;
import com.descope.sdk.mgmt.ResourceService;
import com.descope.sdk.mgmt.RolesService;
import com.descope.sdk.mgmt.ScimService;
import com.descope.sdk.mgmt.ScopeClaimMappingService;
import com.descope.sdk.mgmt.SsoApplicationService;
import com.descope.sdk.mgmt.SsoService;
import com.descope.sdk.mgmt.TenantService;
import com.descope.sdk.mgmt.UserCustomAttributesService;
import com.descope.sdk.mgmt.UserService;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ManagementServices {
  JwtService jwtService;
  TenantService tenantService;
  UserService userService;
  AccessKeyService accessKeyService;
  PermissionService permissionService;
  RolesService rolesService;
  SsoService ssoService;
  SsoApplicationService ssoApplicationService;
  FlowService flowService;
  GroupService groupService;
  AuditService auditService;
  AnalyticsService analyticsService;
  AuthzService authzService;
  FGAService fgaService;
  ProjectService projectService;
  PasswordSettingsService passwordSettingsService;
  OutboundAppsService outboundAppsService;
  OutboundAppsByTokenService outboundAppsByTokenService;
  InboundAppsService inboundAppsService;
  UserCustomAttributesService userCustomAttributesService;
  DescoperService descoperService;
  AuthAccessService authAccessService;
  ProjectSecretService projectSecretService;
  EngineService engineService;
  FamilyService familyService;
  AgenticService agenticService;
  ResourceService resourceService;
  ScimService scimService;
  ScopeClaimMappingService scopeClaimMappingService;
}
