package ua.rental.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.rental.model.EquipmentCategory;
import ua.rental.model.RentalAgreement;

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
        return findAllSorted(Comparator.comparing(RentalAgreement::rentStartDate));
    }

    public List<RentalAgreement> sortByCategoryThenDepositDescending() {
        return findAllSorted(Comparator.comparing((RentalAgreement a) -> a.item().getCategory())
                .thenComparing(Comparator.comparingDouble(RentalAgreement::depositPaid).reversed()));
    }

    public List<RentalAgreement> searchByCustomerName(String text) {
        String query = Objects.requireNonNull(text, "Search text must not be null").toLowerCase(Locale.ROOT);
        List<RentalAgreement> result = stream()
                .filter(a -> a.customer().fullName().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(a -> a.customer().fullName()))
                .distinct().limit(100).toList();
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

    public Map<YearMonth, List<RentalAgreement>> groupByStartMonth() {
        return stream().collect(Collectors.groupingBy(a -> YearMonth.from(a.rentStartDate())));
    }

    public Map<EquipmentCategory, Double> averageDepositByCategory() {
        return stream().collect(Collectors.groupingBy(a -> a.item().getCategory(),
                Collectors.averagingDouble(RentalAgreement::depositPaid)));
    }

    public double totalDeposits() {
        return stream().mapToDouble(RentalAgreement::depositPaid).sum();
    }

    private void logSearch(String criterion, int count) {
        if (count == 0) log.warn("Search by {} returned no results", criterion);
        else log.info("Search by {} found {} elements", criterion, count);
    }
}
