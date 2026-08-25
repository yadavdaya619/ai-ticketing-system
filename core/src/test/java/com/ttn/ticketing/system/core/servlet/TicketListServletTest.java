package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.PagedResult;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.domain.TicketPriority;
import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.service.TicketService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.request.RequestPathInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("TicketListServlet")
class TicketListServletTest {

    @Mock private TicketService ticketService;
    @Mock private SlingHttpServletRequest  request;
    @Mock private SlingHttpServletResponse response;

    @InjectMocks private TicketListServlet servlet;

    private StringWriter body;

    @BeforeEach
    void setUp() throws Exception {
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(request.getRemoteUser()).thenReturn("admin");
        when(request.getParameter("page")).thenReturn(null);
        when(request.getParameter("pageSize")).thenReturn(null);
        when(request.getParameter("keyword")).thenReturn(null);
        when(request.getParameter("status")).thenReturn(null);
    }

    @Test
    @DisplayName("200 with empty items list when no tickets")
    void returnsEmptyList() throws Exception {
        when(ticketService.searchTickets(any(), any(), eq(1), eq(20)))
                .thenReturn(new PagedResult<>(Collections.emptyList(), 1, 20, false));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        String json = body.toString();
        assertTrue(json.contains("\"items\":[]"));
        assertTrue(json.contains("\"hasMore\":false"));
    }

    @Test
    @DisplayName("200 with one ticket")
    void returnsTicketList() throws Exception {
        Ticket t = sampleTicket("t1");
        when(ticketService.searchTickets(any(), any(), anyInt(), anyInt()))
                .thenReturn(new PagedResult<>(java.util.List.of(t), 1, 20, false));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(body.toString().contains("\"id\":\"t1\""));
    }

    @Test
    @DisplayName("401 when user is not authenticated")
    void unauthenticatedReturns401() throws Exception {
        when(request.getRemoteUser()).thenReturn(null);

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        assertTrue(body.toString().contains("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("400 when TicketService throws VALIDATION_FAILED")
    void validationFailedReturns400() throws Exception {
        when(ticketService.searchTickets(any(), any(), anyInt(), anyInt()))
                .thenThrow(TicketException.validationFailed(java.util.Map.of("status", "Invalid status")));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(body.toString().contains("VALIDATION_FAILED"));
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    static Ticket sampleTicket(String id) {
        return Ticket.builder()
                .id(id)
                .title("Test ticket " + id)
                .description("Description")
                .priority(TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .createdBy("admin")
                .createdAt(Instant.parse("2026-08-24T09:00:00Z"))
                .updatedAt(Instant.parse("2026-08-24T09:00:00Z"))
                .revision(1L)
                .build();
    }
}
