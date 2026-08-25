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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.jcr.Value;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("UserServiceImpl")
class UserServiceImplTest {

    @Mock private ResourceResolverFactory resolverFactory;
    @Mock private ResourceResolver        resolver;
    @Mock private JackrabbitSession       jackrabbitSession;
    @Mock private UserManager             userManager;
    @Mock private Group                   agentGroup;

    @InjectMocks
    private UserServiceImpl service;

    @BeforeEach
    void wireSession() throws Exception {
        when(resolverFactory.getServiceResourceResolver(
                Map.of(ResourceResolverFactory.SUBSERVICE, UserServiceImpl.SUBSERVICE)))
                .thenReturn(resolver);
        when(resolver.adaptTo(javax.jcr.Session.class)).thenReturn(jackrabbitSession);
        when(jackrabbitSession.getUserManager()).thenReturn(userManager);
    }

    // -----------------------------------------------------------------------
    // Happy path
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("happy path")
    class HappyPath {

        @Test
        @DisplayName("returns sorted list of enabled non-system users")
        void returnsSortedList() throws Exception {
            User alice = mockUser("alice", "Alice Smith",   "alice@acme.com", false, false);
            User bob   = mockUser("bob",   "Bob Jones",     "bob@acme.com",   false, false);
            User carol = mockUser("carol", "Carol King",    "carol@acme.com", false, false);

            when(userManager.getAuthorizable(UserServiceImpl.TICKET_AGENTS_GROUP)).thenReturn(agentGroup);
            when(agentGroup.isGroup()).thenReturn(true);
            when(agentGroup.getMembers()).thenReturn(iteratorOf(carol, alice, bob));

            List<UserInfo> result = service.listEligibleUsers();

            assertEquals(3, result.size());
            assertEquals("alice", result.get(0).getId());
            assertEquals("bob",   result.get(1).getId());
            assertEquals("carol", result.get(2).getId());
        }

        @Test
        @DisplayName("caps results at MAX_USERS")
        void capsAt100() throws Exception {
            List<Authorizable> many = new java.util.ArrayList<>();
            for (int i = 0; i < UserServiceImpl.MAX_USERS + 10; i++) {
                many.add(mockUser("u" + i, "User " + i, "", false, false));
            }
            when(userManager.getAuthorizable(UserServiceImpl.TICKET_AGENTS_GROUP)).thenReturn(agentGroup);
            when(agentGroup.isGroup()).thenReturn(true);
            when(agentGroup.getMembers()).thenReturn(many.iterator());

            List<UserInfo> result = service.listEligibleUsers();

            assertEquals(UserServiceImpl.MAX_USERS, result.size());
        }
    }

    // -----------------------------------------------------------------------
    // Exclusion rules
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("user exclusion rules")
    class ExclusionRules {

        @Test
        @DisplayName("excludes disabled users")
        void excludesDisabledUsers() throws Exception {
            User disabled = mockUser("disabled", "Disabled User", "", true, false);
            User enabled  = mockUser("enabled",  "Enabled User",  "", false, false);

            when(userManager.getAuthorizable(UserServiceImpl.TICKET_AGENTS_GROUP)).thenReturn(agentGroup);
            when(agentGroup.isGroup()).thenReturn(true);
            when(agentGroup.getMembers()).thenReturn(iteratorOf(disabled, enabled));

            List<UserInfo> result = service.listEligibleUsers();

            assertEquals(1, result.size());
            assertEquals("enabled", result.get(0).getId());
        }

        @Test
        @DisplayName("excludes system users")
        void excludesSystemUsers() throws Exception {
            User system  = mockUser("system", "System User", "", false, true);
            User regular = mockUser("regular", "Regular User", "", false, false);

            when(userManager.getAuthorizable(UserServiceImpl.TICKET_AGENTS_GROUP)).thenReturn(agentGroup);
            when(agentGroup.isGroup()).thenReturn(true);
            when(agentGroup.getMembers()).thenReturn(iteratorOf(system, regular));

            List<UserInfo> result = service.listEligibleUsers();

            assertEquals(1, result.size());
            assertEquals("regular", result.get(0).getId());
        }

