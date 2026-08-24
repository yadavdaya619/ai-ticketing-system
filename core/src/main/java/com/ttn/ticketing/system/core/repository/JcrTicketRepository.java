package com.ttn.ticketing.system.core.repository;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.domain.PagedResult;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.domain.TicketPriority;
import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.users.TicketAssigneeValidator;
import com.ttn.ticketing.system.core.validation.TicketValidator;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.ModifiableValueMap;
import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import javax.jcr.Node;
import javax.jcr.NodeIterator;
import javax.jcr.RepositoryException;
import javax.jcr.Session;
import javax.jcr.ValueFactory;
import javax.jcr.query.Query;
import javax.jcr.query.QueryManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.COMMENTS;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_ASSIGNED_TO;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_CREATED_AT;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_CREATED_BY;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_DESCRIPTION;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_ID;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_MESSAGE;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_PRIORITY;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_REVISION;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_STATUS;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_TICKET_ID;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_TITLE;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_TITLE_LOWER;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_UPDATED_AT;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.SUBSERVICE_TICKETS;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.TICKETS_ROOT;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.TICKET_RESOURCE_TYPE;

/**
 * JCR-backed ticket repository. Runtime writes are restricted to the mutable ticket data root.
 */
@Component(service = TicketRepository.class)
public class JcrTicketRepository implements TicketRepository {

    private static final String JCR_PRIMARY_TYPE = "jcr:primaryType";
    private static final String SLING_RESOURCE_TYPE = "sling:resourceType";
    private static final String NT_UNSTRUCTURED = "nt:unstructured";

    private final TicketMapper mapper = new TicketMapper();
    private Clock clock = Clock.systemUTC();

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private ResourceResolverFactory resolverFactory;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private TicketAssigneeValidator assigneeValidator;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private TicketValidator ticketValidator;

    public JcrTicketRepository() {
        // OSGi DS
    }

    JcrTicketRepository(ResourceResolverFactory resolverFactory,
                        TicketAssigneeValidator assigneeValidator,
                        TicketValidator ticketValidator,
                        Clock clock) {
        this.resolverFactory = resolverFactory;
        this.assigneeValidator = assigneeValidator;
        this.ticketValidator = ticketValidator;
        this.clock = clock;
    }

    @Override
    public Ticket create(Ticket ticket) {
        assigneeValidator.validate(ticket.getAssignedTo());
        Ticket persisted = ticket.toBuilder()
                .status(TicketStatus.OPEN)
                .revision(1L)
                .build();

        try (ResourceResolver resolver = serviceResolver()) {
            Resource root = resolver.getResource(TICKETS_ROOT);
            if (root == null) {
                throw TicketException.internalError("Ticket data root is not available.", null);
            }
            if (resolver.getResource(ticketPath(persisted.getId())) != null) {
                throw TicketException.validationFailed(
                        Map.of(PN_ID, "A ticket with this ID already exists."));
            }

            Resource ticketResource = resolver.create(root, persisted.getId(), ticketProperties(persisted));
            resolver.create(ticketResource, COMMENTS,
                    Map.of(JCR_PRIMARY_TYPE, NT_UNSTRUCTURED));
            resolver.commit();
            return mapper.toTicket(ticketResource);
        } catch (LoginException | PersistenceException e) {
            throw TicketException.internalError("Unable to create ticket.", e);
        }
    }

    @Override
    public Optional<Ticket> findById(String ticketId) {
        if (!isUuid(ticketId)) {
            return Optional.empty();
        }
        try (ResourceResolver resolver = serviceResolver()) {
            Resource resource = resolver.getResource(ticketPath(ticketId));
            return resource == null ? Optional.empty() : Optional.of(mapper.toTicket(resource));
        } catch (LoginException e) {
            throw TicketException.internalError("Unable to read ticket.", e);
        }
    }

