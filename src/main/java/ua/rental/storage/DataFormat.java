package ua.rental.storage;
import java.util.Locale;
public enum DataFormat {
 JSON, YAML;
 public static DataFormat fromPath(java.nio.file.Path path) {
  String name=path.getFileName().toString().toLowerCase(Locale.ROOT);
  if(name.endsWith(".json")) return JSON;
  if(name.endsWith(".yaml") || name.endsWith(".yml")) return YAML;
  throw new IllegalArgumentException("Unsupported data file extension: " + name);
 }
}
