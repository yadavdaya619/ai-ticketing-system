package com.ttn.ticketing.system.core.service;

import com.ttn.ticketing.system.core.exception.TicketException;
import org.apache.jackrabbit.api.JackrabbitSession;
import org.apache.jackrabbit.api.security.user.Authorizable;
import org.apache.jackrabbit.api.security.user.Group;
import org.apache.jackrabbit.api.security.user.User;
import org.apache.jackrabbit.api.security.user.UserManager;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jcr.RepositoryException;
import javax.jcr.Session;
import javax.jcr.Value;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Resolves eligible ticket assignees from the {@code ticket-agents} AEM group.
 *
 * Uses the {@code ticket-users} subservice (mapped to
 * {@code ai-ticketing-system-ticket-users-reader}) which has jcr:read on
 * /home/groups and /home/users.
 *
 * Rules:
 *   - Skip nested groups (isGroup())
 *   - Skip disabled users (User.isDisabled())
 *   - Skip system users (User.isSystemUser())
 *   - Cap at 100 members
 *   - Sort by display name, case-insensitive
 */
@Component(service = UserService.class)
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    static final String TICKET_AGENTS_GROUP = "ticket-agents";
    static final String SUBSERVICE          = "ticket-users";
    static final int    MAX_USERS           = 100;

    @Reference
    private ResourceResolverFactory resolverFactory;

    @Override
    public List<UserInfo> listEligibleUsers() {
        try (ResourceResolver resolver = resolverFactory.getServiceResourceResolver(
                Map.of(ResourceResolverFactory.SUBSERVICE, SUBSERVICE))) {

            Session session = resolver.adaptTo(Session.class);
            if (!(session instanceof JackrabbitSession jackrabbitSession)) {
                log.warn("Session is not a JackrabbitSession; cannot look up ticket-agents members");
                return Collections.emptyList();
            }

            UserManager userManager = jackrabbitSession.getUserManager();
            Authorizable groupAuth = userManager.getAuthorizable(TICKET_AGENTS_GROUP);
            if (!(groupAuth instanceof Group group)) {
                log.info("Group '{}' not found; returning empty user list", TICKET_AGENTS_GROUP);
                return Collections.emptyList();
            }

            List<UserInfo> users = new ArrayList<>();
            Iterator<Authorizable> members = group.getMembers();
            while (members.hasNext()) {
                Authorizable member = members.next();
                if (member.isGroup()) {
                    continue;
                }
                User user = (User) member;
                if (user.isDisabled() || user.isSystemUser()) {
                    continue;
                }
                users.add(toUserInfo(user));
                if (users.size() >= MAX_USERS) {
                    break;
                }
            }

            users.sort(Comparator.comparing(UserInfo::getName, String.CASE_INSENSITIVE_ORDER));
            return Collections.unmodifiableList(users);

        } catch (LoginException e) {
            log.error("Cannot open service resolver for subservice '{}': {}", SUBSERVICE, e.getMessage(), e);
            throw TicketException.internalError("Cannot access user repository", e);
        } catch (RepositoryException e) {
            log.error("RepositoryException while listing eligible users: {}", e.getMessage(), e);
            throw TicketException.internalError("Failed to list eligible users", e);
        }
    }

    private static UserInfo toUserInfo(User user) throws RepositoryException {
        String id          = user.getID();
        String displayName = getPropertyValue(user, "profile/givenName");
        if (displayName == null || displayName.isBlank()) {
            displayName = getPropertyValue(user, "rep:principalName");
        }
        if (displayName == null || displayName.isBlank()) {
            displayName = id;
        }
        String email = getPropertyValue(user, "profile/email");
        if (email == null) {
            email = "";
        }
        return new UserInfo(id, displayName, email);
    }

    private static String getPropertyValue(User user, String relPath) throws RepositoryException {
        Value[] values = user.getProperty(relPath);
        if (values == null || values.length == 0) {
            return null;
        }
        return values[0].getString();
    }
}
