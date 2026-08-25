package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.service.UserInfo;
import com.ttn.ticketing.system.core.service.UserService;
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
import java.io.StringWriter;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("UserListServlet")
class UserListServletTest {

    @Mock private UserService userService;
    @Mock private SlingHttpServletRequest  request;
    @Mock private SlingHttpServletResponse response;

    @InjectMocks private UserListServlet servlet;

    private StringWriter body;

    @BeforeEach
    void setUp() throws Exception {
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(request.getRemoteUser()).thenReturn("admin");
    }

    @Test
    @DisplayName("200 with sorted user list")
    void returnsUserList() throws Exception {
        when(userService.listEligibleUsers()).thenReturn(List.of(
                new UserInfo("daya-user", "Daya Yadav", "yadavdaya@gmail.com"),
                new UserInfo("admin", "Administrator", "")));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        String json = body.toString();
        assertTrue(json.contains("\"id\":\"daya-user\""));
        assertTrue(json.contains("\"displayName\":\"Daya Yadav\""));
        assertTrue(json.startsWith("["), "should be a bare array, not a wrapper object");
    }

    @Test
    @DisplayName("200 with empty items when no users in group")
    void returnsEmptyWhenNoUsers() throws Exception {
        when(userService.listEligibleUsers()).thenReturn(Collections.emptyList());

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(body.toString().equals("[]"), "should return empty bare array");
    }

    @Test
    @DisplayName("401 when unauthenticated")
    void unauthenticated() throws Exception {
        when(request.getRemoteUser()).thenReturn(null);

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        assertFalse(body.toString().contains("items"));
    }
}
