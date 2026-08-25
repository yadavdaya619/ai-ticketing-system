package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.service.UserInfo;
import com.ttn.ticketing.system.core.service.UserService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.SlingSafeMethodsServlet;
import org.apache.sling.servlets.annotations.SlingServletResourceTypes;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.util.List;

/**
 * GET /content/ai-ticketing-system/api/users.list.json
 *
 * Returns up to 100 enabled, non-system members of the ticket-agents group.
 * Used by the Vue frontend to populate the assignee dropdown.
 */
@Component(service = Servlet.class)
@SlingServletResourceTypes(
        resourceTypes = "ai-ticketing-system/api/users",
        selectors     = "list",
        extensions    = "json",
        methods       = HttpConstants.METHOD_GET
)
public class UserListServlet extends SlingSafeMethodsServlet {

    private static final Logger log = LoggerFactory.getLogger(UserListServlet.class);

    @Reference
    private transient UserService userService;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        if (ApiHelper.requireAuthenticated(request, response) == null) return;

        try {
            List<UserInfo> users = userService.listEligibleUsers();
            ApiHelper.sendSuccess(response, SlingHttpServletResponse.SC_OK, TicketJson.userList(users));
        } catch (TicketException ex) {
            ApiHelper.sendError(response, ex);
        } catch (Exception ex) {
            log.error("Unexpected error in UserListServlet", ex);
            ApiHelper.sendInternalError(response, ex);
        }
    }
}
