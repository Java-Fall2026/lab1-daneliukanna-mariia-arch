package ua.rental.validation;

import jakarta.validation.*;
import org.junit.jupiter.api.*;
import ua.rental.model.*;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {
 private ValidatorFactory factory; private Validator validator;
 @BeforeEach void setUp(){factory=Validation.buildDefaultValidatorFactory();validator=factory.getValidator();}
 @AfterEach void tearDown(){factory.close();}
 private EquipmentItem valid(){return new EquipmentItem("EQ-123","Valid skis",EquipmentCategory.SKI,200,EquipmentCondition.GOOD);}
 @Test @DisplayName("NotBlank rejects blank equipment name")
 void notBlank(){var item=new EquipmentItem("EQ-123"," ",EquipmentCategory.SKI,200,EquipmentCondition.GOOD);
  assertTrue(validator.validate(item).stream().anyMatch(v->v.getPropertyPath().toString().equals("name")));}
 @Test @DisplayName("Size rejects a short inventory number")
 void size(){var item=new EquipmentItem("A","Valid skis",EquipmentCategory.SKI,200,EquipmentCondition.GOOD);
  assertTrue(validator.validate(item).stream().anyMatch(v->v.getPropertyPath().toString().equals("inventoryNumber")));}
 @Test @DisplayName("Positive rejects zero daily price")
 void positive(){var item=new EquipmentItem("EQ-123","Valid skis",EquipmentCategory.SKI,0,EquipmentCondition.GOOD);
  assertTrue(validator.validate(item).stream().anyMatch(v->v.getPropertyPath().toString().equals("pricePerDay")));}
 @Test @DisplayName("Max rejects an excessive price")
 void max(){var item=new EquipmentItem("EQ-123","Valid skis",EquipmentCategory.SKI,100001,EquipmentCondition.GOOD);
  assertTrue(validator.validate(item).stream().anyMatch(v->v.getPropertyPath().toString().equals("pricePerDay")));}
 @Test @DisplayName("Pattern rejects an invalid passport")
 void pattern(){var customer=new SportsCustomer("bad","Test User","+380501234567");
  assertTrue(validator.validate(customer).stream().anyMatch(v->v.getPropertyPath().toString().equals("passportNumber")));}
 @Test @DisplayName("NotNull rejects missing nested equipment")
 void notNull(){var agreement=new RentalAgreement(null,valid(),LocalDate.now().plusDays(1),LocalDate.now().plusDays(2),10);
  assertTrue(validator.validate(agreement).stream().anyMatch(v->v.getPropertyPath().toString().equals("customer")));}
 @Test @DisplayName("Valid rental period passes cross-field validation")
 void validPeriod(){var a=new RentalAgreement(new SportsCustomer("AA123456","Test User","+380501234567"),valid(),
  LocalDate.now().plusDays(1),LocalDate.now().plusDays(2),10);assertTrue(validator.validate(a).isEmpty());}
 @Test @DisplayName("Invalid rental period fails cross-field validation")
 void invalidPeriod(){var a=new RentalAgreement(new SportsCustomer("AA123456","Test User","+380501234567"),valid(),
  LocalDate.now().plusDays(2),LocalDate.now().plusDays(1),10);assertTrue(validator.validate(a).stream().anyMatch(v->v.getConstraintDescriptor().getAnnotation() instanceof ValidRentalPeriod));}
}
