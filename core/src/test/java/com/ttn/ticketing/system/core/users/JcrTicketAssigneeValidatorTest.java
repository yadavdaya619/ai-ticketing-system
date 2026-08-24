package com.ttn.ticketing.system.core.users;

import com.ttn.ticketing.system.core.exception.TicketException;
import org.apache.jackrabbit.api.security.user.Group;
import org.apache.jackrabbit.api.security.user.User;
import org.apache.jackrabbit.api.security.user.UserManager;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("JCR ticket assignee validator")
class JcrTicketAssigneeValidatorTest {

    private ResourceResolverFactory resolverFactory;
    private ResourceResolver resolver;
    private UserManager userManager;
    private Group ticketAgents;
    private JcrTicketAssigneeValidator validator;

    @BeforeEach
    void setUp() throws Exception {
        resolverFactory = mock(ResourceResolverFactory.class);
        resolver = mock(ResourceResolver.class);
        userManager = mock(UserManager.class);
        ticketAgents = mock(Group.class);

        when(resolverFactory.getServiceResourceResolver(anyMap())).thenReturn(resolver);
        when(resolver.adaptTo(UserManager.class)).thenReturn(userManager);
        when(userManager.getAuthorizable("ticket-agents")).thenReturn(ticketAgents);

        validator = new JcrTicketAssigneeValidator(resolverFactory);
    }

    @Test
    @DisplayName("null means unassigned and needs no repository lookup")
    void nullAssigneeIsAllowed() throws Exception {
        assertDoesNotThrow(() -> validator.validate(null));

        verify(resolverFactory, never()).getServiceResourceResolver(anyMap());
    }

    @Test
    @DisplayName("enabled non-system group member is eligible")
    void groupMemberIsEligible() throws Exception {
        User user = user("daya-user", false, false, true);

        assertDoesNotThrow(() -> validator.validate("daya-user"));
        verify(ticketAgents).isMember(user);
    }

    @Test
    @DisplayName("user outside ticket-agents is rejected")
    void nonMemberIsRejected() throws Exception {
        user("outsider", false, false, false);

        assertInvalidAssignee("outsider");
    }

    @Test
    @DisplayName("disabled group member is rejected")
    void disabledUserIsRejected() throws Exception {
        user("disabled-user", true, false, true);

        assertInvalidAssignee("disabled-user");
    }

    @Test
    @DisplayName("system user is rejected")
    void systemUserIsRejected() throws Exception {
        user("service-user", false, true, true);

        assertInvalidAssignee("service-user");
    }

    @Test
    @DisplayName("unknown user is rejected")
    void unknownUserIsRejected() {
        assertInvalidAssignee("missing-user");
    }

    @Test
    @DisplayName("missing ticket-agents group rejects the user")
    void missingGroupIsRejected() throws Exception {
        User user = user("daya-user", false, false, true);
        when(userManager.getAuthorizable("ticket-agents")).thenReturn(null);

        assertInvalidAssignee("daya-user");
        verify(ticketAgents, never()).isMember(user);
    }

    private User user(String id, boolean disabled, boolean system, boolean member)
            throws Exception {
        User user = mock(User.class);
        when(userManager.getAuthorizable(id)).thenReturn(user);
        when(user.isDisabled()).thenReturn(disabled);
        when(user.isSystemUser()).thenReturn(system);
        when(ticketAgents.isMember(user)).thenReturn(member);
        return user;
    }

    private void assertInvalidAssignee(String id) {
        TicketException exception = assertThrows(
                TicketException.class, () -> validator.validate(id));
        assertEquals(TicketException.INVALID_ASSIGNEE, exception.getCode());
        assertEquals(400, exception.getHttpStatus());
    }
}
