package ua.rental.repository;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import org.slf4j.LoggerFactory;
import ua.rental.model.EquipmentCategory;
import ua.rental.model.EquipmentCondition;
import ua.rental.model.EquipmentItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class SearchBenchmark {
    private static final int REPEATS = 7;
    private static final int WARMUP_ROUNDS = 10;
    private static final int MAP_SEARCHES_PER_BATCH = 10_000;
    private static final int LIST_SEARCHES_PER_BATCH = 100;
    private static volatile Object sink;

    public static void main(String[] args) {
        LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();
        loggerContext.getLogger("ROOT").setLevel(Level.OFF);

        IdentityExtractor<EquipmentItem> extractor = EquipmentItem::getInventoryNumber;
        GenericRepository<EquipmentItem> repository =
                new GenericRepository<>(EquipmentItem.class, extractor);

        for (int i = 0; i < 100_000; i++) {
            repository.add(new EquipmentItem("BENCH-%06d".formatted(i), "Equipment " + i,
                    EquipmentCategory.BICYCLE, 100.0, EquipmentCondition.GOOD));
        }

        List<EquipmentItem> list = repository.findAll();
        String[] identities = {"BENCH-000000", "BENCH-099999", "MISSING-IDENTITY"};
        String[] scenarios = {"First", "Last", "Missing"};

        System.out.println("=== Search Benchmark ===");
        System.out.println("Number of objects: " + list.size());
        System.out.println("Warm-up rounds: " + WARMUP_ROUNDS);
        System.out.println("Map searches per batch: " + MAP_SEARCHES_PER_BATCH);
        System.out.println("List searches per batch: " + LIST_SEARCHES_PER_BATCH);
        System.out.println("Measurement repetitions: " + REPEATS);
        System.out.println();

        for (int i = 0; i < identities.length; i++) {
            String identity = identities[i];
            for (int warm = 0; warm < WARMUP_ROUNDS; warm++) {
                runMapBatch(repository, identity, MAP_SEARCHES_PER_BATCH);
                runListBatch(list, identity, extractor, LIST_SEARCHES_PER_BATCH);
            }

            long[] map = measure(() -> runMapBatch(repository, identity, MAP_SEARCHES_PER_BATCH),
                    MAP_SEARCHES_PER_BATCH);
            long[] linear = measure(() -> runListBatch(list, identity, extractor, LIST_SEARCHES_PER_BATCH),
                    LIST_SEARCHES_PER_BATCH);

            System.out.printf("%s:%n", scenarios[i]);
            System.out.printf("  Map: median=%d ns/search, min=%d ns/search%n", map[0], map[1]);
            System.out.printf("  List: median=%d ns/search, min=%d ns/search%n", linear[0], linear[1]);
            System.out.println();
        }
    }

    private static void runMapBatch(GenericRepository<EquipmentItem> repository,
                                    String identity, int count) {
        for (int i = 0; i < count; i++) sink = repository.findByIdentity(identity);
    }

    private static <E> void runListBatch(List<E> items, String identity,
                                         IdentityExtractor<E> extractor, int count) {
        for (int i = 0; i < count; i++) sink = linearSearch(items, identity, extractor);
    }

    private static long[] measure(Runnable operation, int operationsPerBatch) {
        List<Long> times = new ArrayList<>();
        for (int i = 0; i < REPEATS; i++) {
            long start = System.nanoTime();
            operation.run();
            times.add((System.nanoTime() - start) / operationsPerBatch);
        }
        Collections.sort(times);
        return new long[]{times.get(times.size() / 2), times.get(0)};
    }

    private static <E> Optional<E> linearSearch(List<E> items, String identity,
                                                 IdentityExtractor<E> extractor) {
        for (E item : items) {
            if (identity.equals(extractor.identityOf(item))) return Optional.of(item);
        }
        return Optional.empty();
    }
}