    @Override
    public Ticket updateFields(String ticketId, long expectedRevision, String title,
                               String description, TicketPriority priority, String assignedTo) {
        assigneeValidator.validate(assignedTo);
        try (ResourceResolver resolver = serviceResolver()) {
            Resource ticketResource = requiredTicket(resolver, ticketId);
            ModifiableValueMap values = mutableValues(ticketResource);
            assertRevision(ticketId, expectedRevision, values);

            values.put(PN_TITLE, title.trim());
            values.put(PN_TITLE_LOWER, ticketValidator.toTitleLower(title));
            values.put(PN_DESCRIPTION, description.trim());
            values.put(PN_PRIORITY, priority.name());
            if (assignedTo == null) {
                values.remove(PN_ASSIGNED_TO);
            } else {
                values.put(PN_ASSIGNED_TO, assignedTo);
            }
            touch(values);
            resolver.commit();
            return mapper.toTicket(ticketResource);
        } catch (LoginException | PersistenceException e) {
            throw TicketException.internalError("Unable to update ticket.", e);
        }
    }

    @Override
    public Ticket updateStatus(String ticketId, long expectedRevision, TicketStatus status) {
        try (ResourceResolver resolver = serviceResolver()) {
            Resource ticketResource = requiredTicket(resolver, ticketId);
            ModifiableValueMap values = mutableValues(ticketResource);
            assertRevision(ticketId, expectedRevision, values);
            values.put(PN_STATUS, status.name());
            touch(values);
            resolver.commit();
            return mapper.toTicket(ticketResource);
        } catch (LoginException | PersistenceException e) {
            throw TicketException.internalError("Unable to update ticket status.", e);
        }
    }

    @Override
    public PagedResult<Ticket> search(TicketSearchCriteria criteria) {
        try (ResourceResolver resolver = serviceResolver()) {
            Session session = resolver.adaptTo(Session.class);
            if (session == null) {
                throw TicketException.internalError("JCR session is unavailable.", null);
            }

            Query query = createSearchQuery(session, criteria);
            query.setOffset(criteria.offset());
            query.setLimit((long) criteria.pageSize() + 1L);

            List<Ticket> tickets = new ArrayList<>(criteria.pageSize() + 1);
            NodeIterator nodes = query.execute().getNodes();
            while (nodes.hasNext() && tickets.size() <= criteria.pageSize()) {
                Node node = nodes.nextNode();
                Resource resource = resolver.getResource(node.getPath());
                if (resource != null) {
                    tickets.add(mapper.toTicket(resource));
                }
            }
            return PagedResult.fromOversizedList(tickets, criteria.page(), criteria.pageSize());
        } catch (LoginException | RepositoryException e) {
            throw TicketException.internalError("Unable to search tickets.", e);
        }
    }

    @Override
    public Comment addComment(Comment comment, long expectedRevision) {
        try (ResourceResolver resolver = serviceResolver()) {
            Resource ticketResource = requiredTicket(resolver, comment.getTicketId());
            ModifiableValueMap ticketValues = mutableValues(ticketResource);
            assertRevision(comment.getTicketId(), expectedRevision, ticketValues);

            Resource comments = ticketResource.getChild(COMMENTS);
            if (comments == null) {
                comments = resolver.create(ticketResource, COMMENTS,
                        Map.of(JCR_PRIMARY_TYPE, NT_UNSTRUCTURED));
            }
            Resource commentResource = resolver.create(
                    comments, comment.getId(), commentProperties(comment));
            touch(ticketValues);
            resolver.commit();
            return mapper.toComment(commentResource);
        } catch (LoginException | PersistenceException e) {
            throw TicketException.internalError("Unable to add ticket comment.", e);
        }
    }

    @Override
    public List<Comment> listComments(String ticketId) {
        try (ResourceResolver resolver = serviceResolver()) {
            Resource ticketResource = requiredTicket(resolver, ticketId);
            Resource comments = ticketResource.getChild(COMMENTS);
            if (comments == null) {
                return List.of();
            }

            List<Comment> result = new ArrayList<>();
            comments.getChildren().forEach(resource -> result.add(mapper.toComment(resource)));
            result.sort(Comparator.comparing(Comment::getCreatedAt));
            return List.copyOf(result);
        } catch (LoginException e) {
            throw TicketException.internalError("Unable to read ticket comments.", e);
        }
    }

