package ua.rental.model;

import jakarta.validation.constraints.*;
import java.util.Comparator;

public record SportsCustomer(
 @NotBlank(message="Номер паспорта не може бути порожнім")
 @Pattern(regexp="[A-Z]{2}[0-9]{6}", message="Номер паспорта має відповідати формату AA123456")
 String passportNumber,
 @NotBlank(message="Ім'я клієнта не може бути порожнім")
 @Size(min=3,max=80,message="Ім'я клієнта має містити від 3 до 80 символів")
 String fullName,
 @NotBlank(message="Телефон не може бути порожнім")
 @Pattern(regexp="\\+380[0-9]{9}",message="Телефон має бути у форматі +380XXXXXXXXX")
 String phone
) implements Comparable<SportsCustomer> {
 private static final Comparator<SportsCustomer> NATURAL_ORDER=Comparator.comparing(SportsCustomer::passportNumber)
   .thenComparing(SportsCustomer::fullName).thenComparing(SportsCustomer::phone);
 @Override public int compareTo(SportsCustomer other){return NATURAL_ORDER.compare(this,other);}
 public static SportsCustomer of(String passportNumber,String fullName,String phone){return new SportsCustomer(passportNumber,fullName,phone);}
}
