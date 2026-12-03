package ua.rental.storage;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.type.CollectionType;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class FileStorage<T> {
 private final Class<T> type;
 private final ObjectMapper jsonMapper;
 private final ObjectMapper yamlMapper;
 public FileStorage(Class<T> type) {
  this.type=Objects.requireNonNull(type,"Type must not be null");
  jsonMapper=new ObjectMapper().registerModule(new JavaTimeModule())
    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
  yamlMapper=new ObjectMapper(new YAMLFactory()).registerModule(new JavaTimeModule())
    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
 }
 public List<T> load(Path file) throws IOException {
  DataFormat format=DataFormat.fromPath(file);
  ObjectMapper mapper=mapper(format);
  CollectionType listType=mapper.getTypeFactory().constructCollectionType(List.class,type);
  return mapper.readValue(file.toFile(),listType);
 }
 public void save(Path file,List<T> items) throws IOException {
  DataFormat format=DataFormat.fromPath(file);
  Path parent=file.toAbsolutePath().getParent();
  if(parent!=null) Files.createDirectories(parent);
  mapper(format).writerWithDefaultPrettyPrinter().writeValue(file.toFile(),items);
 }
 private ObjectMapper mapper(DataFormat format){return format==DataFormat.JSON?jsonMapper:yamlMapper;}
}
