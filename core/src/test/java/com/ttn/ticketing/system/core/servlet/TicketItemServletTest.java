package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.Ticket;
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
@DisplayName("TicketItemServlet")
class TicketItemServletTest {

    private static final String TICKET_ID = "550e8400-e29b-41d4-a716-446655440000";

    @Mock private TicketService ticketService;
    @Mock private TicketTransitionPolicy transitionPolicy;
    @Mock private SlingHttpServletRequest  request;
    @Mock private SlingHttpServletResponse response;
    @Mock private RequestPathInfo pathInfo;

    @InjectMocks private TicketItemServlet servlet;

    private StringWriter body;

    @BeforeEach
    void setUp() throws Exception {
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(request.getRemoteUser()).thenReturn("admin");
        when(request.getRequestPathInfo()).thenReturn(pathInfo);
        when(pathInfo.getSuffix()).thenReturn("/" + TICKET_ID);
    }

    // -----------------------------------------------------------------------
    // GET
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("GET 200 returns the ticket")
    void getReturnsTicket() throws Exception {
        when(ticketService.getTicket(TICKET_ID)).thenReturn(sampleTicket(TICKET_ID));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(body.toString().contains("\"id\":\"" + TICKET_ID + "\""));
    }

    @Test
    @DisplayName("GET 404 when ticket not found")
    void getNotFound() throws Exception {
        when(ticketService.getTicket(TICKET_ID)).thenThrow(TicketException.notFound(TICKET_ID));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_NOT_FOUND);
        assertTrue(body.toString().contains("TICKET_NOT_FOUND"));
    }

    @Test
    @DisplayName("GET 401 when unauthenticated")
    void getUnauthenticated() throws Exception {
        when(request.getRemoteUser()).thenReturn(null);

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }

    @Test
    @DisplayName("GET 400 when suffix missing")
    void getMissingSuffix() throws Exception {
        when(pathInfo.getSuffix()).thenReturn(null);

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    @DisplayName("GET 400 when suffix is not a UUID")
    void getInvalidSuffix() throws Exception {
        when(pathInfo.getSuffix()).thenReturn("/not-a-uuid");

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }

    // -----------------------------------------------------------------------
    // PUT
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("PUT 200 returns updated ticket")
    void putUpdatesTicket() throws Exception {
        when(request.getContentType()).thenReturn("application/json");
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"title\":\"New\",\"description\":\"Desc\",\"priority\":\"HIGH\",\"revision\":1}")));
        when(ticketService.updateTicket(eq(TICKET_ID), eq(1L), any(), any(), any(), any()))
                .thenReturn(sampleTicket(TICKET_ID));

        servlet.doPut(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
    }

    @Test
    @DisplayName("PUT 400 when revision missing")
    void putMissingRevision() throws Exception {
        when(request.getContentType()).thenReturn("application/json");
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"title\":\"New\"}")));

        servlet.doPut(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(body.toString().contains("revision"));
    }

    @Test
    @DisplayName("PUT 409 on version conflict")
    void putVersionConflict() throws Exception {
        when(request.getContentType()).thenReturn("application/json");
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"title\":\"X\",\"revision\":99}")));
        when(ticketService.updateTicket(eq(TICKET_ID), eq(99L), any(), any(), any(), any()))
                .thenThrow(TicketException.versionConflict(TICKET_ID));

        servlet.doPut(request, response);

        verify(response).setStatus(HttpServletResponse.SC_CONFLICT);
        assertTrue(body.toString().contains("TICKET_VERSION_CONFLICT"));
    }

    @Test
    @DisplayName("PUT 400 on read-only terminal ticket")
    void putReadOnlyTicket() throws Exception {
        when(request.getContentType()).thenReturn("application/json");
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"title\":\"X\",\"revision\":1}")));
        when(ticketService.updateTicket(eq(TICKET_ID), eq(1L), any(), any(), any(), any()))
                .thenThrow(TicketException.ticketReadOnly(TICKET_ID));

        servlet.doPut(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(body.toString().contains("TICKET_READ_ONLY"));
    }

    @Test
    @DisplayName("PUT 415 when Content-Type is wrong")
    void putWrongContentType() throws Exception {
        when(request.getContentType()).thenReturn("text/plain");

        servlet.doPut(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE);
    }
}
