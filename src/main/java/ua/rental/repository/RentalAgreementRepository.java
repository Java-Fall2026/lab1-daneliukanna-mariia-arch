package ua.rental.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.rental.model.EquipmentCategory;
import ua.rental.model.RentalAgreement;
import ua.rental.model.SportsCustomer;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

public class RentalAgreementRepository extends GenericRepository<RentalAgreement> {
    private static final Logger log = LoggerFactory.getLogger(RentalAgreementRepository.class);

    public RentalAgreementRepository() {
        super("RentalAgreement", RentalAgreementRepository::identity);
    }

    private static String identity(RentalAgreement agreement) {
        return agreement.customer().passportNumber() + "-" + agreement.item().getInventoryNumber()
                + "-" + agreement.rentStartDate();
    }

    public List<RentalAgreement> sortByStartDate() {
        List<RentalAgreement> result = findAllSorted(Comparator.comparing(RentalAgreement::rentStartDate));
        log.info("Sorted rental agreements by start date ascending; returned {} elements", result.size());
        return result;
    }

    public List<RentalAgreement> sortByCategoryThenDepositDescending() {
        List<RentalAgreement> result = findAllSorted(Comparator.comparing((RentalAgreement a) -> a.item().getCategory())
                .thenComparing(Comparator.comparingDouble(RentalAgreement::depositPaid).reversed()));
        log.info("Sorted rental agreements by equipment category ascending and deposit descending; returned {} elements",
                result.size());
        return result;
    }

    public List<RentalAgreement> searchByCustomerName(String text) {
        String query = Objects.requireNonNull(text, "Search text must not be null").toLowerCase(Locale.ROOT);
        List<RentalAgreement> result = stream()
                .filter(a -> a.customer().fullName().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(a -> a.customer().fullName()))
                .toList();
        logSearch("customer name contains '" + text + "'", result.size());
        return result;
    }

    public List<RentalAgreement> searchByStartDateRange(LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "Start date must not be null");
        Objects.requireNonNull(to, "End date must not be null");
        if (from.isAfter(to)) throw new IllegalArgumentException("Start date cannot be after end date");
        List<RentalAgreement> result = stream()
                .filter(a -> !a.rentStartDate().isBefore(from) && !a.rentStartDate().isAfter(to))
                .sorted(Comparator.comparing(RentalAgreement::rentStartDate)).toList();
        logSearch("rental start date range " + from + ".." + to, result.size());
        return result;
    }

    public List<RentalAgreement> searchByCategoryAndMinimumDeposit(EquipmentCategory category, double minimumDeposit) {
        List<RentalAgreement> result = stream()
                .filter(a -> a.item().getCategory() == category && a.depositPaid() >= minimumDeposit)
                .sorted(Comparator.comparingDouble(RentalAgreement::depositPaid)).toList();
        logSearch("rental category and minimum deposit", result.size());
        return result;
    }

    public Optional<RentalAgreement> findFirstByCustomerPassport(String passport) {
        Optional<RentalAgreement> result = stream()
                .filter(a -> a.customer().passportNumber().equals(passport)).findFirst();
        if (result.isEmpty()) log.warn("Search by customer passport '{}' returned no result", passport);
        else log.info("Search by customer passport '{}' found one agreement", passport);
        return result;
    }

    public List<SportsCustomer> findUniqueCustomers(int limit) {
        if (limit < 1) throw new IllegalArgumentException("Limit must be positive");
        List<SportsCustomer> result = stream()
                .map(RentalAgreement::customer)
                .distinct()
                .sorted(Comparator.comparing(SportsCustomer::passportNumber))
                .limit(limit)
                .toList();
        log.info("Found up to {} unique customers; returned {} elements", limit, result.size());
        if (result.isEmpty()) log.warn("Unique customer search returned no results");
        return result;
    }

    public Map<YearMonth, List<RentalAgreement>> groupByStartMonth() {
        Map<YearMonth, List<RentalAgreement>> result = stream()
                .collect(Collectors.groupingBy(a -> YearMonth.from(a.rentStartDate())));
        log.info("Grouped rental agreements by start month; created {} groups from {} elements",
                result.size(), result.values().stream().mapToInt(List::size).sum());
        return result;
    }

    public Map<EquipmentCategory, Double> averageDepositByCategory() {
        Map<EquipmentCategory, Double> result = stream().collect(Collectors.groupingBy(
                a -> a.item().getCategory(), Collectors.averagingDouble(RentalAgreement::depositPaid)));
        log.info("Calculated average deposit by equipment category; created {} groups", result.size());
        return result;
    }

    public double totalDeposits() {
        double result = stream().mapToDouble(RentalAgreement::depositPaid).sum();
        log.info("Aggregated total rental deposits: {}", result);
        return result;
    }

    private void logSearch(String criterion, int count) {
        if (count == 0) log.warn("Search by {} returned no results", criterion);
        else log.info("Search by {} found {} elements", criterion, count);
    }
}
