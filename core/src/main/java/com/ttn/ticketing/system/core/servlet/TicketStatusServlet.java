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
 * POST /content/ai-ticketing-system/api/tickets.status.json/{ticketId}
 *
 * Body: { "targetStatus": "IN_PROGRESS", "revision": 1 }
 * Transitions the ticket to the given status following the state machine.
 */
@Component(service = Servlet.class)
@SlingServletResourceTypes(
        resourceTypes = "ai-ticketing-system/api/tickets",
        selectors     = "status",
        extensions    = "json",
        methods       = HttpConstants.METHOD_POST
)
public class TicketStatusServlet extends SlingAllMethodsServlet {

    private static final Logger log = LoggerFactory.getLogger(TicketStatusServlet.class);

    @Reference
    private transient TicketService ticketService;

    @Reference
    private transient TicketTransitionPolicy transitionPolicy;

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        if (ApiHelper.requireAuthenticated(request, response) == null) return;
        if (!ApiHelper.requireJsonContentType(request, response)) return;

        String ticketId = ApiHelper.requireSuffixId(request, response);
        if (ticketId == null) return;

        String body         = ApiHelper.readBody(request);
        String targetStatus = ApiHelper.jsonString(body, "targetStatus");
        Long   revision     = ApiHelper.jsonLong(body, "revision");

        if (revision == null) {
            ApiHelper.sendError(response,
                    SlingHttpServletResponse.SC_BAD_REQUEST,
                    TicketException.VALIDATION_FAILED,
                    "Field 'revision' is required.");
            return;
        }

        try {
            Ticket ticket = ticketService.transitionStatus(ticketId, revision, targetStatus);
            ApiHelper.sendSuccess(response, SlingHttpServletResponse.SC_OK,
                    TicketJson.ticket(ticket, transitionPolicy.allowedTransitions(ticket.getStatus())));
        } catch (TicketException ex) {
            ApiHelper.sendError(response, ex);
        } catch (Exception ex) {
            log.error("Unexpected error transitioning ticket {}", ticketId, ex);
            ApiHelper.sendInternalError(response, ex);
        }
    }
}
