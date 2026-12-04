
# Використання штучного інтелекту

 lab4
## Ключовий промпт

Нижче дослівно наведено завдання, яке було передано chatgpt для виправлення проєкту:

> Як реалізувати функціональний інтерфейс IdentityExtractor<T>.

## Що запропонував і змінив AI

public interface IdentityExtractor<T> {
    String identityOf(T item);
}

А для отримання ідентифікатора використовувати окремі класи:
public class EquipmentIdentityExtractor
        implements IdentityExtractor<EquipmentItem> {

    @Override
    public String identityOf(EquipmentItem item) {
        return item.getInventoryNumber();
    }
}
Для клієнтів створювати ще один клас:
public class CustomerIdentityExtractor
        implements IdentityExtractor<SportsCustomer> {

    @Override
    public String identityOf(SportsCustomer item) {
        return item.passportNumber();
    }
}
І використовувати їх так:
GenericRepository<EquipmentItem> repository =
        new GenericRepository<>(
                EquipmentItem.class,
                new EquipmentIdentityExtractor()
        );



## Що перевірила та уточнила самостійно

Я вирішила не створювала окремі класи для отримання ID кожного об’єкта, а використати функціональний інтерфейс IdentityExtractor<T>.
@FunctionalInterface — гарантує, що інтерфейс має один абстрактний метод.
T — дозволяє працювати з різними типами об’єктів.
identityOf() — повертає ідентифікатор об’єкта.
:: — посилання на вже існуючий метод.
-> — лямбда-вираз для опису власної логіки.
Чому так краще? Не потрібно створювати окремий клас для кожної моделі. Код коротший, гнучкіший і його легше підтримувати.

