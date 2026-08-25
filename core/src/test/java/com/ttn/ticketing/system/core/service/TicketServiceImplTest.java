package com.ttn.ticketing.system.core.service;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.domain.PagedResult;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.domain.TicketPriority;
import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.policy.TicketTransitionPolicy;
import com.ttn.ticketing.system.core.repository.TicketRepository;
import com.ttn.ticketing.system.core.repository.TicketSearchCriteria;
import com.ttn.ticketing.system.core.users.TicketAssigneeValidator;
import com.ttn.ticketing.system.core.validation.TicketValidator;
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

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("TicketServiceImpl")
class TicketServiceImplTest {

    @Mock private TicketRepository     repository;
    @Mock private TicketTransitionPolicy transitionPolicy;
    @Mock private TicketValidator      validator;
    @Mock private TicketAssigneeValidator assigneeValidator;

    @InjectMocks
    private TicketServiceImpl service;

    // Shared helpers
    private static Ticket buildTicket(String id, TicketStatus status) {
        return Ticket.builder()
                .id(id)
                .title("Test ticket")
                .description("Description")
                .priority(TicketPriority.MEDIUM)
                .status(status)
                .createdBy("admin")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .revision(1L)
                .build();
    }

    @Nested
    @DisplayName("createTicket")
    class CreateTicket {

        @BeforeEach
        void setupValidValidator() {
            when(validator.validateCreate(any(), any(), any(), any()))
                    .thenReturn(com.ttn.ticketing.system.core.validation.ValidationResult.ok());
        }

        @Test
        @DisplayName("creates ticket with OPEN status and revision 1")
        void createSucceeds() {
            Ticket saved = buildTicket("uuid-1", TicketStatus.OPEN);
            when(repository.create(any())).thenReturn(saved);

            Ticket result = service.createTicket("admin", "Test ticket", "Description", "MEDIUM", null);

            assertNotNull(result);
            assertEquals("uuid-1", result.getId());
            verify(repository).create(argThat(t ->
                    t.getStatus() == TicketStatus.OPEN
                    && t.getRevision() == 1L
                    && "admin".equals(t.getCreatedBy())));
        }

        @Test
        @DisplayName("validates assignee when provided")
        void createValidatesAssignee() {
            Ticket saved = buildTicket("uuid-2", TicketStatus.OPEN);
            when(repository.create(any())).thenReturn(saved);

            service.createTicket("admin", "Test", "Desc", "HIGH", "daya-user");

            verify(assigneeValidator).validate("daya-user");
        }

        @Test
        @DisplayName("VALIDATION_FAILED propagates from field validation")
        void createValidationFails() {
            when(validator.validateCreate(any(), any(), any(), any()))
                    .thenReturn(validationResult("title", "Title is required."));

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.createTicket("admin", "", "Desc", "LOW", null));

            assertEquals(TicketException.VALIDATION_FAILED, ex.getCode());
            assertTrue(ex.getFieldErrors().containsKey("title"));
        }

        @Test
        @DisplayName("INVALID_ASSIGNEE propagates from assignee validator")
        void createInvalidAssignee() {
            doThrow(TicketException.invalidAssignee("unknown-user"))
                    .when(assigneeValidator).validate("unknown-user");

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.createTicket("admin", "T", "D", "LOW", "unknown-user"));

