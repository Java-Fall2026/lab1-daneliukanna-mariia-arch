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
import java.util.*;


public class Main {
 private static final Logger log=LoggerFactory.getLogger(Main.class);
 public static void main(String[] args) {
  try(ValidatorFactory factory=Validation.buildDefaultValidatorFactory()){
   Validator validator=factory.getValidator();
   AppConfig config=new AppConfig();
   System.out.println("Зчитано конфігурацію app.properties");
   System.out.println("Шляхи з конфігурації:");
   System.out.println("Файл обладнання: " + config.require("equipment.file"));
   System.out.println("Файл договорів: " + config.require("agreements.file"));
   System.out.println("Файл некоректних даних: " + config.require("broken.file"));
   System.out.println("Файл результату: " + config.require("equipment.output"));
   EquipmentRepository equipment=new EquipmentRepository();
   RentalAgreementRepository agreements=new RentalAgreementRepository();
   LoadResult equipmentResult=new DataLoader<>(new FileStorage<>(EquipmentItem.class),equipment,validator)
     .load(Path.of(config.require("equipment.file")));
   LoadResult agreementResult=new DataLoader<>(new FileStorage<>(RentalAgreement.class),agreements,validator)
     .load(Path.of(config.require("agreements.file")));
   printResult("Обладнання",equipmentResult);
   printResult("Договори оренди",agreementResult);
   LoadResult brokenResult = new DataLoader<>(
       new FileStorage<>(EquipmentItem.class),
       new EquipmentRepository(),
       validator).load(Path.of(config.require("broken.file")));

   printResult("Некоректний JSON", brokenResult);
   EquipmentItem extra=new EquipmentItem("NEW-900","Training kayak",EquipmentCategory.KAYAK,275.0,EquipmentCondition.GOOD);
   equipment.addIfAbsent(extra);
   Path output=Path.of(config.require("equipment.output"));
   FileStorage<EquipmentItem> storage=new FileStorage<>(EquipmentItem.class);
   storage.save(output,equipment.findAll());
   EquipmentRepository restored=new EquipmentRepository();
   LoadResult roundTrip=new DataLoader<>(storage,restored,validator).load(output);
   System.out.println("Збережено файл: "+output);
   List<EquipmentItem> originalItems = equipment.findAll().stream()
       .sorted(Comparator.comparing(EquipmentItem::getInventoryNumber))
       .toList();

   List<EquipmentItem> restoredItems = restored.findAll().stream()
       .sorted(Comparator.comparing(EquipmentItem::getInventoryNumber))
       .toList();

   boolean contentMatches = originalItems.size() == restoredItems.size();

   if (contentMatches) {
     for (int i = 0; i < originalItems.size(); i++) {
       EquipmentItem original = originalItems.get(i);
       EquipmentItem copy = restoredItems.get(i);

       if (!Objects.equals(original.getInventoryNumber(), copy.getInventoryNumber())
           || !Objects.equals(original.getName(), copy.getName())
           || original.getCategory() != copy.getCategory()
           || Double.compare(original.getPricePerDay(), copy.getPricePerDay()) != 0
           || original.getCondition() != copy.getCondition()) {
         contentMatches = false;
         break;
       }
     }
   }

   System.out.println("Повторне завантаження: " + roundTrip.recordsAdded()
       + " записів; збіг усіх полів: " + contentMatches);
   log.info("Lab 6 demonstration completed");
  } catch(Exception ex){log.error("Application configuration or execution failed",ex); throw new RuntimeException(ex);}
 }
 private static void printResult(String title,LoadResult result){
  System.out.printf("%s: прочитано %d, додано %d, відкинуто %d%n",title,result.recordsRead(),result.recordsAdded(),result.recordsRejected());
  result.rejected().forEach(r->System.out.println(r));
 }
}
