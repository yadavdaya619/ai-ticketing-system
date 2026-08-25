package com.ttn.ticketing.system.core.service;

import java.util.List;

/**
 * Returns eligible ticket assignees from the {@code ticket-agents} AEM group.
 *
 * Results are sorted by display name and capped at 100.
 * Disabled and system users are excluded.
 */
public interface UserService {

    /**
     * Returns up to 100 enabled, non-system members of the {@code ticket-agents} group,
     * sorted by display name case-insensitively.
     *
     * @return immutable list; empty if the group does not exist or has no eligible members
     */
    List<UserInfo> listEligibleUsers();
}
