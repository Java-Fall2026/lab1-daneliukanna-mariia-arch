package ua.rental.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;
import ua.common.BaseEntity;import ua.rental.util.RentalUtils;
import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)public final class EquipmentItem extends BaseEntity implements Comparable<EquipmentItem> {
    @NotBlank(message = "Інвентарний номер не може бути порожнім")
    @Size(min = 3, max = 20, message = "Інвентарний номер має містити від 3 до 20 символів")
    private final String inventoryNumber;
    @NotBlank(message = "Назва обладнання не може бути порожньою")
    @Size(min = 2, max = 60, message = "Назва має містити від 2 до 60 символів")
    private final String name;
    @NotNull(message = "Категорію обладнання потрібно вказати")
    private final EquipmentCategory category;
    @Positive(message = "Ціна за день має бути більшою за нуль")
    @Max(value = 100000, message = "Ціна за день не може перевищувати 100000")
    private double pricePerDay;
    @NotNull(message = "Стан обладнання потрібно вказати")
    private EquipmentCondition condition;

    @JsonCreator
    public EquipmentItem(@JsonProperty("inventoryNumber") String inventoryNumber,
                         @JsonProperty("name") String name,
                         @JsonProperty("category") EquipmentCategory category,
                         @JsonProperty("pricePerDay") double pricePerDay,
                         @JsonProperty("condition") EquipmentCondition condition) {
        super();
        this.inventoryNumber=inventoryNumber; this.name=name; this.category=category;
        this.pricePerDay=pricePerDay; this.condition=condition;
    }
    public String getInventoryNumber(){return inventoryNumber;}
    public String getName(){return name;}
    public EquipmentCategory getCategory(){return category;}
    public double getPricePerDay(){return pricePerDay;}
    public EquipmentCondition getCondition(){return condition;}
    public void setPricePerDay(double value){RentalUtils.requirePositive(value,"pricePerDay");this.pricePerDay=value;}
    public void setCondition(EquipmentCondition value){RentalUtils.requireNonNull(value,"condition");this.condition=value;}
    @Override public int compareTo(EquipmentItem other){return inventoryNumber.compareTo(other.inventoryNumber);}
    @Override public boolean equals(Object o){return this==o || o instanceof EquipmentItem that && Objects.equals(inventoryNumber,that.inventoryNumber);}
    @Override public int hashCode(){return Objects.hash(inventoryNumber);}
    @Override public String toString(){return "EquipmentItem{"+inventoryNumber+", "+name+", "+category+", "+pricePerDay+", "+condition+"}";}
}
