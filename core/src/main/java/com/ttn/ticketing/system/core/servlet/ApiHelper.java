package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.exception.TicketException;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;

/**
 * Shared helpers for all resource-type API servlets.
 *
 * Contract enforced by every servlet:
 *  - authentication:  any unauthenticated request → 401 UNAUTHORIZED
 *  - content-type:    mutations without application/json → 415 UNSUPPORTED_MEDIA_TYPE
 *  - caching:         every response sends Cache-Control: private, no-store
 *  - error format:    errors always use the JSON shape from api-contract.md
 */
public final class ApiHelper {

    static final String CONTENT_TYPE_JSON        = "application/json;charset=UTF-8";
    static final String CONTENT_TYPE_JSON_PREFIX = "application/json";

    private ApiHelper() {}

    // -----------------------------------------------------------------------
    // Authentication
    // -----------------------------------------------------------------------

    /**
     * Returns the authenticated caller ID, or writes 401 and returns null.
     */
    public static String requireAuthenticated(SlingHttpServletRequest request,
                                               SlingHttpServletResponse response)
            throws IOException {
        String user = request.getRemoteUser();
        if (user == null || user.isBlank()) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    TicketException.UNAUTHORIZED, "Authentication required.");
            return null;
        }
        return user;
    }

    // -----------------------------------------------------------------------
    // Content-Type guard for mutations
    // -----------------------------------------------------------------------

    /**
     * Checks that Content-Type is application/json; writes 415 and returns false if not.
     */
    public static boolean requireJsonContentType(SlingHttpServletRequest request,
                                                  SlingHttpServletResponse response)
            throws IOException {
        String ct = request.getContentType();
        if (ct == null || !ct.toLowerCase(java.util.Locale.ROOT).startsWith(CONTENT_TYPE_JSON_PREFIX)) {
            sendError(response, HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE,
                    TicketException.UNSUPPORTED_MEDIA_TYPE,
                    "Content-Type must be application/json.");
            return false;
        }
        return true;
    }

    // -----------------------------------------------------------------------
    // Suffix extraction
    // -----------------------------------------------------------------------

    /**
     * Extracts and validates the ticket ID from the request suffix (e.g. /abc-uuid).
     * Writes 400 and returns null if the suffix is missing or not a valid UUID.
     */
    public static String requireSuffixId(SlingHttpServletRequest request,
                                          SlingHttpServletResponse response)
            throws IOException {
        String suffix = request.getRequestPathInfo().getSuffix();
        if (suffix == null || suffix.isBlank()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    TicketException.VALIDATION_FAILED, "Ticket ID is required in the URL suffix.");
            return null;
        }
        // Strip leading slash(es)
        String id = suffix.startsWith("/") ? suffix.substring(1) : suffix;
        if (!isValidUuid(id)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    TicketException.VALIDATION_FAILED,
                    "Ticket ID must be a valid UUID, got: '" + id + "'.");
            return null;
        }
        return id;
    }

    // -----------------------------------------------------------------------
    // Response writers
    // -----------------------------------------------------------------------

    /** Writes a successful JSON response. */
    public static void sendSuccess(SlingHttpServletResponse response, int status, String json)
            throws IOException {
        noCacheHeaders(response);
        response.setContentType(CONTENT_TYPE_JSON);
        response.setStatus(status);
        PrintWriter w = response.getWriter();
        w.write(json);
        w.flush();
    }

    /** Writes a TicketException as a JSON error response. */
    public static void sendError(SlingHttpServletResponse response, TicketException ex)
            throws IOException {
        noCacheHeaders(response);
        response.setContentType(CONTENT_TYPE_JSON);
        response.setStatus(ex.getHttpStatus());
        PrintWriter w = response.getWriter();
        w.write(TicketJson.error(ex));
        w.flush();
    }

    /** Writes a simple error with no field errors. */
    public static void sendError(SlingHttpServletResponse response,
                                  int httpStatus, String code, String message)
            throws IOException {
        noCacheHeaders(response);
        response.setContentType(CONTENT_TYPE_JSON);
        response.setStatus(httpStatus);
        PrintWriter w = response.getWriter();
        w.write(TicketJson.simpleError(httpStatus, code, message));
        w.flush();
    }

    /** Writes a 500 error for unexpected exceptions. */
    public static void sendInternalError(SlingHttpServletResponse response, Throwable t)
            throws IOException {
        sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                TicketException.INTERNAL_ERROR,
                t.getMessage() != null ? t.getMessage() : "An unexpected error occurred.");
    }

    // -----------------------------------------------------------------------
    // Cache headers
    // -----------------------------------------------------------------------

    /** Adds Cache-Control: private, no-store to the response. */
    public static void noCacheHeaders(SlingHttpServletResponse response) {
        response.setHeader("Cache-Control", "private, no-store");
    }

    // -----------------------------------------------------------------------
    // Request parameter helpers
    // -----------------------------------------------------------------------

    public static int intParam(SlingHttpServletRequest req, String name, int defaultValue) {
        String val = req.getParameter(name);
        if (val == null || val.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static String stringParam(SlingHttpServletRequest req, String name) {
        String val = req.getParameter(name);
        return val == null || val.isBlank() ? null : val.trim();
    }

    // -----------------------------------------------------------------------
    // Request body helpers (minimal flat-JSON parsing without extra deps)
    // -----------------------------------------------------------------------

    /**
     * Reads the full request body into a string.
     * Returns empty string on error; never returns null.
     */
    public static String readBody(SlingHttpServletRequest request) throws IOException {
        return request.getReader().lines()
                .collect(java.util.stream.Collectors.joining("\n"));
    }

    /**
     * Extracts a JSON string value from a raw JSON body string.
     * Works for simple flat JSON objects with unescaped ASCII values.
     * Returns null if the key is not present or the value is JSON null.
     */
    public static String jsonString(String body, String key) {
        // Pattern: "key":"value" or "key": "value" or "key":null
        int ki = body.indexOf("\"" + key + "\"");
        if (ki < 0) return null;
        int colon = body.indexOf(':', ki + key.length() + 2);
        if (colon < 0) return null;
        int start = colon + 1;
        while (start < body.length() && body.charAt(start) == ' ') start++;
        if (start >= body.length()) return null;
        if (body.startsWith("null", start)) return null;
        if (body.charAt(start) != '"') return null;
        // Extract content between quotes, handling basic escape sequences
        StringBuilder sb = new StringBuilder();
        int i = start + 1;
        while (i < body.length()) {
            char c = body.charAt(i);
            if (c == '\\' && i + 1 < body.length()) {
                char esc = body.charAt(i + 1);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    default  -> sb.append(esc);
                }
                i += 2;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    /**
     * Extracts a JSON numeric (long) value from a raw JSON body string.
     * Returns null if the key is absent or non-numeric.
     */
    public static Long jsonLong(String body, String key) {
        int ki = body.indexOf("\"" + key + "\"");
        if (ki < 0) return null;
        int colon = body.indexOf(':', ki + key.length() + 2);
        if (colon < 0) return null;
        int start = colon + 1;
        while (start < body.length() && body.charAt(start) == ' ') start++;
        if (start >= body.length()) return null;
        int end = start;
        while (end < body.length()) {
            char c = body.charAt(end);
            if (c == ',' || c == '}' || c == ']' || c == ' ' || c == '\n') break;
            end++;
        }
        try {
            return Long.parseLong(body.substring(start, end).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // -----------------------------------------------------------------------
    // UUID validation
    // -----------------------------------------------------------------------

    private static final java.util.regex.Pattern UUID_PATTERN =
            java.util.regex.Pattern.compile(
                    "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    public static boolean isValidUuid(String s) {
        return s != null && UUID_PATTERN.matcher(s).matches();
    }
}
