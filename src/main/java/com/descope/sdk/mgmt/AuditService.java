package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.audit.AuditCreateRequest;
import com.descope.model.audit.AuditSearchRequest;
import com.descope.model.audit.AuditSearchResponse;
import com.descope.model.audit.AuditWebhook;

/** Provides audit records search capabilities. */
public interface AuditService {
  /**
   * Search the audit trail and retrieve audit records based on the given filter. All filter fields
   * are optional and audit may search up to 30 days of history.
   *
   * @param request request is optional, and if provided, all attributes within it are optional.
   * @return {@link AuditSearchResponse}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  AuditSearchResponse search(AuditSearchRequest request) throws DescopeException;

  /**
   * Create an audit event.
   *
   * @param request the parameters for the event
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  void createEvent(AuditCreateRequest request) throws DescopeException;

  /**
   * Create an audit webhook.
   *
   * @param webhook the audit webhook configuration; must be non-null and have a name.
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  void createAuditWebhook(AuditWebhook webhook) throws DescopeException;

  /**
   * Create or update an audit webhook connector, identified by its name.
   *
   * <p>Each filter's {@code filterType} is one of "all", "tenants" or "actions", and its
   * {@code operator} is "includes" or "excludes".
   *
   * @param webhook the audit webhook configuration; must be non-null and have a name.
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  void setAuditWebhook(AuditWebhook webhook) throws DescopeException;
}
