package com.stockwise.util;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Generic query, filtering, sorting, and pagination utility demonstrating
 * Java Generics, bounded wildcards, Lambda expressions, and the Stream API.
 */
public class RepositoryPager<T> {

    /**
     * Generic paginated result container.
     */
    public static class PageResult<E> {
        private final List<E> items;
        private final int page;
        private final int pageSize;
        private final long totalFiltered;

        public PageResult(List<E> items, int page, int pageSize, long totalFiltered) {
            this.items = items;
            this.page = page;
            this.pageSize = pageSize;
            this.totalFiltered = totalFiltered;
        }

        public List<E> getItems() { return items; }
        public int getPage() { return page; }
        public int getPageSize() { return pageSize; }
        public long getTotalFiltered() { return totalFiltered; }
        public int getTotalPages() {
            return pageSize <= 0 ? 1 : (int) Math.max(1, Math.ceil((double) totalFiltered / pageSize));
        }
    }

    private final Collection<? extends T> source;

    public RepositoryPager(Collection<? extends T> source) {
        this.source = Objects.requireNonNull(source, "Source collection cannot be null");
    }

    /**
     * Filters, sorts, and paginates a collection using Stream intermediate operations:
     * filter(), sorted(), distinct(), skip(), and limit().
     */
    public PageResult<T> query(Predicate<? super T> filter,
                               Comparator<? super T> sorter,
                               int page,
                               int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, pageSize);

        Stream<? extends T> filteredStream = source.stream();
        if (filter != null) {
            filteredStream = filteredStream.filter(filter);
        }
        List<T> allMatching = (sorter != null)
                ? filteredStream.sorted(sorter).distinct().collect(Collectors.toList())
                : filteredStream.distinct().collect(Collectors.toList());

        long offset = (long) (safePage - 1) * safeSize;
        List<T> pageItems = allMatching.stream()
                .skip(offset)
                .limit(safeSize)
                .collect(Collectors.toList());

        return new PageResult<>(pageItems, safePage, safeSize, allMatching.size());
    }

    /**
     * Extracts sorted distinct projected values using map(), distinct(), and sorted().
     */
    public <R extends Comparable<? super R>> List<R> extractDistinctSorted(Function<? super T, ? extends R> mapper) {
        return source.stream()
                .map(mapper)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }
}

