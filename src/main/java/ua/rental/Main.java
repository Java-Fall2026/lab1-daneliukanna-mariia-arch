package ua.rental;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.rental.config.AppConfig;
import ua.rental.loader.*;
import ua.rental.model.*;
import ua.rental.repository.*;
import ua.rental.storage.FileStorage;
import java.nio.file.Path;
import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== Три незалежні репозиторії ===");
        GenericRepository<EquipmentItem> equipmentRepository = new GenericRepository<>(
                EquipmentItem.class, EquipmentItem::getInventoryNumber);
        EquipmentItem bike = new EquipmentItem("DEMO-001", "Гірський велосипед", EquipmentCategory.BICYCLE,
                500.0, EquipmentCondition.GOOD);
        equipmentRepository.add(bike);
        printLookup("Обладнання DEMO-001", equipmentRepository.findByIdentity("DEMO-001").isPresent());
        printLookup("Обладнання UNKNOWN", equipmentRepository.findByIdentity("UNKNOWN").isPresent());

        GenericRepository<SportsCustomer> customerRepository = new GenericRepository<>(
                SportsCustomer.class, SportsCustomer::passportNumber);
        customerRepository.add(new SportsCustomer("AA123456", "Олена Коваль", "+380501112233"));
        printLookup("Клієнт AA123456", customerRepository.findByIdentity("AA123456").isPresent());
        printLookup("Клієнт UNKNOWN", customerRepository.findByIdentity("UNKNOWN").isPresent());

        SportsCustomer customer = new SportsCustomer("BB654321", "Іван Петренко", "+380671234567");
        RentalAgreement agreement = new RentalAgreement(customer, bike, LocalDate.now(), LocalDate.now().plusDays(2), 300.0);
        GenericRepository<RentalAgreement> agreementRepository = new GenericRepository<>(RentalAgreement.class,
                value -> value.customer().passportNumber() + "-" + value.item().getInventoryNumber() + "-" + value.rentStartDate());
        agreementRepository.add(agreement);
        String agreementId = customer.passportNumber() + "-" + bike.getInventoryNumber() + "-" + agreement.rentStartDate();
        printLookup("Договір " + agreementId, agreementRepository.findByIdentity(agreementId).isPresent());
        printLookup("Договір UNKNOWN", agreementRepository.findByIdentity("UNKNOWN").isPresent());

        GenericRepository<ReturnInspection> inspectionRepository = new GenericRepository<>(
                ReturnInspection.class, ReturnInspection::inspectionId);
        inspectionRepository.add(new ReturnInspection("INSP-001", agreement, LocalDate.now().plusDays(2), 0));
        printLookup("Огляд INSP-001", inspectionRepository.findByIdentity("INSP-001").isPresent());
        printLookup("Огляд UNKNOWN", inspectionRepository.findByIdentity("UNKNOWN").isPresent());

        System.out.println("\n=== Завантаження CSV у репозиторій ===");
        EquipmentLoader loader = new EquipmentLoader();
        var loadedEquipment = loader.load(Path.of("data/equipment.csv"));
        GenericRepository<EquipmentItem> csvRepository = new GenericRepository<>(EquipmentItem.class,
                EquipmentItem::getInventoryNumber);
        boolean csvDuplicateRejected = false;
        for (EquipmentItem item : loadedEquipment) {
            if (!csvRepository.addIfAbsent(item) && "SKI-001".equals(item.getInventoryNumber())) {
                csvDuplicateRejected = true;
            }
        }
        System.out.println("З репозиторію завантажено позицій: " + csvRepository.size());
        System.out.println("Рядок-дублікат SKI-001 із CSV: "
                + (csvDuplicateRejected ? "відхилено" : "не виявлено"));

        System.out.println("\n=== Контракт дублікатів ===");
        try {
            csvRepository.add(new EquipmentItem("SKI-001", "Дублікат лиж", EquipmentCategory.SKI,
                    400.0, EquipmentCondition.GOOD));
        } catch (DuplicateIdentityException exception) {
            System.out.println("add перехопив виняток: " + exception.getMessage());
        }
        boolean added = csvRepository.addIfAbsent(new EquipmentItem("SKI-001", "Ще одні лижі",
                EquipmentCategory.SKI, 410.0, EquipmentCondition.GOOD));
        System.out.println("addIfAbsent додав дублікат: " + added);

        System.out.println("\n=== Видалення ===");
        System.out.println("Видалення SKI-001: " + csvRepository.removeByIdentity("SKI-001"));
        System.out.println("Видалення ABSENT: " + csvRepository.removeByIdentity("ABSENT"));
        System.out.println("Підсумковий розмір: " + csvRepository.size());
    }
    private static void printLookup(String label, boolean found) {
        System.out.println(label + ": " + (found ? "знайдено" : "не знайдено"));
    }
import java.util.*;


public class Main {
 private static final Logger log=LoggerFactory.getLogger(Main.class);
 public static void main(String[] args) {
  try(ValidatorFactory factory=Validation.buildDefaultValidatorFactory()){
   Validator validator=factory.getValidator();
   AppConfig config=new AppConfig();
   System.out.println("Зчитано конфігурацію app.properties");
   EquipmentRepository equipment=new EquipmentRepository();
   RentalAgreementRepository agreements=new RentalAgreementRepository();
   LoadResult equipmentResult=new DataLoader<>(new FileStorage<>(EquipmentItem.class),equipment,validator)
     .load(Path.of(config.require("equipment.file")));
   LoadResult agreementResult=new DataLoader<>(new FileStorage<>(RentalAgreement.class),agreements,validator)
     .load(Path.of(config.require("agreements.file")));
   printResult("Обладнання",equipmentResult);
   printResult("Договори оренди",agreementResult);
   new DataLoader<>(new FileStorage<>(EquipmentItem.class),new EquipmentRepository(),validator)
     .load(Path.of(config.require("broken.file")));
   EquipmentItem extra=new EquipmentItem("NEW-900","Training kayak",EquipmentCategory.KAYAK,275.0,EquipmentCondition.GOOD);
   equipment.addIfAbsent(extra);
   Path output=Path.of(config.require("equipment.output"));
   FileStorage<EquipmentItem> storage=new FileStorage<>(EquipmentItem.class);
   storage.save(output,equipment.findAll());
   EquipmentRepository restored=new EquipmentRepository();
   LoadResult roundTrip=new DataLoader<>(storage,restored,validator).load(output);
   System.out.println("Збережено файл: "+output);
   System.out.println("Повторне завантаження: "+roundTrip.recordsAdded()+" записів; збіг вмісту: "+
     new HashSet<>(equipment.findAll()).equals(new HashSet<>(restored.findAll())));
   log.info("Lab 6 demonstration completed");
  } catch(Exception ex){log.error("Application configuration or execution failed",ex); throw new RuntimeException(ex);}
 }
 private static void printResult(String title,LoadResult result){
  System.out.printf("%s: прочитано %d, додано %d, відкинуто %d%n",title,result.recordsRead(),result.recordsAdded(),result.recordsRejected());
  result.rejected().forEach(r->System.out.println(r));
 }
}
