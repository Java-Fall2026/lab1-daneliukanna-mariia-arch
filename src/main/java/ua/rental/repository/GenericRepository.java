package ua.rental.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Stream;

public class GenericRepository<T> {

    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final String typeName;
    private final IdentityExtractor<T> extractor;
    private final Map<String, T> items = new LinkedHashMap<>();

    public GenericRepository(Class<T> type, IdentityExtractor<T> extractor) {
        if (type == null || extractor == null) {
            throw new IllegalArgumentException(
                    "Type and identity extractor must not be null");
        }

        this.typeName = type.getSimpleName();
        this.extractor = extractor;
    }

    public GenericRepository(String typeName, IdentityExtractor<T> extractor) {
        if (typeName == null || typeName.isBlank() || extractor == null) {
            throw new IllegalArgumentException(
                    "Type name and identity extractor must be valid");
        }

        this.typeName = typeName;
        this.extractor = extractor;
    }

    public synchronized void add(T item) {
        String identity = requireIdentity(item);

        if (items.containsKey(identity)) {
            DuplicateIdentityException exception = new DuplicateIdentityException(identity, typeName);

            log.warn("Rejected duplicate identity '{}' for {}", identity, typeName);
            log.error("Repository add failed: {}", exception.getMessage());

            throw exception;
        }

        items.put(identity, item);
        log.info("Added {} with identity '{}'", typeName, identity);
    }

    public synchronized boolean addIfAbsent(T item) {
        String identity = requireIdentity(item);

        if (items.containsKey(identity)) {
            log.warn("Rejected duplicate identity '{}' for {}", identity, typeName);
            return false;
        }

        items.put(identity, item);
        log.info("Added {} with identity '{}'", typeName, identity);

        return true;
    }

    public void addAll(Collection<T> values) {
        if (values == null) {
            throw new IllegalArgumentException(
                    "Items collection must not be null");
        }

        values.forEach(this::add);
    }

    public synchronized boolean replace(T item) {
        String identity = requireIdentity(item);

        if (!items.containsKey(identity)) {
            log.warn("Cannot replace missing {} with identity '{}'",
                    typeName, identity);
            return false;
        }

        items.put(identity, item);
        log.info("Replaced {} with identity '{}'", typeName, identity);

        return true;
    }

    public String identityOf(T item) {
        return requireIdentity(item);
    }

    public synchronized boolean removeByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            throw new IllegalArgumentException(
                    "Identity must not be blank");
        }

        T removed = items.remove(identity);

        if (removed == null) {
            log.warn("No {} found for identity '{}'", typeName, identity);
            return false;
        }

        log.info("Removed {} with identity '{}'", typeName, identity);

        return true;
    }

    public synchronized Optional<T> findByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            throw new IllegalArgumentException(
                    "Identity must not be blank");
        }

        Optional<T> found = items.values().stream()
                .filter(item -> identity.equals(extractor.identityOf(item)))
                .findFirst();

        if (found.isEmpty()) {
            log.warn("No {} found for identity '{}'", typeName, identity);
        } else {
            log.info("Found {} with identity '{}'", typeName, identity);
        }

        return found;
    }

    public synchronized List<T> findAll() {
        return Collections.unmodifiableList(
                new ArrayList<>(items.values()));
    }

    public synchronized Stream<T> stream() {
        return new ArrayList<>(items.values()).stream();
    }

    public synchronized List<T> findAllSorted(Comparator<T> comparator) {
        Objects.requireNonNull(comparator, "Comparator must not be null");

        List<T> result = stream()
                .sorted(comparator)
                .toList();

        log.info("Sorted {} by custom comparator; returned {} elements",
                typeName, result.size());

        return result;
    }

    public synchronized List<T> findAllSortedByIdentity(SortOrder order) {
        Objects.requireNonNull(order, "Sort order must not be null");

        Comparator<String> comparator = Comparator.naturalOrder();

        if (order == SortOrder.DESC) {
            comparator = comparator.reversed();
        }

        List<T> result = stream()
                .sorted(Comparator.comparing(
                        extractor::identityOf, comparator))
                .toList();

        log.info("Sorted {} by identity {}: {} elements",
                typeName, order, result.size());

        return result;
    }

    public synchronized int size() {
        return items.size();
    }

    private String requireIdentity(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item must not be null");
        }

        String identity = extractor.identityOf(item);

        if (identity == null || identity.isBlank()) {
            throw new IllegalArgumentException(
                    "Item identity must not be blank");
        }

        return identity;
    }
}