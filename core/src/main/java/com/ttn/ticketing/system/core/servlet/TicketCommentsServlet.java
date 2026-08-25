package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.exception.TicketException;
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
import java.util.List;

/**
 * GET  /content/ai-ticketing-system/api/tickets.comments.json/{ticketId} — list comments
 * POST /content/ai-ticketing-system/api/tickets.comments.json/{ticketId} — add a comment
 */
@Component(service = Servlet.class)
@SlingServletResourceTypes(
        resourceTypes = "ai-ticketing-system/api/tickets",
        selectors     = "comments",
        extensions    = "json",
        methods       = {HttpConstants.METHOD_GET, HttpConstants.METHOD_POST}
)
public class TicketCommentsServlet extends SlingAllMethodsServlet {

    private static final Logger log = LoggerFactory.getLogger(TicketCommentsServlet.class);

    @Reference
    private transient TicketService ticketService;

    // -----------------------------------------------------------------------
    // GET — list comments
    // -----------------------------------------------------------------------

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        if (ApiHelper.requireAuthenticated(request, response) == null) return;

        String ticketId = ApiHelper.requireSuffixId(request, response);
        if (ticketId == null) return;

        try {
            List<Comment> comments = ticketService.listComments(ticketId);
            ApiHelper.sendSuccess(response, SlingHttpServletResponse.SC_OK,
                    TicketJson.commentList(comments));
        } catch (TicketException ex) {
            ApiHelper.sendError(response, ex);
        } catch (Exception ex) {
            log.error("Unexpected error listing comments for ticket {}", ticketId, ex);
            ApiHelper.sendInternalError(response, ex);
        }
    }

    // -----------------------------------------------------------------------
    // POST — add comment
    // -----------------------------------------------------------------------

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        String callerId = ApiHelper.requireAuthenticated(request, response);
        if (callerId == null) return;
        if (!ApiHelper.requireJsonContentType(request, response)) return;

        String ticketId = ApiHelper.requireSuffixId(request, response);
        if (ticketId == null) return;

        String body  = ApiHelper.readBody(request);
        String text  = ApiHelper.jsonString(body, "text");

        try {
            Comment comment = ticketService.addComment(ticketId, text, callerId);
            ApiHelper.sendSuccess(response, SlingHttpServletResponse.SC_CREATED, TicketJson.comment(comment));
        } catch (TicketException ex) {
            ApiHelper.sendError(response, ex);
        } catch (Exception ex) {
            log.error("Unexpected error adding comment to ticket {}", ticketId, ex);
            ApiHelper.sendInternalError(response, ex);
        }
    }
}