            assertEquals(TicketException.INVALID_ASSIGNEE, ex.getCode());
        }

        @Test
        @DisplayName("repository failure is wrapped as INTERNAL_ERROR")
        void createRepositoryError() {
            when(repository.create(any())).thenThrow(new RuntimeException("DB down"));

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.createTicket("admin", "T", "D", "LOW", null));

            assertEquals(TicketException.INTERNAL_ERROR, ex.getCode());
        }
    }

    @Nested
    @DisplayName("getTicket")
    class GetTicket {

        @Test
        @DisplayName("returns ticket when found")
        void getTicketFound() {
            when(repository.findById("t1")).thenReturn(Optional.of(buildTicket("t1", TicketStatus.OPEN)));

            Ticket result = service.getTicket("t1");

            assertEquals("t1", result.getId());
        }

        @Test
        @DisplayName("throws TICKET_NOT_FOUND when ticket is missing")
        void getTicketNotFound() {
            when(repository.findById("missing")).thenReturn(Optional.empty());

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.getTicket("missing"));

            assertEquals(TicketException.TICKET_NOT_FOUND, ex.getCode());
            assertEquals(404, ex.getHttpStatus());
        }
    }

    @Nested
    @DisplayName("updateTicket")
    class UpdateTicket {

        @BeforeEach
        void setupValidValidator() {
            when(validator.validateUpdate(any(), any(), any(), any()))
                    .thenReturn(com.ttn.ticketing.system.core.validation.ValidationResult.ok());
        }

        @Test
        @DisplayName("delegates to repository on valid open ticket")
        void updateSucceeds() {
            Ticket open = buildTicket("t1", TicketStatus.OPEN);
            when(repository.findById("t1")).thenReturn(Optional.of(open));
            when(repository.updateFields(eq("t1"), eq(1L), any(), any(), any(), any()))
                    .thenReturn(open);

            service.updateTicket("t1", 1L, "New title", "New desc", "HIGH", null);

            verify(repository).updateFields(eq("t1"), eq(1L), eq("New title"), eq("New desc"),
                    eq(TicketPriority.HIGH), isNull());
        }

        @Test
        @DisplayName("TICKET_READ_ONLY thrown for CLOSED ticket")
        void updateClosedTicketRejected() {
            Ticket closed = buildTicket("t1", TicketStatus.CLOSED);
            when(repository.findById("t1")).thenReturn(Optional.of(closed));
            doThrow(TicketException.ticketReadOnly("t1"))
                    .when(transitionPolicy).assertCanUpdateFields(TicketStatus.CLOSED, "t1");

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.updateTicket("t1", 1L, "X", "Y", "LOW", null));

            assertEquals(TicketException.TICKET_READ_ONLY, ex.getCode());
        }

        @Test
        @DisplayName("TICKET_READ_ONLY thrown for CANCELLED ticket")
        void updateCancelledTicketRejected() {
            Ticket cancelled = buildTicket("t1", TicketStatus.CANCELLED);
            when(repository.findById("t1")).thenReturn(Optional.of(cancelled));
            doThrow(TicketException.ticketReadOnly("t1"))
                    .when(transitionPolicy).assertCanUpdateFields(TicketStatus.CANCELLED, "t1");

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.updateTicket("t1", 1L, "X", "Y", "LOW", null));

            assertEquals(TicketException.TICKET_READ_ONLY, ex.getCode());
        }

        @Test
        @DisplayName("TICKET_VERSION_CONFLICT propagated from repository")
        void updateVersionConflict() {
            Ticket open = buildTicket("t1", TicketStatus.OPEN);
            when(repository.findById("t1")).thenReturn(Optional.of(open));
            when(repository.updateFields(any(), anyLong(), any(), any(), any(), any()))
                    .thenThrow(TicketException.versionConflict("t1"));

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.updateTicket("t1", 99L, "T", "D", "LOW", null));

            assertEquals(TicketException.TICKET_VERSION_CONFLICT, ex.getCode());
            assertEquals(409, ex.getHttpStatus());
        }
    }

    @Nested
    @DisplayName("transitionStatus")
    class TransitionStatusTests {

        @Test
        @DisplayName("valid transition delegates to repository")
        void transitionSucceeds() {
            Ticket open = buildTicket("t1", TicketStatus.OPEN);
            Ticket inProgress = buildTicket("t1", TicketStatus.IN_PROGRESS);
            when(repository.findById("t1")).thenReturn(Optional.of(open));
            when(repository.updateStatus("t1", 1L, TicketStatus.IN_PROGRESS))
                    .thenReturn(inProgress);

            Ticket result = service.transitionStatus("t1", 1L, "IN_PROGRESS");

            assertEquals(TicketStatus.IN_PROGRESS, result.getStatus());
        }

        @Test
        @DisplayName("invalid status string throws VALIDATION_FAILED")
        void invalidStatusString() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> service.transitionStatus("t1", 1L, "BOGUS_STATUS"));

            assertEquals(TicketException.VALIDATION_FAILED, ex.getCode());
        }

        @Test
        @DisplayName("null status string throws VALIDATION_FAILED")
        void nullStatusString() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> service.transitionStatus("t1", 1L, null));

            assertEquals(TicketException.VALIDATION_FAILED, ex.getCode());
        }

        @Test
        @DisplayName("INVALID_TRANSITION propagated from policy")
        void invalidTransitionFromPolicy() {
            Ticket closed = buildTicket("t1", TicketStatus.CLOSED);
            when(repository.findById("t1")).thenReturn(Optional.of(closed));
            doThrow(TicketException.invalidTransition(TicketStatus.CLOSED, TicketStatus.OPEN))
                    .when(transitionPolicy)
                    .assertTransitionAllowed(TicketStatus.CLOSED, TicketStatus.OPEN);

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.transitionStatus("t1", 1L, "OPEN"));

            assertEquals(TicketException.INVALID_TRANSITION, ex.getCode());
        }
    }

    @Nested
    @DisplayName("searchTickets")
    class SearchTicketsTests {

        @Test
        @DisplayName("delegates to repository and returns results")
        void searchDelegatesToRepository() {
            when(validator.validateSearch(any(), any(), anyInt(), anyInt()))
                    .thenReturn(com.ttn.ticketing.system.core.validation.ValidationResult.ok());
            PagedResult<Ticket> page = new PagedResult<>(Collections.emptyList(), 1, 20, false);
            when(repository.search(any(TicketSearchCriteria.class))).thenReturn(page);

            PagedResult<Ticket> result = service.searchTickets(null, null, 1, 20);

            assertFalse(result.isHasMore());
            verify(repository).search(any(TicketSearchCriteria.class));
        }

        @Test
        @DisplayName("VALIDATION_FAILED for invalid search params")
        void searchValidationFails() {
            when(validator.validateSearch(any(), any(), anyInt(), anyInt()))
                    .thenReturn(validationResult("pageSize", "Page size must be between 1 and 50."));

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.searchTickets(null, null, 1, 100));

            assertEquals(TicketException.VALIDATION_FAILED, ex.getCode());
        }
    }

    @Nested
    @DisplayName("addComment")
    class AddCommentTests {

        @Test
        @DisplayName("adds comment on OPEN ticket")
        void addCommentSucceeds() {
            Ticket open = buildTicket("t1", TicketStatus.OPEN);
            when(repository.findById("t1")).thenReturn(Optional.of(open));
            when(validator.validateComment(any()))
                    .thenReturn(com.ttn.ticketing.system.core.validation.ValidationResult.ok());
            Comment comment = new Comment("c1", "t1", "Good ticket", "admin", Instant.now());
            when(repository.addComment(any(Comment.class), eq(1L))).thenReturn(comment);

            Comment result = service.addComment("t1", "Good ticket", "admin");

            assertEquals("c1", result.getId());
            verify(repository).addComment(
                    argThat(c -> "t1".equals(c.getTicketId()) && "Good ticket".equals(c.getMessage())),
                    eq(1L));
        }

        @Test
        @DisplayName("COMMENT_NOT_ALLOWED thrown for CANCELLED ticket")
        void addCommentCancelledRejected() {
            Ticket cancelled = buildTicket("t1", TicketStatus.CANCELLED);
            when(repository.findById("t1")).thenReturn(Optional.of(cancelled));
            doThrow(TicketException.commentNotAllowed("t1"))
                    .when(transitionPolicy).assertCanAddComment(TicketStatus.CANCELLED, "t1");

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.addComment("t1", "msg", "admin"));

            assertEquals(TicketException.COMMENT_NOT_ALLOWED, ex.getCode());
        }

        @Test
        @DisplayName("VALIDATION_FAILED for empty comment message")
        void addCommentEmptyMessage() {
            Ticket open = buildTicket("t1", TicketStatus.OPEN);
            when(repository.findById("t1")).thenReturn(Optional.of(open));
            when(validator.validateComment(any()))
                    .thenReturn(validationResult("message", "Comment message is required."));

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.addComment("t1", "", "admin"));

            assertEquals(TicketException.VALIDATION_FAILED, ex.getCode());
        }

        @Test
        @DisplayName("TICKET_VERSION_CONFLICT propagated from repository")
        void addCommentVersionConflict() {
            Ticket open = buildTicket("t1", TicketStatus.OPEN);
            when(repository.findById("t1")).thenReturn(Optional.of(open));
            when(validator.validateComment(any()))
                    .thenReturn(com.ttn.ticketing.system.core.validation.ValidationResult.ok());
            when(repository.addComment(any(), anyLong()))
                    .thenThrow(TicketException.versionConflict("t1"));

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.addComment("t1", "msg", "admin"));

            assertEquals(TicketException.TICKET_VERSION_CONFLICT, ex.getCode());
        }
    }

    @Nested
    @DisplayName("listComments")
    class ListCommentsTests {

        @Test
        @DisplayName("returns comments for existing ticket")
        void listCommentsSucceeds() {
            when(repository.findById("t1")).thenReturn(
                    Optional.of(buildTicket("t1", TicketStatus.OPEN)));
            List<Comment> comments = List.of(
                    new Comment("c1", "t1", "First", "admin", Instant.now()));
            when(repository.listComments("t1")).thenReturn(comments);

            List<Comment> result = service.listComments("t1");

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("TICKET_NOT_FOUND thrown when ticket is missing")
        void listCommentsTicketNotFound() {
            when(repository.findById("missing")).thenReturn(Optional.empty());

            TicketException ex = assertThrows(TicketException.class,
                    () -> service.listComments("missing"));

            assertEquals(TicketException.TICKET_NOT_FOUND, ex.getCode());
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static com.ttn.ticketing.system.core.validation.ValidationResult validationResult(
            String field, String message) {
        return com.ttn.ticketing.system.core.validation.ValidationResult.builder()
                .error(field, message)
                .build();
    }
}
