package com.ttn.ticketing.system.core.users;

import com.ttn.ticketing.system.core.exception.TicketException;
import org.apache.jackrabbit.api.security.user.Authorizable;
import org.apache.jackrabbit.api.security.user.Group;
import org.apache.jackrabbit.api.security.user.User;
import org.apache.jackrabbit.api.security.user.UserManager;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import javax.jcr.RepositoryException;
import java.util.Collections;

/**
 * Resolves assignees by ID and checks membership without traversing the user tree.
 */
@Component(service = TicketAssigneeValidator.class)
public class JcrTicketAssigneeValidator implements TicketAssigneeValidator {

    static final String SUBSERVICE_TICKET_USERS = "ticket-users";
    static final String TICKET_AGENTS_GROUP = "ticket-agents";

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private ResourceResolverFactory resolverFactory;

    public JcrTicketAssigneeValidator() {
        // OSGi DS
    }

    JcrTicketAssigneeValidator(ResourceResolverFactory resolverFactory) {
        this.resolverFactory = resolverFactory;
    }

    @Override
    public void validate(String userId) {
        if (userId == null) {
            return;
        }

        try (ResourceResolver resolver = resolverFactory.getServiceResourceResolver(
                Collections.singletonMap(ResourceResolverFactory.SUBSERVICE, SUBSERVICE_TICKET_USERS))) {
            UserManager userManager = resolver.adaptTo(UserManager.class);
            if (userManager == null || !isEligible(userManager, userId)) {
                throw TicketException.invalidAssignee(userId);
            }
        } catch (LoginException | RepositoryException e) {
            throw TicketException.internalError("Unable to validate ticket assignee.", e);
        }
    }

    private boolean isEligible(UserManager userManager, String userId) throws RepositoryException {
        Authorizable authorizable = userManager.getAuthorizable(userId);
        Authorizable groupAuthorizable = userManager.getAuthorizable(TICKET_AGENTS_GROUP);
        if (!(authorizable instanceof User user) || !(groupAuthorizable instanceof Group group)) {
            return false;
        }
        return !user.isDisabled() && !user.isSystemUser() && group.isMember(user);
    }
}
