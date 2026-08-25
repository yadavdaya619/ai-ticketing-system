package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.policy.TicketTransitionPolicy;
import com.ttn.ticketing.system.core.service.TicketService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.apache.sling.servlets.annotations.SlingServletResourceTypes;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;

/**
 * POST /content/ai-ticketing-system/api/tickets.create.json
 *
 * Body (application/json): title, description, priority, assignee (optional).
 * Returns 201 with the created ticket.
 * CSRF is enforced by AEM's CSRFFilter before this servlet is reached.
 */
@Component(service = Servlet.class)
@SlingServletResourceTypes(
        resourceTypes = "ai-ticketing-system/api/tickets",
        selectors     = "create",
        extensions    = "json",
        methods       = HttpConstants.METHOD_POST
)
public class TicketCreateServlet extends SlingAllMethodsServlet {

    private static final Logger log = LoggerFactory.getLogger(TicketCreateServlet.class);

    @Reference
    private transient TicketService ticketService;

    @Reference
    private transient TicketTransitionPolicy transitionPolicy;

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        String callerId = ApiHelper.requireAuthenticated(request, response);
        if (callerId == null) return;
        if (!ApiHelper.requireJsonContentType(request, response)) return;

        String body = ApiHelper.readBody(request);
        String title       = ApiHelper.jsonString(body, "title");
        String description = ApiHelper.jsonString(body, "description");
        String priority    = ApiHelper.jsonString(body, "priority");
        String assignee    = ApiHelper.jsonString(body, "assignee");

        try {
            Ticket ticket = ticketService.createTicket(callerId, title, description, priority, assignee);
            ApiHelper.sendSuccess(response, SlingHttpServletResponse.SC_CREATED,
                    TicketJson.ticket(ticket, transitionPolicy.allowedTransitions(ticket.getStatus())));
        } catch (TicketException ex) {
            ApiHelper.sendError(response, ex);
        } catch (Exception ex) {
            log.error("Unexpected error in TicketCreateServlet", ex);
            ApiHelper.sendInternalError(response, ex);
        }
    }
}