    private Query createSearchQuery(Session session, TicketSearchCriteria criteria)
            throws RepositoryException {
        StringBuilder statement = new StringBuilder(
                "SELECT * FROM [nt:unstructured] AS ticket "
                        + "WHERE ISCHILDNODE(ticket, '"
                        + TICKETS_ROOT
                        + "') AND ticket.[sling:resourceType] = $resourceType");
        if (criteria.status() != null) {
            statement.append(" AND ticket.[status] = $status");
        }
        if (criteria.query() != null) {
            statement.append(" AND ticket.[titleLower] LIKE $titlePattern");
        }
        statement.append(" ORDER BY ticket.[updatedAt] DESC");

        QueryManager queryManager = session.getWorkspace().getQueryManager();
        Query query = queryManager.createQuery(statement.toString(), Query.JCR_SQL2);
        ValueFactory values = session.getValueFactory();
        query.bindValue("resourceType", values.createValue(TICKET_RESOURCE_TYPE));
        if (criteria.status() != null) {
            query.bindValue("status", values.createValue(criteria.status().name()));
        }
        if (criteria.query() != null) {
            query.bindValue("titlePattern",
                    values.createValue("%" + escapeLike(criteria.query()) + "%"));
        }
        return query;
    }

    private Resource requiredTicket(ResourceResolver resolver, String ticketId) {
        Resource resource = isUuid(ticketId) ? resolver.getResource(ticketPath(ticketId)) : null;
        if (resource == null) {
            throw TicketException.notFound(ticketId);
        }
        return resource;
    }

    private ModifiableValueMap mutableValues(Resource resource) {
        ModifiableValueMap values = resource.adaptTo(ModifiableValueMap.class);
        if (values == null) {
            throw TicketException.internalError("Ticket resource is not writable.", null);
        }
        return values;
    }

    private void assertRevision(String ticketId, long expectedRevision, ModifiableValueMap values) {
        long currentRevision = values.get(PN_REVISION, 0L);
        if (currentRevision != expectedRevision) {
            throw TicketException.versionConflict(ticketId);
        }
    }

    private void touch(ModifiableValueMap values) {
        long currentRevision = values.get(PN_REVISION, 0L);
        values.put(PN_REVISION, currentRevision + 1L);
        values.put(PN_UPDATED_AT, calendar(clock.instant()));
    }

    private Map<String, Object> ticketProperties(Ticket ticket) {
        Map<String, Object> properties = new HashMap<>();
        properties.put(JCR_PRIMARY_TYPE, NT_UNSTRUCTURED);
        properties.put(SLING_RESOURCE_TYPE, TICKET_RESOURCE_TYPE);
        properties.put(PN_ID, ticket.getId());
        properties.put(PN_TITLE, ticket.getTitle().trim());
        properties.put(PN_TITLE_LOWER, ticketValidator.toTitleLower(ticket.getTitle()));
        properties.put(PN_DESCRIPTION, ticket.getDescription().trim());
        properties.put(PN_PRIORITY, ticket.getPriority().name());
        properties.put(PN_STATUS, TicketStatus.OPEN.name());
        if (ticket.getAssignedTo() != null) {
            properties.put(PN_ASSIGNED_TO, ticket.getAssignedTo());
        }
        properties.put(PN_CREATED_BY, ticket.getCreatedBy());
        properties.put(PN_CREATED_AT, calendar(ticket.getCreatedAt()));
        properties.put(PN_UPDATED_AT, calendar(ticket.getUpdatedAt()));
        properties.put(PN_REVISION, 1L);
        return properties;
    }

    private Map<String, Object> commentProperties(Comment comment) {
        Map<String, Object> properties = new HashMap<>();
        properties.put(JCR_PRIMARY_TYPE, NT_UNSTRUCTURED);
        properties.put(PN_ID, comment.getId());
        properties.put(PN_TICKET_ID, comment.getTicketId());
        properties.put(PN_MESSAGE, comment.getMessage().trim());
        properties.put(PN_CREATED_BY, comment.getCreatedBy());
        properties.put(PN_CREATED_AT, calendar(comment.getCreatedAt()));
        return properties;
    }

    private ResourceResolver serviceResolver() throws LoginException {
        return resolverFactory.getServiceResourceResolver(
                Collections.singletonMap(ResourceResolverFactory.SUBSERVICE, SUBSERVICE_TICKETS));
    }

    private Calendar calendar(Instant instant) {
        return GregorianCalendar.from(ZonedDateTime.ofInstant(instant, ZoneOffset.UTC));
    }

    private String ticketPath(String ticketId) {
        return TICKETS_ROOT + '/' + ticketId;
    }

    private boolean isUuid(String value) {
        if (value == null) {
            return false;
        }
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
