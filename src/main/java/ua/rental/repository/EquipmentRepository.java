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
        return findAllSorted(Comparator.comparingDouble(EquipmentItem::getPricePerDay));
    }

    public List<EquipmentItem> sortByConditionThenPriceDescending() {
        return findAllSorted(Comparator.comparing(EquipmentItem::getCondition)
                .thenComparing(Comparator.comparingDouble(EquipmentItem::getPricePerDay).reversed()));
    }

    public List<EquipmentItem> searchByName(String text) {
        String query = Objects.requireNonNull(text, "Search text must not be null").toLowerCase(Locale.ROOT);
        List<EquipmentItem> result = stream()
                .filter(item -> item.getName().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(EquipmentItem::getName))
                .distinct().limit(100).toList();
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
        return stream().collect(Collectors.groupingBy(EquipmentItem::getCategory));
    }

    public Map<EquipmentCondition, Long> countByCondition() {
        return stream().collect(Collectors.groupingBy(EquipmentItem::getCondition, Collectors.counting()));
    }

    public double totalDailyPrice() {
        return stream().mapToDouble(EquipmentItem::getPricePerDay).sum();
    }

    private void logSearch(String criterion, int count) {
        if (count == 0) log.warn("Search by {} returned no results", criterion);
        else log.info("Search by {} found {} elements", criterion, count);
    }
}
