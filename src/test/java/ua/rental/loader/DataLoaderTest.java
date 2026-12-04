package ua.rental.loader;

import jakarta.validation.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import ua.rental.model.*;
import ua.rental.repository.EquipmentRepository;
import ua.rental.storage.FileStorage;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class DataLoaderTest {
 @TempDir Path temp; private ValidatorFactory factory; private Validator validator;
 @BeforeEach void init(){factory=Validation.buildDefaultValidatorFactory();validator=factory.getValidator();}
 @AfterEach void close(){factory.close();}
 @Test @DisplayName("Invalid records are rejected and valid records enter repository")
 void rejectsInvalidRecords() throws Exception {
  Path file=temp.resolve("mixed.json");
  String json = """
   [
    {"inventoryNumber":"EQ-101","name":"Valid skis","category":"SKI","pricePerDay":200,"condition":"GOOD"},
    {"inventoryNumber":"EQ-102","name":"","category":"SKI","pricePerDay":200,"condition":"GOOD"},
    {"inventoryNumber":"EQ-103","name":"Zero price","category":"SKI","pricePerDay":0,"condition":"GOOD"}
   ]
   """;
  Files.writeString(file,json);
  EquipmentRepository repo=new EquipmentRepository();
  LoadResult result=new DataLoader<>(new FileStorage<>(EquipmentItem.class),repo,validator).load(file);
  assertEquals(3,result.recordsRead());assertEquals(1,result.recordsAdded());
  assertEquals(2,result.recordsRejected());assertEquals(1,repo.size());
 }
 @Test @DisplayName("Duplicate identity is rejected without escaping as an exception")
 void duplicateIsRejected() throws Exception {
  Path file=temp.resolve("duplicates.json");
  String row="{\"inventoryNumber\":\"EQ-111\",\"name\":\"Valid skis\",\"category\":\"SKI\",\"pricePerDay\":200,\"condition\":\"GOOD\"}";
  Files.writeString(file,"["+row+","+row+"]");
  EquipmentRepository repo=new EquipmentRepository();
  LoadResult result=new DataLoader<>(new FileStorage<>(EquipmentItem.class),repo,validator).load(file);
  assertEquals(1,result.recordsAdded());assertEquals(1,result.recordsRejected());assertEquals(1,repo.size());
 }
 @Test @DisplayName("Broken JSON does not stop the loader")
 void brokenFileDoesNotThrow() throws Exception {
  Path file=temp.resolve("broken.json");Files.writeString(file,"[{");
  LoadResult result=new DataLoader<>(new FileStorage<>(EquipmentItem.class),new EquipmentRepository(),validator).load(file);
  assertEquals(1,result.recordsRejected());
 }
 @Test @DisplayName("Missing file does not stop the loader")
 void missingFileDoesNotThrow() {
  LoadResult result=new DataLoader<>(new FileStorage<>(EquipmentItem.class),new EquipmentRepository(),validator).load(temp.resolve("missing.json"));
  assertEquals(1,result.recordsRejected());
 }
}
