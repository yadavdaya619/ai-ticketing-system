package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.policy.TicketTransitionPolicy;
import com.ttn.ticketing.system.core.service.TicketService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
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
import java.io.StringReader;
import java.io.StringWriter;

import static com.ttn.ticketing.system.core.servlet.TicketListServletTest.sampleTicket;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("TicketCreateServlet")
class TicketCreateServletTest {

    @Mock private TicketService ticketService;
    @Mock private TicketTransitionPolicy transitionPolicy;
    @Mock private SlingHttpServletRequest  request;
    @Mock private SlingHttpServletResponse response;

    @InjectMocks private TicketCreateServlet servlet;

    private StringWriter body;

    @BeforeEach
    void setUp() throws Exception {
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(request.getRemoteUser()).thenReturn("admin");
        when(request.getContentType()).thenReturn("application/json");
        when(request.getReader()).thenReturn(
                new java.io.BufferedReader(new StringReader(
                        "{\"title\":\"T\",\"description\":\"D\",\"priority\":\"HIGH\"}")));
    }

    @Test
    @DisplayName("201 with ticket when creation succeeds")
    void createSucceeds() throws Exception {
        Ticket t = sampleTicket("new-uuid");
        when(ticketService.createTicket(eq("admin"), any(), any(), any(), any())).thenReturn(t);

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_CREATED);
        assertTrue(body.toString().contains("\"id\":\"new-uuid\""));
    }

    @Test
    @DisplayName("401 when user is not authenticated")
    void unauthenticated() throws Exception {
        when(request.getRemoteUser()).thenReturn(null);

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }

    @Test
    @DisplayName("415 when Content-Type is not application/json")
    void wrongContentType() throws Exception {
        when(request.getContentType()).thenReturn("text/plain");

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE);
        assertTrue(body.toString().contains("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    @DisplayName("400 when validation fails")
    void validationFails() throws Exception {
        when(ticketService.createTicket(any(), any(), any(), any(), any()))
                .thenThrow(TicketException.validationFailed(
                        java.util.Map.of("title", "Title is required.")));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        String json = body.toString();
        assertTrue(json.contains("VALIDATION_FAILED"));
        assertTrue(json.contains("fieldErrors"));
    }

    @Test
    @DisplayName("400 when assignee is invalid")
    void invalidAssignee() throws Exception {
        when(request.getReader()).thenReturn(new java.io.BufferedReader(new StringReader(
                "{\"title\":\"T\",\"description\":\"D\",\"priority\":\"HIGH\",\"assignee\":\"ghost\"}")));
        when(ticketService.createTicket(any(), any(), any(), any(), eq("ghost")))
                .thenThrow(TicketException.invalidAssignee("ghost"));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(body.toString().contains("INVALID_ASSIGNEE"));
    }
}
