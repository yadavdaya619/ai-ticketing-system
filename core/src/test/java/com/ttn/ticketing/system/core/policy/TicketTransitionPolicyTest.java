package com.ttn.ticketing.system.core.policy;

import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TicketTransitionPolicy")
class TicketTransitionPolicyTest {

    private TicketTransitionPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new TicketTransitionPolicy();
    }

    // -----------------------------------------------------------------------
    // Valid transitions
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Allowed transitions")
    class AllowedTransitions {

        @Test
        @DisplayName("OPEN → IN_PROGRESS is allowed")
        void openToInProgress() {
            assertTrue(policy.isTransitionAllowed(TicketStatus.OPEN, TicketStatus.IN_PROGRESS));
        }

        @Test
        @DisplayName("OPEN → CANCELLED is allowed")
        void openToCancelled() {
            assertTrue(policy.isTransitionAllowed(TicketStatus.OPEN, TicketStatus.CANCELLED));
        }

        @Test
        @DisplayName("IN_PROGRESS → RESOLVED is allowed")
        void inProgressToResolved() {
            assertTrue(policy.isTransitionAllowed(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED));
        }

        @Test
        @DisplayName("IN_PROGRESS → CANCELLED is allowed")
        void inProgressToCancelled() {
            assertTrue(policy.isTransitionAllowed(TicketStatus.IN_PROGRESS, TicketStatus.CANCELLED));
        }

        @Test
        @DisplayName("RESOLVED → CLOSED is allowed")
        void resolvedToClosed() {
            assertTrue(policy.isTransitionAllowed(TicketStatus.RESOLVED, TicketStatus.CLOSED));
        }
    }

    // -----------------------------------------------------------------------
    // Invalid transitions
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Disallowed transitions")
    class DisallowedTransitions {

        @ParameterizedTest(name = "{0} → {1} must be rejected")
        @CsvSource({
                "OPEN,        RESOLVED",
                "OPEN,        CLOSED",
                "IN_PROGRESS, OPEN",
                "IN_PROGRESS, CLOSED",
                "RESOLVED,    OPEN",
                "RESOLVED,    IN_PROGRESS",
                "RESOLVED,    CANCELLED",
        })
        void invalidTransitions(String from, String to) {
            TicketStatus fromStatus = TicketStatus.valueOf(from.trim());
            TicketStatus toStatus   = TicketStatus.valueOf(to.trim());
            assertFalse(policy.isTransitionAllowed(fromStatus, toStatus));
        }
    }

    // -----------------------------------------------------------------------
    // Terminal states — CLOSED and CANCELLED have no valid outgoing transitions
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Terminal states")
    class TerminalStates {

        @ParameterizedTest(name = "CLOSED → {0} must be rejected")
        @CsvSource({"OPEN", "IN_PROGRESS", "RESOLVED", "CANCELLED", "CLOSED"})
        void closedIsTerminal(String to) {
            assertFalse(policy.isTransitionAllowed(TicketStatus.CLOSED, TicketStatus.valueOf(to)));
        }

        @ParameterizedTest(name = "CANCELLED → {0} must be rejected")
        @CsvSource({"OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED", "CANCELLED"})
        void cancelledIsTerminal(String to) {
            assertFalse(policy.isTransitionAllowed(TicketStatus.CANCELLED, TicketStatus.valueOf(to)));
        }

        @Test
        @DisplayName("allowedTransitions returns empty set for CLOSED")
        void allowedTransitionsEmptyForClosed() {
            Set<TicketStatus> allowed = policy.allowedTransitions(TicketStatus.CLOSED);
            assertTrue(allowed.isEmpty());
        }

        @Test
        @DisplayName("allowedTransitions returns empty set for CANCELLED")
        void allowedTransitionsEmptyForCancelled() {
            Set<TicketStatus> allowed = policy.allowedTransitions(TicketStatus.CANCELLED);
            assertTrue(allowed.isEmpty());
        }
    }

    // -----------------------------------------------------------------------
    // Same-status transitions are not allowed
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Same-status transitions")
    class SameStatusTransitions {

        @ParameterizedTest(name = "{0} → {0} must be rejected")
        @CsvSource({"OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED", "CANCELLED"})
        void sameStatusRejected(String status) {
            TicketStatus s = TicketStatus.valueOf(status);
            assertFalse(policy.isTransitionAllowed(s, s));
        }
    }

    // -----------------------------------------------------------------------
    // Null argument handling
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Null argument handling")
    class NullHandling {

        @Test
        @DisplayName("isTransitionAllowed throws NullPointerException for null 'from'")
        void nullFrom() {
            assertThrows(NullPointerException.class,
                    () -> policy.isTransitionAllowed(null, TicketStatus.OPEN));
        }

        @Test
        @DisplayName("isTransitionAllowed throws NullPointerException for null 'to'")
        void nullTo() {
            assertThrows(NullPointerException.class,
                    () -> policy.isTransitionAllowed(TicketStatus.OPEN, null));
        }

        @Test
        @DisplayName("canUpdateFields throws NullPointerException for null status")
        void canUpdateFieldsNull() {
            assertThrows(NullPointerException.class, () -> policy.canUpdateFields(null));
        }

        @Test
        @DisplayName("canAddComment throws NullPointerException for null status")
        void canAddCommentNull() {
            assertThrows(NullPointerException.class, () -> policy.canAddComment(null));
        }
    }

    // -----------------------------------------------------------------------
    // assertTransitionAllowed — throws TicketException on invalid transition
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("assertTransitionAllowed")
    class AssertTransitionAllowed {

        @Test
        @DisplayName("Does not throw for a valid transition")
        void doesNotThrowOnValid() {
            assertDoesNotThrow(
                    () -> policy.assertTransitionAllowed(TicketStatus.OPEN, TicketStatus.IN_PROGRESS));
        }

        @Test
        @DisplayName("Throws INVALID_TRANSITION for a disallowed transition")
        void throwsOnInvalid() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> policy.assertTransitionAllowed(TicketStatus.OPEN, TicketStatus.RESOLVED));
            assertEquals(TicketException.INVALID_TRANSITION, ex.getCode());
            assertEquals(400, ex.getHttpStatus());
        }
    }

    // -----------------------------------------------------------------------
    // canUpdateFields — true for non-terminal, false for CLOSED / CANCELLED
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("canUpdateFields")
    class CanUpdateFields {

        @ParameterizedTest(name = "{0} permits field updates")
        @CsvSource({"OPEN", "IN_PROGRESS", "RESOLVED"})
        void allowedStatuses(String status) {
            assertTrue(policy.canUpdateFields(TicketStatus.valueOf(status)));
        }

        @ParameterizedTest(name = "{0} forbids field updates")
        @CsvSource({"CLOSED", "CANCELLED"})
        void forbiddenStatuses(String status) {
            assertFalse(policy.canUpdateFields(TicketStatus.valueOf(status)));
        }

        @Test
        @DisplayName("assertCanUpdateFields throws TICKET_READ_ONLY for CLOSED")
        void assertThrowsForClosed() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> policy.assertCanUpdateFields(TicketStatus.CLOSED, "ticket-1"));
            assertEquals(TicketException.TICKET_READ_ONLY, ex.getCode());
            assertEquals(400, ex.getHttpStatus());
        }

        @Test
        @DisplayName("assertCanUpdateFields throws TICKET_READ_ONLY for CANCELLED")
        void assertThrowsForCancelled() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> policy.assertCanUpdateFields(TicketStatus.CANCELLED, "ticket-1"));
            assertEquals(TicketException.TICKET_READ_ONLY, ex.getCode());
        }

        @Test
        @DisplayName("assertCanUpdateFields does not throw for OPEN")
        void assertDoesNotThrowForOpen() {
            assertDoesNotThrow(
                    () -> policy.assertCanUpdateFields(TicketStatus.OPEN, "ticket-1"));
        }
    }

    // -----------------------------------------------------------------------
    // canAddComment — allowed for all except CANCELLED
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("canAddComment")
    class CanAddComment {

        @ParameterizedTest(name = "{0} allows comments")
        @CsvSource({"OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED"})
        void allowedStatuses(String status) {
            assertTrue(policy.canAddComment(TicketStatus.valueOf(status)));
        }

        @Test
        @DisplayName("CANCELLED forbids comments")
        void cancelledForbidsComments() {
            assertFalse(policy.canAddComment(TicketStatus.CANCELLED));
        }

        @Test
        @DisplayName("assertCanAddComment throws COMMENT_NOT_ALLOWED for CANCELLED")
        void assertThrowsForCancelled() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> policy.assertCanAddComment(TicketStatus.CANCELLED, "ticket-1"));
            assertEquals(TicketException.COMMENT_NOT_ALLOWED, ex.getCode());
            assertEquals(400, ex.getHttpStatus());
        }

        @Test
        @DisplayName("assertCanAddComment does not throw for CLOSED (comments allowed)")
        void assertDoesNotThrowForClosed() {
            assertDoesNotThrow(
                    () -> policy.assertCanAddComment(TicketStatus.CLOSED, "ticket-1"));
        }
    }
}
