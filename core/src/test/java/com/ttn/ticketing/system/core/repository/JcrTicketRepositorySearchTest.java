package com.ttn.ticketing.system.core.repository;

import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.validation.TicketValidator;
import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.apache.sling.testing.mock.sling.ResourceResolverType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.TICKETS_ROOT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * Tests for search criteria validation and the null-session guard.
 * Full SQL2 search integration tests require an Oak-backed repository
 * and are executed in the Phase 8 integration test suite.
 */
@ExtendWith(AemContextExtension.class)
@DisplayName("TicketSearchCriteria and repository search guard")
class JcrTicketRepositorySearchTest {

    private final AemContext context = new AemContext(ResourceResolverType.RESOURCERESOLVER_MOCK);
    private JcrTicketRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        context.create().resource(TICKETS_ROOT, "jcr:primaryType", "sling:Folder");

        ResourceResolverFactory resolverFactory = mock(ResourceResolverFactory.class);
        org.apache.sling.api.resource.ResourceResolver spyResolver =
                spy(context.resourceResolver());
        doNothing().when(spyResolver).close();
        when(resolverFactory.getServiceResourceResolver(anyMap())).thenReturn(spyResolver);

        repository = new JcrTicketRepository(
                resolverFactory,
                userId -> { },
                new TicketValidator(),
                Clock.fixed(Instant.parse("2026-08-24T12:00:00Z"), ZoneOffset.UTC));
    }

    // -----------------------------------------------------------------------
    // TicketSearchCriteria validation
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("TicketSearchCriteria construction")
    class SearchCriteriaConstruction {

        @Test
        @DisplayName("defaults() returns page 1, pageSize 20, no filter")
        void defaults() {
            TicketSearchCriteria c = TicketSearchCriteria.defaults();
            assertEquals(1, c.page());
            assertEquals(20, c.pageSize());
            assertNull(c.query());
            assertNull(c.status());
        }

        @Test
        @DisplayName("query is trimmed and lowercased on construction")
        void queryIsNormalized() {
            TicketSearchCriteria c = new TicketSearchCriteria("  LOGIN BUTTON  ", null, 1, 20);
            assertEquals("login button", c.query());
        }

        @Test
        @DisplayName("blank query is treated as no keyword filter")
        void blankQueryBecomesNull() {
            TicketSearchCriteria c = new TicketSearchCriteria("   ", null, 1, 20);
            assertNull(c.query());
        }

        @Test
        @DisplayName("offset is zero for page 1")
        void offsetForPageOne() {
            TicketSearchCriteria c = new TicketSearchCriteria(null, null, 1, 20);
            assertEquals(0L, c.offset());
        }

        @Test
        @DisplayName("offset is pageSize * (page - 1)")
        void offsetForPageThree() {
            TicketSearchCriteria c = new TicketSearchCriteria(null, null, 3, 10);
            assertEquals(20L, c.offset());
        }

        @ParameterizedTest(name = "pageSize {0} exceeds maximum")
        @CsvSource({"51", "100", "1000"})
        void pageSizeExceeded(int size) {
            TicketException ex = assertThrows(TicketException.class,
                    () -> new TicketSearchCriteria(null, null, 1, size));
            assertEquals(TicketException.PAGE_SIZE_EXCEEDED, ex.getCode());
            assertEquals(400, ex.getHttpStatus());
        }

        @Test
        @DisplayName("pageSize exactly at maximum is accepted")
        void pageSizeAtMax() {
            TicketSearchCriteria c = new TicketSearchCriteria(null, null, 1, 50);
            assertEquals(50, c.pageSize());
        }

        @Test
        @DisplayName("page less than 1 throws VALIDATION_FAILED")
        void pageZeroRejected() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> new TicketSearchCriteria(null, null, 0, 20));
            assertEquals(TicketException.VALIDATION_FAILED, ex.getCode());
        }

        @Test
        @DisplayName("status filter is preserved")
        void statusFilter() {
            TicketSearchCriteria c = new TicketSearchCriteria(null, TicketStatus.OPEN, 1, 20);
            assertEquals(TicketStatus.OPEN, c.status());
        }
    }

    // -----------------------------------------------------------------------
    // Repository search guard: RESOURCERESOLVER_MOCK has no JCR Session,
    // so the repository's null-session guard must surface as INTERNAL_ERROR.
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Repository search null-session guard")
    class NullSessionGuard {

        @Test
        @DisplayName("search throws INTERNAL_ERROR when JCR Session is unavailable")
        void searchThrowsWhenNoSession() {
            TicketException ex = assertThrows(TicketException.class,
                    () -> repository.search(TicketSearchCriteria.defaults()));
            assertEquals(TicketException.INTERNAL_ERROR, ex.getCode());
            assertEquals(500, ex.getHttpStatus());
        }
    }
}
