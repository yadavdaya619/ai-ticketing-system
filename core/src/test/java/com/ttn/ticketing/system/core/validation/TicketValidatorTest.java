package com.ttn.ticketing.system.core.validation;

import com.ttn.ticketing.system.core.exception.TicketException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TicketValidator")
class TicketValidatorTest {

    private TicketValidator validator;

    private static final String VALID_TITLE       = "Login button unresponsive";
    private static final String VALID_DESCRIPTION = "Clicking the login button does nothing.";
    private static final String VALID_PRIORITY    = "HIGH";

    @BeforeEach
    void setUp() {
        validator = new TicketValidator();
    }

    // -----------------------------------------------------------------------
    // validateCreate
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("validateCreate — title")
    class CreateTitle {

        @Test
        @DisplayName("Null title produces a title error")
        void nullTitle() {
            ValidationResult r = validator.validateCreate(null, VALID_DESCRIPTION, VALID_PRIORITY, null);
            assertFalse(r.isValid());
            assertTrue(r.getFieldErrors().containsKey("title"));
        }

        @Test
        @DisplayName("Blank title produces a title error")
        void blankTitle() {
            ValidationResult r = validator.validateCreate("   ", VALID_DESCRIPTION, VALID_PRIORITY, null);
            assertFalse(r.isValid());
            assertTrue(r.getFieldErrors().containsKey("title"));
        }

        @Test
        @DisplayName("Title exactly at max length is valid")
        void titleAtMaxLength() {
            String title = "a".repeat(TicketValidator.TITLE_MAX);
            ValidationResult r = validator.validateCreate(title, VALID_DESCRIPTION, VALID_PRIORITY, null);
            assertFalse(r.getFieldErrors().containsKey("title"), "title at max should pass");
        }

        @Test
        @DisplayName("Title exceeding max length produces a title error")
        void titleTooLong() {
            String title = "a".repeat(TicketValidator.TITLE_MAX + 1);
            ValidationResult r = validator.validateCreate(title, VALID_DESCRIPTION, VALID_PRIORITY, null);
            assertTrue(r.getFieldErrors().containsKey("title"));
        }
    }

    @Nested
    @DisplayName("validateCreate — description")
    class CreateDescription {

        @Test
        @DisplayName("Null description produces a description error")
        void nullDescription() {
            ValidationResult r = validator.validateCreate(VALID_TITLE, null, VALID_PRIORITY, null);
            assertTrue(r.getFieldErrors().containsKey("description"));
        }

        @Test
        @DisplayName("Empty description produces a description error")
        void emptyDescription() {
            ValidationResult r = validator.validateCreate(VALID_TITLE, "", VALID_PRIORITY, null);
            assertTrue(r.getFieldErrors().containsKey("description"));
        }

        @Test
        @DisplayName("Description exactly at max length is valid")
        void descriptionAtMaxLength() {
            String desc = "a".repeat(TicketValidator.DESCRIPTION_MAX);
            ValidationResult r = validator.validateCreate(VALID_TITLE, desc, VALID_PRIORITY, null);
            assertFalse(r.getFieldErrors().containsKey("description"));
        }

        @Test
        @DisplayName("Description exceeding max length produces a description error")
        void descriptionTooLong() {
            String desc = "a".repeat(TicketValidator.DESCRIPTION_MAX + 1);
            ValidationResult r = validator.validateCreate(VALID_TITLE, desc, VALID_PRIORITY, null);
            assertTrue(r.getFieldErrors().containsKey("description"));
        }
    }

    @Nested
    @DisplayName("validateCreate — priority")
    class CreatePriority {

        @Test
        @DisplayName("Null priority produces a priority error")
        void nullPriority() {
            ValidationResult r = validator.validateCreate(VALID_TITLE, VALID_DESCRIPTION, null, null);
            assertTrue(r.getFieldErrors().containsKey("priority"));
        }

        @Test
        @DisplayName("Blank priority produces a priority error")
        void blankPriority() {
            ValidationResult r = validator.validateCreate(VALID_TITLE, VALID_DESCRIPTION, "  ", null);
            assertTrue(r.getFieldErrors().containsKey("priority"));
        }

        @ParameterizedTest(name = "\"{0}\" is an invalid priority")
        @ValueSource(strings = {"URGENT", "NORMAL", "5"})
        void invalidPriority(String priority) {
            ValidationResult r = validator.validateCreate(VALID_TITLE, VALID_DESCRIPTION, priority, null);
            assertTrue(r.getFieldErrors().containsKey("priority"));
        }

        @ParameterizedTest(name = "\"{0}\" is a valid priority")
        @ValueSource(strings = {"LOW", "MEDIUM", "HIGH", "CRITICAL"})
        void validPriority(String priority) {
            ValidationResult r = validator.validateCreate(VALID_TITLE, VALID_DESCRIPTION, priority, null);
            assertFalse(r.getFieldErrors().containsKey("priority"));
        }

