Запит до Gemini:

«Як можна удосконалити цей код package ua.rental.config;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {
 private final Properties properties=new Properties();
 public AppConfig() throws IOException {
  try(InputStream input=AppConfig.class.getClassLoader().getResourceAsStream("app.properties")){
   if(input==null) throw new IOException("Configuration file app.properties was not found");
   properties.load(input);
  }
 }
 public AppConfig(Properties source){ properties.putAll(source); }
 public String require(String key){
  String value=properties.getProperty(key);
  if(value==null || value.isBlank()) throw new IllegalStateException("Missing required configuration key: "+key);
  return value;
 }
}".

Отримана відповідь:
Назва файлу та класу
У промпті вказано App.Config.java, а всередині public class AppConfig. У Java назва файлу має точно збігатися з назвою public-класу (AppConfig.java), інакше компілятор видасть помилку.
2. Проблема з putAll(source) у AppConfig(Properties source)
Properties успадковує Hashtable<Object, Object>. Якщо передати Properties із defaults (new Properties(defaultProps)) або ключами/значеннями не-String, putAll може повестися не так, як очікується, або порушити інваріанти Properties. Краще копіювати через stringPropertyNames() або source.forEach(...) з перевіркою типу / getProperty.
3. ClassLoader та кодування
Маркер AppConfig.class.getClassLoader() може повернути null (для bootstrap classloader), хоча для класів застосунку це рідкість; часто зручніше AppConfig.class.getResourceAsStream("/app.properties") або перевірка ClassLoader.
Маркер Зверніть увагу на кодування: у Java Properties.load(InputStream) читає ISO-8859-1 (з \uXXXX для кирилиці), тоді як Properties.load(Reader) з StandardCharsets.UTF_8 дозволяє писати кирилицю напряму в .properties (з Java 9+).
4. Перевизначення через змінні середовища / System properties
У реальних застосунках секрети (паролі БД, API-ключі) рідко тримають просто у файлі в репозиторії. Корисно підтримувати fallback на System.getenv(...) або System.getProperty(...), і робити value.trim() перед поверненням (щоб випадковий пробіл у кінці рядка не зіпсував URL чи токен).
5. Незмінність (immutability) і типізація
Зараз properties не заблокований від змін після створення, а всі значення повертаються лише як String. Для великих проєктів це нормально, але часто додають хоча б getInt(String key) або getOptional(String key).
package ua.rental.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

public class AppConfig {

    private static final String DEFAULT_RESOURCE = "app.properties";
    private final Properties properties = new Properties();

    public AppConfig() throws IOException {
        this(DEFAULT_RESOURCE);
    }

    public AppConfig(String resourcePath) throws IOException {
        Objects.requireNonNull(resourcePath, "resourcePath must not be null");
        ClassLoader classLoader = AppConfig.class.getClassLoader();
        if (classLoader == null) {
            classLoader = ClassLoader.getSystemClassLoader();
        }

        try (InputStream input = classLoader.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IOException("Configuration file '" + resourcePath + "' was not found on classpath");
            }
            try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }
    }

    public AppConfig(Properties source) {
        Objects.requireNonNull(source, "source must not be null");
        for (String name : source.stringPropertyNames()) {
            String value = source.getProperty(name);
            if (value != null) {
                properties.setProperty(name, value);
            }
        }
    }

    public Optional<String> get(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value.trim());
    }

    public String require(String key) {
        return get(key)
                .orElseThrow(() -> new IllegalStateException("Missing required configuration key: " + key));
    }

    public int requireInt(String key) {
        String raw = require(key);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("Configuration key '" + key + "' must be an integer, got: '" + raw + "'", ex);
        }
    }
}


Спочатку я погодилася із запропонованими покращеннями та внесла їх у код.
Після додаткового аналізу було прийнято такі рішення:
Не використовувати змінні середовища (System.getenv()). Замість цього реалізовано перевизначення параметрів через системні властивості Java (System.getProperties()), оскільки для потреб проєкту цього достатньо.
Залишити назви методів get() та requireInt(). Вони зрозумілі та відповідають своєму призначенню, тому змінювати їх немає потреби.


 