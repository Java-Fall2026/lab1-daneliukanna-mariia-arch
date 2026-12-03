package ua.rental;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.rental.model.*;
import ua.rental.repository.*;

import java.time.LocalDate;
import java.util.*;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        EquipmentRepository equipment = new EquipmentRepository();
        EquipmentItem bike = new EquipmentItem("BIKE-02", "Mountain bike", EquipmentCategory.BICYCLE, 350.50, EquipmentCondition.GOOD);
        EquipmentItem ski = new EquipmentItem("SKI-01", "Alpine skis", EquipmentCategory.SKI, 420.25, EquipmentCondition.NEW);
        EquipmentItem board = new EquipmentItem("BOARD-01", "Snowboard", EquipmentCategory.SNOWBOARD, 399.75, EquipmentCondition.GOOD);
        EquipmentItem bike2 = new EquipmentItem("BIKE-01", "City bicycle", EquipmentCategory.BICYCLE, 350.75, EquipmentCondition.FAIR);
        equipment.addAll(List.of(bike, ski, board, bike2));

        SportsCustomer anna = new SportsCustomer("AA100001", "Anna Kovalenko", "+380501111111");
        SportsCustomer ivan = new SportsCustomer("BB200002", "Ivan Petrenko", "+380672222222");
        RentalAgreementRepository agreements = new RentalAgreementRepository();
        agreements.addAll(List.of(
                new RentalAgreement(anna, bike, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 4), 100.50),
                new RentalAgreement(ivan, ski, LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 6), 200.25),
                new RentalAgreement(anna, board, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), 150.00)
        ));

        System.out.println("=== Два доменні репозиторії ===");
        System.out.println("Обладнання: " + equipment.size() + ", договорів: " + agreements.size());

        System.out.println("\n=== Природне сортування ===");
        List<EquipmentItem> naturalEquipment = new ArrayList<>(equipment.findAll());
        Collections.sort(naturalEquipment);
        log.info("Sorted EquipmentItem by natural order; returned {} elements", naturalEquipment.size());
        System.out.println("Обладнання за інвентарним номером: " + naturalEquipment);
        List<RentalAgreement> naturalAgreements = new ArrayList<>(agreements.findAll());
        Collections.sort(naturalAgreements);
        log.info("Sorted RentalAgreement by natural order; returned {} elements", naturalAgreements.size());
        System.out.println("Договори за природним порядком: " + naturalAgreements);

        System.out.println("\n=== Сортування за критеріями ===");
        System.out.println("Обладнання за ціною: " + equipment.sortByPrice());
        System.out.println("Обладнання за станом і ціною за спаданням: " + equipment.sortByConditionThenPriceDescending());
        System.out.println("Договори за датою початку: " + agreements.sortByStartDate());
        System.out.println("Договори за категорією та депозитом: " + agreements.sortByCategoryThenDepositDescending());
        System.out.println("Identity ASC: " + equipment.findAllSortedByIdentity(SortOrder.ASC));
        System.out.println("Identity DESC: " + equipment.findAllSortedByIdentity(SortOrder.DESC));

        System.out.println("\n=== TreeSet з власним компаратором ===");
        TreeSet<EquipmentItem> byCategory = new TreeSet<>(Comparator.comparing(EquipmentItem::getCategory));
        byCategory.add(bike);
        byCategory.add(bike2);
        System.out.println("Два різні велосипеди, але елементів у TreeSet: " + byCategory.size());

        System.out.println("\n=== Пошук ===");
        System.out.println("Назва містить 'bike': " + equipment.searchByName("bike"));
        System.out.println("Ціна від 350 до 400: " + equipment.searchByPriceRange(350, 400));
        System.out.println("BICYCLE і GOOD: " + equipment.searchByCategoryAndCondition(EquipmentCategory.BICYCLE, EquipmentCondition.GOOD));
        System.out.println("Клієнт Anna: " + agreements.searchByCustomerName("Anna"));
        System.out.println("Договори з 1 до 30 листопада: " + agreements.searchByStartDateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
        System.out.println("SKI та депозит від 150: " + agreements.searchByCategoryAndMinimumDeposit(EquipmentCategory.SKI, 150));
        System.out.println("Пошук відсутнього договору: " + agreements.findFirstByCustomerPassport("NO-SUCH-PASSPORT")
                .map(RentalAgreement::toString)
                .orElse("Договір для вказаного паспорта не знайдено."));

        System.out.println("\n=== Групування та агрегація ===");
        System.out.println("Обладнання за категоріями: " + equipment.groupByCategory());
        System.out.println("Кількість за станом: " + equipment.countByCondition());
        System.out.println("Сума денних цін: " + equipment.totalDailyPrice());
        System.out.println("Договори за місяцем: " + agreements.groupByStartMonth());
        System.out.println("Унікальні клієнти (до 5): " + agreements.findUniqueCustomers(5));
        System.out.println("Середній депозит за категорією: " + agreements.averageDepositByCategory());
        System.out.println("Сума депозитів: " + agreements.totalDeposits());

        System.out.println("\n=== Одноразовість Stream ===");
        var oneTimeStream = equipment.stream();
        System.out.println("Кількість у стрімі: " + oneTimeStream.count());
        try {
            oneTimeStream.count();
        } catch (IllegalStateException exception) {
            log.error("Attempted to reuse an already consumed stream", exception);
            System.out.println("Повторне використання стріму спричинило IllegalStateException (перехоплено).");
        }

        EquipmentRepository emptyRepository = new EquipmentRepository();
        System.out.println("Сума цін порожнього репозиторію: " + emptyRepository.totalDailyPrice());
        log.info("Laboratory 5 demonstration completed");
    }
}