        @Test
        @DisplayName("Priority matching is case-insensitive")
        void priorityCaseInsensitive() {
            ValidationResult r = validator.validateCreate(VALID_TITLE, VALID_DESCRIPTION, "high", null);
            assertFalse(r.getFieldErrors().containsKey("priority"));
        }
    }

    @Nested
    @DisplayName("validateCreate — assignedTo (optional)")
    class CreateAssignedTo {

        @Test
        @DisplayName("Null assignedTo is valid (unassigned)")
        void nullAssignedTo() {
            ValidationResult r = validator.validateCreate(VALID_TITLE, VALID_DESCRIPTION, VALID_PRIORITY, null);
            assertTrue(r.isValid());
        }

        @Test
        @DisplayName("Non-empty assignedTo is accepted (group check is service-layer concern)")
        void nonEmptyAssignedTo() {
            ValidationResult r = validator.validateCreate(
                    VALID_TITLE, VALID_DESCRIPTION, VALID_PRIORITY, "daya-user");
            assertFalse(r.getFieldErrors().containsKey("assignedTo"));
        }

        @Test
        @DisplayName("Blank assignedTo (whitespace) produces an assignedTo error")
        void blankAssignedTo() {
            ValidationResult r = validator.validateCreate(
                    VALID_TITLE, VALID_DESCRIPTION, VALID_PRIORITY, "   ");
            assertTrue(r.getFieldErrors().containsKey("assignedTo"));
        }
    }

    @Nested
    @DisplayName("validateCreate — all valid")
    class CreateAllValid {

        @Test
        @DisplayName("All valid fields produce a valid result")
        void allValid() {
            ValidationResult r = validator.validateCreate(
                    VALID_TITLE, VALID_DESCRIPTION, VALID_PRIORITY, null);
            assertTrue(r.isValid());
            assertTrue(r.getFieldErrors().isEmpty());
        }

        @Test
        @DisplayName("Multiple invalid fields produce multiple field errors")
        void multipleErrors() {
            ValidationResult r = validator.validateCreate(null, null, null, null);
            assertFalse(r.isValid());
            assertTrue(r.getFieldErrors().containsKey("title"));
            assertTrue(r.getFieldErrors().containsKey("description"));
            assertTrue(r.getFieldErrors().containsKey("priority"));
        }
    }

    // -----------------------------------------------------------------------
    // validateUpdate — partial update; null fields are not validated
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("validateUpdate")
    class Update {

        @Test
        @DisplayName("All null fields produce a valid result (nothing to validate)")
        void allNullIsValid() {
            ValidationResult r = validator.validateUpdate(null, null, null, null);
            assertTrue(r.isValid());
        }

        @Test
        @DisplayName("Non-null title still enforces the length rule")
        void titleLengthEnforced() {
            String tooLong = "x".repeat(TicketValidator.TITLE_MAX + 1);
            ValidationResult r = validator.validateUpdate(tooLong, null, null, null);
            assertTrue(r.getFieldErrors().containsKey("title"));
        }

        @Test
        @DisplayName("Non-null priority validates the enum value")
        void priorityEnumValidated() {
            ValidationResult r = validator.validateUpdate(null, null, "BOGUS", null);
            assertTrue(r.getFieldErrors().containsKey("priority"));
        }
    }

    // -----------------------------------------------------------------------
    // validateComment
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("validateComment")
    class CommentValidation {

        @Test
        @DisplayName("Null message produces a message error")
        void nullMessage() {
            ValidationResult r = validator.validateComment(null);
            assertTrue(r.getFieldErrors().containsKey("message"));
        }

        @Test
        @DisplayName("Blank message produces a message error")
        void blankMessage() {
            ValidationResult r = validator.validateComment("   ");
            assertTrue(r.getFieldErrors().containsKey("message"));
        }

        @Test
        @DisplayName("Message at max length is valid")
        void messageAtMaxLength() {
            ValidationResult r = validator.validateComment("a".repeat(TicketValidator.COMMENT_MAX));
            assertFalse(r.getFieldErrors().containsKey("message"));
        }

        @Test
        @DisplayName("Message exceeding max length produces a message error")
        void messageTooLong() {
            ValidationResult r = validator.validateComment("a".repeat(TicketValidator.COMMENT_MAX + 1));
            assertTrue(r.getFieldErrors().containsKey("message"));
        }

        @Test
        @DisplayName("Valid message produces a valid result")
        void validMessage() {
            ValidationResult r = validator.validateComment("Reproduced on Windows 11.");
            assertTrue(r.isValid());
        }
    }

