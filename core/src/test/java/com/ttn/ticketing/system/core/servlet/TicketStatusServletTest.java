package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.policy.TicketTransitionPolicy;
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
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

import static com.ttn.ticketing.system.core.servlet.TicketListServletTest.sampleTicket;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("TicketStatusServlet")
class TicketStatusServletTest {

    private static final String TICKET_ID = "550e8400-e29b-41d4-a716-446655440000";

    @Mock private TicketService ticketService;
    @Mock private TicketTransitionPolicy transitionPolicy;
    @Mock private SlingHttpServletRequest  request;
    @Mock private SlingHttpServletResponse response;
    @Mock private RequestPathInfo pathInfo;

    @InjectMocks private TicketStatusServlet servlet;

    private StringWriter body;

    @BeforeEach
    void setUp() throws Exception {
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(request.getRemoteUser()).thenReturn("admin");
        when(request.getContentType()).thenReturn("application/json");
        when(request.getRequestPathInfo()).thenReturn(pathInfo);
        when(pathInfo.getSuffix()).thenReturn("/" + TICKET_ID);
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"targetStatus\":\"IN_PROGRESS\",\"revision\":1}")));
    }

    @Test
    @DisplayName("200 when valid transition")
    void validTransition() throws Exception {
        when(ticketService.transitionStatus(eq(TICKET_ID), eq(1L), eq("IN_PROGRESS")))
                .thenReturn(sampleTicket(TICKET_ID));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
    }

    @Test
    @DisplayName("400 when invalid status value")
    void invalidStatusValue() throws Exception {
        when(ticketService.transitionStatus(eq(TICKET_ID), eq(1L), eq("IN_PROGRESS")))
                .thenThrow(TicketException.validationFailed(
                        java.util.Map.of("status", "Invalid status value: 'BOGUS'.")));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(body.toString().contains("VALIDATION_FAILED"));
    }

    @Test
    @DisplayName("400 when transition is not allowed by state machine")
    void invalidTransition() throws Exception {
        when(ticketService.transitionStatus(any(), anyLong(), any()))
                .thenThrow(TicketException.invalidTransition(
                        com.ttn.ticketing.system.core.domain.TicketStatus.CLOSED,
                        com.ttn.ticketing.system.core.domain.TicketStatus.OPEN));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(body.toString().contains("INVALID_TRANSITION"));
    }

    @Test
    @DisplayName("400 when revision is missing")
    void missingRevision() throws Exception {
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"targetStatus\":\"IN_PROGRESS\"}")));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(body.toString().contains("revision"));
    }

    @Test
    @DisplayName("409 on version conflict")
    void versionConflict() throws Exception {
        when(ticketService.transitionStatus(any(), anyLong(), any()))
                .thenThrow(TicketException.versionConflict(TICKET_ID));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_CONFLICT);
        assertTrue(body.toString().contains("TICKET_VERSION_CONFLICT"));
    }

    @Test
    @DisplayName("401 when unauthenticated")
    void unauthenticated() throws Exception {
        when(request.getRemoteUser()).thenReturn(null);

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }
}
