package ua.rental;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation; import jakarta.validation.Validator; import jakarta.validation.ValidatorFactory;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import ua.rental.api.*; import ua.rental.config.AppConfig; import ua.rental.loader.*; import ua.rental.model.*;
import ua.rental.repository.*; import ua.rental.storage.*;
import java.nio.file.Path;
public class Main {
 private static final Logger log=LoggerFactory.getLogger(Main.class);
 public static void main(String[] args){
  try(ValidatorFactory factory=Validation.buildDefaultValidatorFactory()){
   Validator validator=factory.getValidator(); AppConfig config=new AppConfig();
   EquipmentRepository equipment=new EquipmentRepository(); RentalAgreementRepository agreements=new RentalAgreementRepository();
   LoadResult e=new DataLoader<>(new FileStorage<>(EquipmentItem.class),equipment,validator).load(Path.of(config.require("equipment.file")));
   LoadResult a=new DataLoader<>(new FileStorage<>(RentalAgreement.class),agreements,validator).load(Path.of(config.require("agreements.file")));
   print("Обладнання",e);print("Договори оренди",a);
   ObjectMapper mapper=MapperFactory.jsonMapper(); JsonSupport json=new JsonSupport(mapper,validator);
   ApiServer server=new ApiServer(config.requireInt("server.port"),equipment,agreements,json);
   server.start();System.out.println("Сервер запущено: http://localhost:"+server.port());
   Runtime.getRuntime().addShutdownHook(new Thread(()->{
    try{server.stop();new FileStorage<>(EquipmentItem.class).save(Path.of(config.require("equipment.output")),equipment.findAll());
     new FileStorage<>(RentalAgreement.class).save(Path.of(config.require("agreements.output")),agreements.findAll());
     System.out.println("Дані збережено.");
    }catch(Exception ex){log.error("Could not stop server or save data",ex);}
   }));
   Thread.currentThread().join();
  }catch(Exception ex){log.error("Application startup failed",ex);throw new RuntimeException(ex);}
 }
 private static void print(String title,LoadResult r){System.out.printf("%s: прочитано %d, додано %d, відкинуто %d%n",title,r.recordsRead(),r.recordsAdded(),r.recordsRejected());}
}
