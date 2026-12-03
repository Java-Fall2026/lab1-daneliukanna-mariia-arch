package ua.rental.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.rental.model.EquipmentCategory;
import ua.rental.model.EquipmentCondition;
import ua.rental.model.EquipmentItem;

import java.util.*;
import java.util.stream.Collectors;

public class EquipmentRepository extends GenericRepository<EquipmentItem> {
    private static final Logger log = LoggerFactory.getLogger(EquipmentRepository.class);

    public EquipmentRepository() {
        super("EquipmentItem", EquipmentItem::getInventoryNumber);
    }

    public List<EquipmentItem> sortByPrice() {
        List<EquipmentItem> result = findAllSorted(Comparator.comparingDouble(EquipmentItem::getPricePerDay));
        log.info("Sorted equipment by daily price ascending; returned {} elements", result.size());
        return result;
    }

    public List<EquipmentItem> sortByConditionThenPriceDescending() {
        List<EquipmentItem> result = findAllSorted(Comparator.comparing(EquipmentItem::getCondition)
                .thenComparing(Comparator.comparingDouble(EquipmentItem::getPricePerDay).reversed()));
        log.info("Sorted equipment by condition ascending and daily price descending; returned {} elements", result.size());
        return result;
    }

    public List<EquipmentItem> searchByName(String text) {
        String query = Objects.requireNonNull(text, "Search text must not be null").toLowerCase(Locale.ROOT);
        List<EquipmentItem> result = stream()
                .filter(item -> item.getName().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(EquipmentItem::getName))
                .toList();
        logSearch("equipment name contains '" + text + "'", result.size());
        return result;
    }

    public List<EquipmentItem> searchByPriceRange(double min, double max) {
        if (min > max) throw new IllegalArgumentException("Minimum price cannot exceed maximum price");
        List<EquipmentItem> result = stream()
                .filter(item -> item.getPricePerDay() >= min && item.getPricePerDay() <= max)
                .sorted(Comparator.comparingDouble(EquipmentItem::getPricePerDay)).toList();
        logSearch("equipment price range " + min + ".." + max, result.size());
        return result;
    }

    public List<EquipmentItem> searchByCategoryAndCondition(EquipmentCategory category, EquipmentCondition condition) {
        List<EquipmentItem> result = stream()
                .filter(item -> item.getCategory() == category && item.getCondition() == condition)
                .sorted(Comparator.comparing(EquipmentItem::getInventoryNumber)).toList();
        logSearch("equipment category and condition", result.size());
        return result;
    }

    public Map<EquipmentCategory, List<EquipmentItem>> groupByCategory() {
        Map<EquipmentCategory, List<EquipmentItem>> result = stream()
                .collect(Collectors.groupingBy(EquipmentItem::getCategory));
        log.info("Grouped equipment by category; created {} groups from {} elements",
                result.size(), result.values().stream().mapToInt(List::size).sum());
        return result;
    }

    public Map<EquipmentCondition, Long> countByCondition() {
        Map<EquipmentCondition, Long> result = stream()
                .collect(Collectors.groupingBy(EquipmentItem::getCondition, Collectors.counting()));
        log.info("Counted equipment by condition; created {} groups", result.size());
        return result;
    }

    public double totalDailyPrice() {
        double result = stream().mapToDouble(EquipmentItem::getPricePerDay).sum();
        log.info("Aggregated total daily equipment price: {}", result);
        return result;
    }

    private void logSearch(String criterion, int count) {
        if (count == 0) log.warn("Search by {} returned no results", criterion);
        else log.info("Search by {} found {} elements", criterion, count);
    }
}
