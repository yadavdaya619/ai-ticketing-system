package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.Comment;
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
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("TicketCommentsServlet")
class TicketCommentsServletTest {

    private static final String TICKET_ID = "550e8400-e29b-41d4-a716-446655440000";

    @Mock private TicketService ticketService;
    @Mock private SlingHttpServletRequest  request;
    @Mock private SlingHttpServletResponse response;
    @Mock private RequestPathInfo pathInfo;

    @InjectMocks private TicketCommentsServlet servlet;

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
    // GET — list comments
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("GET 200 returns comment array with correct field names")
    void listCommentsSuccess() throws Exception {
        Comment c = new Comment("c1", TICKET_ID, "Hello", "admin", Instant.parse("2026-08-24T10:00:00Z"));
        when(ticketService.listComments(TICKET_ID)).thenReturn(List.of(c));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        String json = body.toString();
        assertTrue(json.contains("\"text\":\"Hello\""),   "should use 'text' field name");
        assertTrue(json.contains("\"author\":\"admin\""), "should use 'author' field name");
        assertTrue(json.startsWith("["),                  "should be a bare array, not a wrapper object");
    }

    @Test
    @DisplayName("GET 404 when ticket not found")
    void listCommentsTicketNotFound() throws Exception {
        when(ticketService.listComments(TICKET_ID)).thenThrow(TicketException.notFound(TICKET_ID));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_NOT_FOUND);
        assertTrue(body.toString().contains("TICKET_NOT_FOUND"));
    }

    @Test
    @DisplayName("GET 401 when unauthenticated")
    void listCommentsUnauthenticated() throws Exception {
        when(request.getRemoteUser()).thenReturn(null);

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }

    // -----------------------------------------------------------------------
    // POST — add comment
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("POST 201 adds a comment using 'text' field")
    void addCommentSuccess() throws Exception {
        when(request.getContentType()).thenReturn("application/json");
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"text\":\"Looking into it.\"}")));
        Comment c = new Comment("c1", TICKET_ID, "Looking into it.", "admin",
                Instant.parse("2026-08-24T10:00:00Z"));
        when(ticketService.addComment(eq(TICKET_ID), eq("Looking into it."), eq("admin")))
                .thenReturn(c);

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_CREATED);
        assertTrue(body.toString().contains("\"id\":\"c1\""));
    }

    @Test
    @DisplayName("POST 400 when comment not allowed on CANCELLED ticket")
    void addCommentCancelled() throws Exception {
        when(request.getContentType()).thenReturn("application/json");
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"text\":\"msg\"}")));
        when(ticketService.addComment(any(), any(), any()))
                .thenThrow(TicketException.commentNotAllowed(TICKET_ID));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(body.toString().contains("COMMENT_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("POST 415 when wrong Content-Type")
    void addCommentWrongContentType() throws Exception {
        when(request.getContentType()).thenReturn("text/html");

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE);
    }
}
