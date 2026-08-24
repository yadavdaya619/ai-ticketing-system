package com.ttn.ticketing.system.core.domain;

import java.util.List;
import java.util.Objects;

/**
 * Immutable wrapper for a bounded page of results returned by list operations.
 *
 * @param <T> the type of items in the page
 */
public final class PagedResult<T> {

    private final List<T> items;
    private final int page;
    private final int pageSize;
    private final boolean hasMore;

    public PagedResult(List<T> items, int page, int pageSize, boolean hasMore) {
        this.items    = List.copyOf(Objects.requireNonNull(items, "items"));
        this.page     = page;
        this.pageSize = pageSize;
        this.hasMore  = hasMore;
    }

    /**
     * Creates a paged result from a raw list retrieved with a (pageSize + 1) query limit.
     * If items has more than pageSize entries, the extra item is stripped and hasMore is true.
     */
    public static <T> PagedResult<T> fromOversizedList(List<T> rawItems, int page, int pageSize) {
        boolean more = rawItems.size() > pageSize;
        List<T> trimmed = more ? rawItems.subList(0, pageSize) : rawItems;
        return new PagedResult<>(trimmed, page, pageSize, more);
    }

    public List<T> getItems()   { return items; }
    public int getPage()        { return page; }
    public int getPageSize()    { return pageSize; }
    public boolean isHasMore()  { return hasMore; }

    @Override
    public String toString() {
        return "PagedResult{page=" + page + ", pageSize=" + pageSize
                + ", count=" + items.size() + ", hasMore=" + hasMore + '}';
    }
}
