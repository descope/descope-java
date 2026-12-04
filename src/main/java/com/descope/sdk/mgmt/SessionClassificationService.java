package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.sessionclassification.SessionClassification;
import java.util.List;

// Provides functions for managing session classifications, named sets of session rules for the users assigned to them.
public interface SessionClassificationService {
  /**
   * Get a session classification by name.
   *
   * @param name The session classification name
   * @return The session classification
   * @throws DescopeException in case of errors
   */
  SessionClassification getSessionClassification(String name) throws DescopeException;

  /**
   * Create or update a session classification, by name. On a new name the defaults are applied; on an existing one,
   * fields left unset keep their stored value.
   *
   * @param classification The session classification, with a required name. Set its version to the one it was read
   *     at to reject the update if someone else changed it in the meantime.
   * @return The stored session classification
   * @throws DescopeException in case of errors
   */
  SessionClassification setSessionClassification(SessionClassification classification) throws DescopeException;

  /**
   * Delete a session classification by name. Users assigned to it are left without one.
   *
   * @param name The session classification name
   * @throws DescopeException in case of errors
   */
  void deleteSessionClassification(String name) throws DescopeException;

  /**
   * Load all session classifications in the project.
   *
   * @return The session classifications
   * @throws DescopeException in case of errors
   */
  List<SessionClassification> loadAllSessionClassifications() throws DescopeException;
}
