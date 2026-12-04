
package ua.rental.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.rental.model.*;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class Lab5RepositoryTest {

    private EquipmentItem item(String id, String name, EquipmentCategory category,
                               double price, EquipmentCondition condition) {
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

    private RentalAgreement agreement(String passport, String name, EquipmentItem item,
                                      LocalDate date, double deposit) {
        return new RentalAgreement(
                new SportsCustomer(passport, name, "+380501234567"),
                item, date, date.plusDays(2), deposit
        );
    }

    @Test
    @DisplayName("Natural order sorts equipment by inventory number")
    void naturalOrderSortsEquipment() {
        List<EquipmentItem> values = new ArrayList<>(List.of(
                item("Z", "Z", EquipmentCategory.SKI, 1, EquipmentCondition.NEW),
                item("A", "A", EquipmentCategory.SKI, 1, EquipmentCondition.NEW)
        ));

        Collections.sort(values);

        assertEquals(
                List.of("A", "Z"),
                values.stream().map(EquipmentItem::getInventoryNumber).toList()
        );
    }

    @Test
    @DisplayName("Multi-level comparator uses the second key")
    void multiLevelComparatorUsesSecondKey() {
        List<EquipmentItem> sorted = equipmentRepository().findAllSorted(
                Comparator.comparing(EquipmentItem::getCategory)
                        .thenComparing(EquipmentItem::getName)
        );

        assertEquals(
                List.of("Alpine skis", "City bike", "Mountain bike"),
                sorted.stream().map(EquipmentItem::getName).toList()
        );
    }

    @Test
    @DisplayName("Identity sort directions are reverses")
    void identityDirectionsAreReverses() {
        EquipmentRepository repository = equipmentRepository();

        List<String> asc = repository.findAllSortedByIdentity(SortOrder.ASC)
                .stream()
                .map(EquipmentItem::getInventoryNumber)
                .toList();

        List<String> desc = repository.findAllSortedByIdentity(SortOrder.DESC)
                .stream()
                .map(EquipmentItem::getInventoryNumber)
                .toList();

        List<String> reversed = new ArrayList<>(asc);
        Collections.reverse(reversed);

        assertEquals(reversed, desc);
    }

    @Test
    @DisplayName("Fractional prices are compared without truncation")
    void fractionalPricesAreComparedPrecisely() {
        List<EquipmentItem> sorted = equipmentRepository().sortByPrice();

        assertEquals(
                List.of(10.25, 10.75, 20.0),
                sorted.stream().map(EquipmentItem::getPricePerDay).toList()
        );
    }

    @Test
    @DisplayName("TreeSet treats comparator-equal objects as one element")
    void treeSetUsesComparatorEquality() {
        EquipmentItem first = item(
                "A", "Bike one", EquipmentCategory.BICYCLE, 10, EquipmentCondition.GOOD
        );

        EquipmentItem second = item(
                "B", "Bike two", EquipmentCategory.BICYCLE, 20, EquipmentCondition.NEW
        );

        TreeSet<EquipmentItem> set = new TreeSet<>(
                Comparator.comparing(EquipmentItem::getCategory)
        );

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
    void rangeSearchIncludesBoundariesAndExcludesValuesBeyondThem() {
        EquipmentRepository repository = new EquipmentRepository();

        repository.addAll(List.of(
                item("BEFORE", "Below minimum", EquipmentCategory.BICYCLE, 9.99, EquipmentCondition.GOOD),
                item("MIN", "At minimum", EquipmentCategory.BICYCLE, 10.00, EquipmentCondition.GOOD),
                item("INSIDE", "Inside range", EquipmentCategory.BICYCLE, 15.00, EquipmentCondition.GOOD),
                item("MAX", "At maximum", EquipmentCategory.BICYCLE, 20.00, EquipmentCondition.GOOD),
                item("AFTER", "Above maximum", EquipmentCategory.BICYCLE, 20.01, EquipmentCondition.GOOD)
        ));

        List<EquipmentItem> result = repository.searchByPriceRange(10.00, 20.00);

        assertEquals(
                List.of("MIN", "INSIDE", "MAX"),
                result.stream().map(EquipmentItem::getInventoryNumber).toList()
        );
    }

    @Test
    @DisplayName("Two-condition search requires both conditions")
    void twoConditionSearchRequiresBoth() {
        List<EquipmentItem> result = equipmentRepository()
                .searchByCategoryAndCondition(
                        EquipmentCategory.BICYCLE,
                        EquipmentCondition.GOOD
                );

        assertEquals(2, result.size());

        assertTrue(result.stream().allMatch(i ->
                i.getCategory() == EquipmentCategory.BICYCLE
                        && i.getCondition() == EquipmentCondition.GOOD
        ));
    }

    @Test
    @DisplayName("Optional search returns empty when no agreement matches")
    void optionalSearchReturnsEmpty() {
        RentalAgreementRepository repository = new RentalAgreementRepository();

        assertTrue(repository.findFirstByCustomerPassport("missing").isEmpty());
    }

    @Test
    @DisplayName("Unique customer search removes duplicates and respects the limit")
    void uniqueCustomerSearchRemovesDuplicatesAndRespectsLimit() {
        EquipmentItem bike = item(
                "X", "Bike", EquipmentCategory.BICYCLE, 5, EquipmentCondition.GOOD
        );

        RentalAgreementRepository repository = new RentalAgreementRepository();

        repository.add(agreement("P1", "Anna", bike, LocalDate.of(2026, 1, 1), 10));
        repository.add(agreement("P1", "Anna", bike, LocalDate.of(2026, 1, 2), 10));
        repository.add(agreement("P2", "Bob", bike, LocalDate.of(2026, 1, 3), 10));

        List<SportsCustomer> result = repository.findUniqueCustomers(1);

        assertEquals(1, result.size());
        assertEquals("P1", result.get(0).passportNumber());
    }

    @Test
    @DisplayName("Grouping creates expected category groups")
    void groupingCreatesExpectedGroups() {
        Map<EquipmentCategory, List<EquipmentItem>> groups =
                equipmentRepository().groupByCategory();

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
    void agreementDateRangeIncludesBoundariesAndExcludesDatesBeyondThem() {
        EquipmentItem bike = item(
                "X", "Bike", EquipmentCategory.BICYCLE, 5, EquipmentCondition.GOOD
        );

        RentalAgreementRepository repository = new RentalAgreementRepository();

        repository.add(agreement("P0", "Before", bike, LocalDate.of(2025, 12, 31), 10));
        repository.add(agreement("P1", "Start boundary", bike, LocalDate.of(2026, 1, 1), 10));
        repository.add(agreement("P2", "Inside", bike, LocalDate.of(2026, 1, 10), 10));
        repository.add(agreement("P3", "End boundary", bike, LocalDate.of(2026, 1, 20), 10));
        repository.add(agreement("P4", "After", bike, LocalDate.of(2026, 1, 21), 10));

        List<RentalAgreement> result = repository.searchByStartDateRange(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 20)
        );

        assertEquals(3, result.size());
        assertEquals(LocalDate.of(2026, 1, 1), result.get(0).rentStartDate());
        assertEquals(LocalDate.of(2026, 1, 20), result.get(2).rentStartDate());
    }

    @Test
    @DisplayName("Agreement two-condition search requires category and deposit")
    void agreementTwoConditionSearchRequiresBoth() {
        EquipmentItem bike = item(
                "X", "Bike", EquipmentCategory.BICYCLE, 5, EquipmentCondition.GOOD
        );

        EquipmentItem ski = item(
                "Y", "Ski", EquipmentCategory.SKI, 5, EquipmentCondition.NEW
        );

        RentalAgreementRepository repository = new RentalAgreementRepository();

        repository.add(agreement("P1", "Anna", bike, LocalDate.now(), 100));
        repository.add(agreement("P2", "Bob", ski, LocalDate.now(), 10));

        assertTrue(
                repository.searchByCategoryAndMinimumDeposit(
                        EquipmentCategory.SKI, 50
                ).isEmpty()
        );
    }
}
