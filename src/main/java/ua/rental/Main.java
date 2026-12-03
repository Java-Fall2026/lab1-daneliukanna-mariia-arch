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
