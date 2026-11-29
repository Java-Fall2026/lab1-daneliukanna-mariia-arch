package ua.rental.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.rental.model.*;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class Lab5RepositoryTest {
    private EquipmentItem item(String id, String name, EquipmentCategory category, double price, EquipmentCondition condition) {
        return new EquipmentItem(id, name, category, price, condition);
    }

    private EquipmentRepository equipmentRepository() {
        EquipmentRepository repository = new EquipmentRepository();
        repository.addAll(List.of(
                item("A-1", "Mountain bike", EquipmentCategory.BICYCLE, 10.25, EquipmentCondition.GOOD),
                item("B-1", "City bike", EquipmentCategory.BICYCLE, 10.75, EquipmentCondition.GOOD),
                item("C-1", "Alpine skis", EquipmentCategory.SKI, 20.00, EquipmentCondition.NEW)
        ));
        return repository;
    }

    private RentalAgreement agreement(String passport, String name, EquipmentItem item, LocalDate date, double deposit) {
        return new RentalAgreement(new SportsCustomer(passport, name, "+380501234567"),
                item, date, date.plusDays(2), deposit);
    }

    @Test
    @DisplayName("Natural order sorts equipment by inventory number")
    void naturalOrderSortsEquipment() {
        List<EquipmentItem> values = new ArrayList<>(List.of(
                item("Z", "Z", EquipmentCategory.SKI, 1, EquipmentCondition.NEW),
                item("A", "A", EquipmentCategory.SKI, 1, EquipmentCondition.NEW)));
        Collections.sort(values);
        assertEquals(List.of("A", "Z"), values.stream().map(EquipmentItem::getInventoryNumber).toList());
    }

    @Test
    @DisplayName("Multi-level comparator uses the second key")
    void multiLevelComparatorUsesSecondKey() {
        List<EquipmentItem> sorted = equipmentRepository().findAllSorted(
                Comparator.comparing(EquipmentItem::getCategory)
                        .thenComparing(EquipmentItem::getName));

        assertEquals(
                List.of("Alpine skis", "City bike", "Mountain bike"),
                sorted.stream().map(EquipmentItem::getName).toList());
    }

    @Test
    @DisplayName("Identity sort directions are reverses")
    void identityDirectionsAreReverses() {
        EquipmentRepository repository = equipmentRepository();
        List<String> asc = repository.findAllSortedByIdentity(SortOrder.ASC).stream().map(EquipmentItem::getInventoryNumber).toList();
        List<String> desc = repository.findAllSortedByIdentity(SortOrder.DESC).stream().map(EquipmentItem::getInventoryNumber).toList();
        List<String> reversed = new ArrayList<>(asc);
        Collections.reverse(reversed);
        assertEquals(reversed, desc);
    }

    @Test
    @DisplayName("Fractional prices are compared without truncation")
    void fractionalPricesAreComparedPrecisely() {
        List<EquipmentItem> sorted = equipmentRepository().sortByPrice();
        assertEquals(List.of(10.25, 10.75, 20.0), sorted.stream().map(EquipmentItem::getPricePerDay).toList());
    }

    @Test
    @DisplayName("TreeSet treats comparator-equal objects as one element")
    void treeSetUsesComparatorEquality() {
        EquipmentItem first = item("A", "Bike one", EquipmentCategory.BICYCLE, 10, EquipmentCondition.GOOD);
        EquipmentItem second = item("B", "Bike two", EquipmentCategory.BICYCLE, 20, EquipmentCondition.NEW);
        TreeSet<EquipmentItem> set = new TreeSet<>(Comparator.comparing(EquipmentItem::getCategory));
        assertTrue(set.add(first));
        assertFalse(set.add(second));
        assertEquals(1, set.size());
        assertNotEquals(first, second);
    }

    @Test
    @DisplayName("Text search finds partial name")
    void textSearchFindsPartialName() {
        assertEquals(2, equipmentRepository().searchByName("bike").size());
    }

    @Test
    @DisplayName("Numeric range search excludes values outside boundaries")
    void rangeSearchExcludesOutsideValues() {
        List<EquipmentItem> result = equipmentRepository().searchByPriceRange(10.5, 20);
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(i -> i.getPricePerDay() >= 10.5 && i.getPricePerDay() <= 20));
    }

    @Test
    @DisplayName("Two-condition search requires both conditions")
    void twoConditionSearchRequiresBoth() {
        List<EquipmentItem> result = equipmentRepository().searchByCategoryAndCondition(
                EquipmentCategory.BICYCLE, EquipmentCondition.GOOD);
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(i -> i.getCategory() == EquipmentCategory.BICYCLE
                && i.getCondition() == EquipmentCondition.GOOD));
    }

    @Test
    @DisplayName("Optional search returns empty when no agreement matches")
    void optionalSearchReturnsEmpty() {
        RentalAgreementRepository repository = new RentalAgreementRepository();
        assertTrue(repository.findFirstByCustomerPassport("missing").isEmpty());
    }

    @Test
    @DisplayName("Grouping creates expected category groups")
    void groupingCreatesExpectedGroups() {
        Map<EquipmentCategory, List<EquipmentItem>> groups = equipmentRepository().groupByCategory();
        assertEquals(2, groups.size());
        assertEquals(2, groups.get(EquipmentCategory.BICYCLE).size());
    }

    @Test
    @DisplayName("Empty aggregation returns zero")
    void emptyAggregationReturnsZero() {
        assertEquals(0.0, new EquipmentRepository().totalDailyPrice());
    }

    @Test
    @DisplayName("Stream cannot be consumed twice")
    void streamCannotBeConsumedTwice() {
        var stream = equipmentRepository().stream();
        stream.count();
        assertThrows(IllegalStateException.class, stream::count);
    }

    @Test
    @DisplayName("Agreement date search includes only the requested interval")
    void agreementDateRangeIsInclusive() {
        EquipmentItem bike = item("X", "Bike", EquipmentCategory.BICYCLE, 5, EquipmentCondition.GOOD);
        RentalAgreementRepository repository = new RentalAgreementRepository();
        repository.add(agreement("P1", "Anna", bike, LocalDate.of(2026, 1, 1), 10));
        repository.add(agreement("P2", "Bob", bike, LocalDate.of(2026, 1, 10), 10));
        repository.add(agreement("P3", "Cat", bike, LocalDate.of(2026, 1, 20), 10));
        assertEquals(1, repository.searchByStartDateRange(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 15)).size());
    }

    @Test
    @DisplayName("Agreement two-condition search requires category and deposit")
    void agreementTwoConditionSearchRequiresBoth() {
        EquipmentItem bike = item("X", "Bike", EquipmentCategory.BICYCLE, 5, EquipmentCondition.GOOD);
        EquipmentItem ski = item("Y", "Ski", EquipmentCategory.SKI, 5, EquipmentCondition.NEW);
        RentalAgreementRepository repository = new RentalAgreementRepository();
        repository.add(agreement("P1", "Anna", bike, LocalDate.now(), 100));
        repository.add(agreement("P2", "Bob", ski, LocalDate.now(), 10));
        assertTrue(repository.searchByCategoryAndMinimumDeposit(EquipmentCategory.SKI, 50).isEmpty());
    }
}
