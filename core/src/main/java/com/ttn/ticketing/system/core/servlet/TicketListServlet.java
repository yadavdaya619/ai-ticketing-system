package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.PagedResult;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.service.TicketService;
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

/**
 * GET /content/ai-ticketing-system/api/tickets.list.json
 *
 * Query params: q (keyword), status, page (default 1), pageSize (default 20, max 50).
 */
@Component(service = Servlet.class)
@SlingServletResourceTypes(
        resourceTypes = "ai-ticketing-system/api/tickets",
        selectors     = "list",
        extensions    = "json",
        methods       = HttpConstants.METHOD_GET
)
public class TicketListServlet extends SlingSafeMethodsServlet {

    private static final Logger log = LoggerFactory.getLogger(TicketListServlet.class);

    @Reference
    private transient TicketService ticketService;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        if (ApiHelper.requireAuthenticated(request, response) == null) return;

        String q        = ApiHelper.stringParam(request, "keyword");
        String status   = ApiHelper.stringParam(request, "status");
        int    page     = ApiHelper.intParam(request, "page", 1);
        int    pageSize = ApiHelper.intParam(request, "pageSize", 20);

        try {
            PagedResult<Ticket> result = ticketService.searchTickets(q, status, page, pageSize);
            ApiHelper.sendSuccess(response, SlingHttpServletResponse.SC_OK, TicketJson.ticketList(result));
        } catch (TicketException ex) {
            ApiHelper.sendError(response, ex);
        } catch (Exception ex) {
            log.error("Unexpected error in TicketListServlet", ex);
            ApiHelper.sendInternalError(response, ex);
        }
    }
}
