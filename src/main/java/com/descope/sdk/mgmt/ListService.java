package com.descope.sdk.mgmt;

import com.descope.enums.ListType;
import com.descope.exception.DescopeException;
import com.descope.model.list.DescopeList;
import java.util.List;

// Provides functions for managing lists of IPs, texts or JSON data.
public interface ListService {
  /**
   * Create a new list.
   *
   * @param name The list name, unique in the project
   * @param description Optional list description
   * @param type Optional list type: {@link ListType#TEXTS}, {@link ListType#IPS} or {@link ListType#JSON}
   * @param data Optional list data: a list of strings for texts and ips lists, an object for json lists
   * @return The created list
   * @throws DescopeException in case of errors
   */
  DescopeList createList(String name, String description, ListType type, Object data) throws DescopeException;

  /**
   * Update an existing list. All fields override the stored list.
   *
   * @param id The list ID
   * @param name Optional list name
   * @param description Optional list description
   * @param type Optional list type
   * @param data Optional list data: a list of strings for texts and ips lists, an object for json lists
   * @return The updated list
   * @throws DescopeException in case of errors
   */
  DescopeList updateList(String id, String name, String description, ListType type, Object data)
      throws DescopeException;

  /**
   * Delete a list by ID. This action is irreversible.
   *
   * @param id The list ID
   * @throws DescopeException in case of errors
   */
  void deleteList(String id) throws DescopeException;

  /**
   * Load a list by ID.
   *
   * @param id The list ID
   * @return The list
   * @throws DescopeException in case of errors
   */
  DescopeList loadList(String id) throws DescopeException;

  /**
   * Load a list by name.
   *
   * @param name The list name
   * @return The list
   * @throws DescopeException in case of errors
   */
  DescopeList loadListByName(String name) throws DescopeException;

  /**
   * Load all lists in the project.
   *
   * @return The lists
   * @throws DescopeException in case of errors
   */
  List<DescopeList> loadAllLists() throws DescopeException;

  /**
   * Import lists, creating or updating them by their ID.
   *
   * @param lists The lists to import, each with a required name
   * @throws DescopeException in case of errors
   */
  void importLists(List<DescopeList> lists) throws DescopeException;

  /**
   * Add IPs to an ips list. Duplicates are ignored, and new IPs are appended.
   *
   * @param id The list ID
   * @param ips At least one IP
   * @throws DescopeException in case of errors
   */
  void addIps(String id, List<String> ips) throws DescopeException;

  /**
   * Remove IPs from an ips list. IPs that are not in the list are ignored.
   *
   * @param id The list ID
   * @param ips At least one IP
   * @throws DescopeException in case of errors
   */
  void removeIps(String id, List<String> ips) throws DescopeException;

  /**
   * Check whether an IP is in an ips list.
   *
   * @param id The list ID
   * @param ip The IP to check
   * @return true if the IP is in the list
   * @throws DescopeException in case of errors
   */
  boolean checkIp(String id, String ip) throws DescopeException;

  /**
   * Add texts to a texts list. Duplicates are ignored, and new texts are appended.
   *
   * @param id The list ID
   * @param texts At least one text
   * @throws DescopeException in case of errors
   */
  void addTexts(String id, List<String> texts) throws DescopeException;

  /**
   * Remove texts from a texts list. Texts that are not in the list are ignored.
   *
   * @param id The list ID
   * @param texts At least one text
   * @throws DescopeException in case of errors
   */
  void removeTexts(String id, List<String> texts) throws DescopeException;

  /**
   * Check whether a text is in a texts list.
   *
   * @param id The list ID
   * @param text The text to check
   * @return true if the text is in the list
   * @throws DescopeException in case of errors
   */
  boolean checkText(String id, String text) throws DescopeException;

  /**
   * Check whether several texts are in a texts list.
   *
   * @param id The list ID
   * @param texts Up to 100 non-empty texts to check
   * @param matchAll Optional; when true, the result is true only if every text is in the list, otherwise if any is
   * @return true if the texts are in the list, as matchAll sets
   * @throws DescopeException in case of errors
   */
  boolean checkTexts(String id, List<String> texts, Boolean matchAll) throws DescopeException;

  /**
   * Clear a list's data, keeping its name, description and type.
   *
   * @param id The list ID
   * @throws DescopeException in case of errors
   */
  void clearList(String id) throws DescopeException;
}