        @Test
        @DisplayName("excludes nested groups")
        void excludesNestedGroups() throws Exception {
            Group nestedGroup = mock(Group.class);
            when(nestedGroup.isGroup()).thenReturn(true);

            User realUser = mockUser("real", "Real User", "", false, false);

            when(userManager.getAuthorizable(UserServiceImpl.TICKET_AGENTS_GROUP)).thenReturn(agentGroup);
            when(agentGroup.isGroup()).thenReturn(true);
            when(agentGroup.getMembers()).thenReturn(iteratorOf(nestedGroup, realUser));

            List<UserInfo> result = service.listEligibleUsers();

            assertEquals(1, result.size());
            assertEquals("real", result.get(0).getId());
        }
    }

    // -----------------------------------------------------------------------
    // Edge cases — missing group
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("group not found")
    class GroupNotFound {

        @Test
        @DisplayName("returns empty list when ticket-agents group is absent")
        void returnsEmptyWhenGroupMissing() throws Exception {
            when(userManager.getAuthorizable(UserServiceImpl.TICKET_AGENTS_GROUP)).thenReturn(null);

            List<UserInfo> result = service.listEligibleUsers();

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("returns empty list when ticket-agents resolves to a User, not a Group")
        void returnsEmptyWhenAuthorizableIsNotGroup() throws Exception {
            User notGroup = mockUser("notgroup", "Not A Group", "", false, false);
            when(userManager.getAuthorizable(UserServiceImpl.TICKET_AGENTS_GROUP)).thenReturn(notGroup);

            List<UserInfo> result = service.listEligibleUsers();

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("returns empty list when session is not JackrabbitSession")
        void returnsEmptyWhenSessionNotJackrabbit() throws Exception {
            javax.jcr.Session plainSession = mock(javax.jcr.Session.class);
            when(resolver.adaptTo(javax.jcr.Session.class)).thenReturn(plainSession);

            List<UserInfo> result = service.listEligibleUsers();

            assertTrue(result.isEmpty());
        }
    }

    // -----------------------------------------------------------------------
    // Error propagation
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("error handling")
    class ErrorHandling {

        @Test
        @DisplayName("LoginException is wrapped as INTERNAL_ERROR")
        void loginExceptionWrapped() throws Exception {
            when(resolverFactory.getServiceResourceResolver(anyMap()))
                    .thenThrow(new LoginException("denied"));

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.listEligibleUsers());

            assertEquals(TicketException.INTERNAL_ERROR, ex.getCode());
        }

        @Test
        @DisplayName("RepositoryException is wrapped as INTERNAL_ERROR")
        void repositoryExceptionWrapped() throws Exception {
            when(userManager.getAuthorizable(UserServiceImpl.TICKET_AGENTS_GROUP))
                    .thenThrow(new javax.jcr.RepositoryException("repo error"));

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.listEligibleUsers());

            assertEquals(TicketException.INTERNAL_ERROR, ex.getCode());
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private static <T> Iterator<T> iteratorOf(T... items) {
        return List.of(items).iterator();
    }

    private static User mockUser(String id, String displayName, String email,
                                 boolean disabled, boolean systemUser) throws Exception {
        User user = mock(User.class);
        when(user.isGroup()).thenReturn(false);
        when(user.getID()).thenReturn(id);
        when(user.isDisabled()).thenReturn(disabled);

        if (!disabled) {
            when(user.isSystemUser()).thenReturn(systemUser);
        }

        if (!disabled && !systemUser) {
            Value nameValue = mock(Value.class);
            when(nameValue.getString()).thenReturn(displayName);
            when(user.getProperty("profile/givenName")).thenReturn(new Value[]{nameValue});

            if (email != null && !email.isBlank()) {
                Value emailValue = mock(Value.class);
                when(emailValue.getString()).thenReturn(email);
                when(user.getProperty("profile/email")).thenReturn(new Value[]{emailValue});
            } else {
                when(user.getProperty("profile/email")).thenReturn(null);
            }
        }

        return user;
    }
}
