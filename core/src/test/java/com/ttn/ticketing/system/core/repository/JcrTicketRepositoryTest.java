package com.ttn.ticketing.system.core.repository;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.domain.TicketPriority;
import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.users.TicketAssigneeValidator;
import com.ttn.ticketing.system.core.validation.TicketValidator;
import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.apache.sling.testing.mock.sling.ResourceResolverType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.TICKETS_ROOT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(AemContextExtension.class)
@DisplayName("JCR ticket repository")
class JcrTicketRepositoryTest {

    private static final Instant CREATED_AT = Instant.parse("2026-08-24T10:00:00Z");
    private static final Instant MUTATED_AT = Instant.parse("2026-08-24T11:00:00Z");

    private final AemContext context = new AemContext(ResourceResolverType.RESOURCERESOLVER_MOCK);

    private TicketAssigneeValidator assigneeValidator;
    private JcrTicketRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        context.create().resource(TICKETS_ROOT, "jcr:primaryType", "sling:Folder");

        ResourceResolverFactory resolverFactory = mock(ResourceResolverFactory.class);
        org.apache.sling.api.resource.ResourceResolver spyResolver =
                spy(context.resourceResolver());
        doNothing().when(spyResolver).close();
        when(resolverFactory.getServiceResourceResolver(anyMap()))
                .thenReturn(spyResolver);

        assigneeValidator = mock(TicketAssigneeValidator.class);
        doNothing().when(assigneeValidator).validate(org.mockito.ArgumentMatchers.nullable(String.class));

        repository = new JcrTicketRepository(
                resolverFactory,
                assigneeValidator,
                new TicketValidator(),
                Clock.fixed(MUTATED_AT, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("create maps all fields and persists server-controlled values")
    void createMapsTicket() {
        Ticket created = repository.create(ticket("  Login Failure  ", "daya-user"));

        assertEquals(TicketStatus.OPEN, created.getStatus());
        assertEquals(1L, created.getRevision());
        assertEquals("Login Failure", created.getTitle());
        assertEquals("daya-user", created.getAssignedTo());
        verify(assigneeValidator).validate("daya-user");

        Resource resource = context.resourceResolver().getResource(TICKETS_ROOT + '/' + created.getId());
        assertNotNull(resource);
        assertEquals("login failure", resource.getValueMap().get("titleLower", String.class));
        assertNotNull(resource.getChild("comments"));
    }

    @Test
    @DisplayName("findById maps persisted ticket and invalid IDs return empty")
    void findById() {
        Ticket created = repository.create(ticket("Login Failure", null));

        assertTrue(repository.findById(created.getId()).isPresent());
        assertFalse(repository.findById("not-a-uuid").isPresent());
    }

    @Test
    @DisplayName("field update refreshes titleLower and increments revision")
    void updateFields() {
        Ticket created = repository.create(ticket("Login Failure", null));

        Ticket updated = repository.updateFields(
                created.getId(), 1L, "  Password Reset  ", "Updated description",
                TicketPriority.CRITICAL, "daya-user");

        assertEquals("Password Reset", updated.getTitle());
        assertEquals(TicketPriority.CRITICAL, updated.getPriority());
        assertEquals(2L, updated.getRevision());
        assertEquals(MUTATED_AT, updated.getUpdatedAt());

        Resource resource = context.resourceResolver().getResource(TICKETS_ROOT + '/' + created.getId());
        assertEquals("password reset", resource.getValueMap().get("titleLower", String.class));
    }

    @Test
    @DisplayName("null assignee removes the persisted property")
    void updateUnassignsTicket() {
        Ticket created = repository.create(ticket("Login Failure", "daya-user"));

        Ticket updated = repository.updateFields(
                created.getId(), 1L, created.getTitle(), created.getDescription(),
                created.getPriority(), null);

        assertEquals(null, updated.getAssignedTo());
        Resource resource = context.resourceResolver().getResource(TICKETS_ROOT + '/' + created.getId());
        assertFalse(resource.getValueMap().containsKey("assignedTo"));
    }

    @Test
    @DisplayName("stale field update returns a conflict without changing data")
    void staleRevisionConflicts() {
        Ticket created = repository.create(ticket("Original", null));

        TicketException exception = assertThrows(TicketException.class,
                () -> repository.updateFields(
                        created.getId(), 99L, "Changed", created.getDescription(),
                        created.getPriority(), null));

        assertEquals(TicketException.TICKET_VERSION_CONFLICT, exception.getCode());
        assertEquals(409, exception.getHttpStatus());
        assertEquals("Original", repository.findById(created.getId()).orElseThrow().getTitle());
    }

    @Test
    @DisplayName("status mutation increments revision")
    void updateStatus() {
        Ticket created = repository.create(ticket("Login Failure", null));

        Ticket updated = repository.updateStatus(
                created.getId(), created.getRevision(), TicketStatus.IN_PROGRESS);

        assertEquals(TicketStatus.IN_PROGRESS, updated.getStatus());
        assertEquals(2L, updated.getRevision());
    }

    @Test
    @DisplayName("missing mutation target returns TICKET_NOT_FOUND")
    void missingTicket() {
        String id = UUID.randomUUID().toString();

        TicketException exception = assertThrows(TicketException.class,
                () -> repository.updateStatus(id, 1L, TicketStatus.IN_PROGRESS));

        assertEquals(TicketException.TICKET_NOT_FOUND, exception.getCode());
        assertEquals(404, exception.getHttpStatus());
    }

    @Test
    @DisplayName("comment is stored below its ticket and increments ticket revision")
    void addAndListComment() {
        Ticket created = repository.create(ticket("Login Failure", null));
        Comment comment = new Comment(
                UUID.randomUUID().toString(), created.getId(), "  Reproduced.  ",
                "admin", CREATED_AT.plusSeconds(30));

        Comment saved = repository.addComment(comment, 1L);

        assertEquals("Reproduced.", saved.getMessage());
        assertEquals(1, repository.listComments(created.getId()).size());
        assertEquals(2L, repository.findById(created.getId()).orElseThrow().getRevision());
    }

    @Test
    @DisplayName("stale comment request creates no comment")
    void staleCommentConflicts() {
        Ticket created = repository.create(ticket("Login Failure", null));
        Comment comment = new Comment(
                UUID.randomUUID().toString(), created.getId(), "Reproduced.",
                "admin", CREATED_AT.plusSeconds(30));

        TicketException exception = assertThrows(
                TicketException.class, () -> repository.addComment(comment, 9L));

        assertEquals(TicketException.TICKET_VERSION_CONFLICT, exception.getCode());
        assertTrue(repository.listComments(created.getId()).isEmpty());
    }

    @Test
    @DisplayName("page size above 50 is rejected before querying")
    void pageSizeIsBounded() {
        TicketException exception = assertThrows(TicketException.class,
                () -> new TicketSearchCriteria(null, null, 1, 51));

        assertEquals(TicketException.PAGE_SIZE_EXCEEDED, exception.getCode());
    }

    private Ticket ticket(String title, String assignedTo) {
        return Ticket.builder()
                .id(UUID.randomUUID().toString())
                .title(title)
                .description("Login is unavailable.")
                .priority(TicketPriority.HIGH)
                .status(TicketStatus.RESOLVED)
                .assignedTo(assignedTo)
                .createdBy("admin")
                .createdAt(CREATED_AT)
                .updatedAt(CREATED_AT)
                .revision(99L)
                .build();
    }
}
