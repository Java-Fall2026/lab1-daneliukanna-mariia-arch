package ua.rental.storage;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import ua.rental.model.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class FileStorageTest {
 @TempDir Path temp;
 private EquipmentItem sample(){return new EquipmentItem("EQ-100","Test skis",EquipmentCategory.SKI,250,EquipmentCondition.GOOD);}
 @Test @DisplayName("JSON save and load preserve the list")
 void jsonRoundTrip() throws Exception {
  FileStorage<EquipmentItem> storage=new FileStorage<>(EquipmentItem.class);
  Path file=temp.resolve("items.json"); List<EquipmentItem> items=List.of(sample());
  storage.save(file,items); assertEquals(items,storage.load(file));
 }
 @Test @DisplayName("YAML save and load preserve the list")
 void yamlRoundTrip() throws Exception {
  FileStorage<EquipmentItem> storage=new FileStorage<>(EquipmentItem.class);
  Path file=temp.resolve("items.yaml"); List<EquipmentItem> items=List.of(sample());
  storage.save(file,items); assertEquals(items,storage.load(file));
 }
 @Test @DisplayName("Dates are serialized as ISO strings")
 void dateIsIsoString() throws Exception {
  FileStorage<RentalAgreement> storage=new FileStorage<>(RentalAgreement.class);
  var agreement=new RentalAgreement(new SportsCustomer("AA123456","Test User","+380501234567"),
    sample(),LocalDate.of(2027,1,2),LocalDate.of(2027,1,4),100);
  Path file=temp.resolve("agreement.json"); storage.save(file,List.of(agreement));
  assertTrue(Files.readString(file).contains("\"rentStartDate\" : \"2027-01-02\""));
 }
 @Test @DisplayName("Unknown extension is rejected")
 void unknownExtension() {
  assertThrows(IllegalArgumentException.class,()->new FileStorage<>(EquipmentItem.class).load(temp.resolve("x.csv")));
 }
}