    // -----------------------------------------------------------------------
    // validateSearch
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("validateSearch")
    class SearchValidation {

        @Test
        @DisplayName("All defaults are valid")
        void allDefaultsValid() {
            ValidationResult r = validator.validateSearch(null, null, 1, 20);
            assertTrue(r.isValid());
        }

        @Test
        @DisplayName("Search term exceeding max produces a q error")
        void searchTermTooLong() {
            String term = "a".repeat(TicketValidator.SEARCH_MAX + 1);
            ValidationResult r = validator.validateSearch(term, null, 1, 20);
            assertTrue(r.getFieldErrors().containsKey("q"));
        }

        @Test
        @DisplayName("Invalid status string produces a status error")
        void invalidStatus() {
            ValidationResult r = validator.validateSearch(null, "PENDING", 1, 20);
            assertTrue(r.getFieldErrors().containsKey("status"));
        }

        @ParameterizedTest(name = "Valid status: {0}")
        @ValueSource(strings = {"OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED", "CANCELLED"})
        void validStatus(String status) {
            ValidationResult r = validator.validateSearch(null, status, 1, 20);
            assertFalse(r.getFieldErrors().containsKey("status"));
        }

        @Test
        @DisplayName("Page less than 1 produces a page error")
        void pageLessThanOne() {
            ValidationResult r = validator.validateSearch(null, null, 0, 20);
            assertTrue(r.getFieldErrors().containsKey("page"));
        }

        @Test
        @DisplayName("pageSize at max limit is valid")
        void pageSizeAtMax() {
            ValidationResult r = validator.validateSearch(null, null, 1, TicketValidator.PAGE_SIZE_MAX);
            assertFalse(r.getFieldErrors().containsKey("pageSize"));
        }

        @Test
        @DisplayName("pageSize exceeding max produces a pageSize error")
        void pageSizeTooLarge() {
            ValidationResult r = validator.validateSearch(null, null, 1, TicketValidator.PAGE_SIZE_MAX + 1);
            assertTrue(r.getFieldErrors().containsKey("pageSize"));
        }

        @Test
        @DisplayName("pageSize of 0 produces a pageSize error")
        void pageSizeZero() {
            ValidationResult r = validator.validateSearch(null, null, 1, 0);
            assertTrue(r.getFieldErrors().containsKey("pageSize"));
        }
    }

    // -----------------------------------------------------------------------
    // assertPageSize
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("assertPageSize")
    class AssertPageSize {

        @Test
        @DisplayName("Throws PAGE_SIZE_EXCEEDED when pageSize > max")
        void throwsWhenExceeded() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> validator.assertPageSize(TicketValidator.PAGE_SIZE_MAX + 1));
            assertEquals(TicketException.PAGE_SIZE_EXCEEDED, ex.getCode());
            assertEquals(400, ex.getHttpStatus());
        }

        @Test
        @DisplayName("Does not throw when pageSize equals max")
        void doesNotThrowAtMax() {
            assertDoesNotThrow(() -> validator.assertPageSize(TicketValidator.PAGE_SIZE_MAX));
        }
    }

    // -----------------------------------------------------------------------
    // toTitleLower
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("toTitleLower")
    class TitleLower {

        @Test
        @DisplayName("Trims and lowercases a normal title")
        void trimAndLowercase() {
            assertEquals("login button", validator.toTitleLower("  Login Button  "));
        }

        @Test
        @DisplayName("Handles null by returning empty string")
        void nullTitle() {
            assertEquals("", validator.toTitleLower(null));
        }

        @Test
        @DisplayName("Already lowercase title is unchanged (after trim)")
        void alreadyLowercase() {
            assertEquals("crash on save", validator.toTitleLower("crash on save"));
        }

        @Test
        @DisplayName("All-uppercase title is fully lowercased")
        void allUppercase() {
            assertEquals("critical failure", validator.toTitleLower("CRITICAL FAILURE"));
        }
    }

    // -----------------------------------------------------------------------
    // ValidationResult.throwIfInvalid
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("ValidationResult.throwIfInvalid")
    class ThrowIfInvalid {

        @Test
        @DisplayName("Does not throw when result is valid")
        void doesNotThrowWhenValid() {
            assertDoesNotThrow(() -> ValidationResult.ok().throwIfInvalid());
        }

        @Test
        @DisplayName("Throws VALIDATION_FAILED with field errors when invalid")
        void throwsWhenInvalid() {
            ValidationResult r = validator.validateCreate(null, null, null, null);
            TicketException ex = assertThrows(TicketException.class, r::throwIfInvalid);
            assertEquals(TicketException.VALIDATION_FAILED, ex.getCode());
            assertEquals(400, ex.getHttpStatus());
            assertFalse(ex.getFieldErrors().isEmpty());
        }
    }
}
