package ua.rental.loader;

import jakarta.validation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.rental.repository.GenericRepository;
import ua.rental.storage.FileStorage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public class DataLoader<T> {
 private static final Logger log=LoggerFactory.getLogger(DataLoader.class);
 private final FileStorage<T> storage;
 private final GenericRepository<T> repository;
 private final Validator validator;
 public DataLoader(FileStorage<T> storage,GenericRepository<T> repository,Validator validator){
  this.storage=Objects.requireNonNull(storage,"Storage must not be null");
  this.repository=Objects.requireNonNull(repository,"Repository must not be null");
  this.validator=Objects.requireNonNull(validator,"Validator must not be null");
 }
 public LoadResult load(Path file){
  List<T> items;
  try { items=storage.load(file); }
  catch(IOException|RuntimeException ex){
   String message=ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage();
   log.error("File '{}': read=0, added=0, rejected=1. Could not read file: {}",file,message);
   log.error("Rejected record in '{}': {}",file,new RejectedRecord(0,"file",message));
   return new LoadResult(0,0,List.of(new RejectedRecord(0,"file",message)));
  }
  List<RejectedRecord> rejected=new ArrayList<>();
  int added=0;
  for(int i=0;i<items.size();i++){
   T item=items.get(i); int number=i+1;
   Set<ConstraintViolation<T>> violations=validator.validate(item);
   if(!violations.isEmpty()){
    violations.stream().sorted(Comparator.comparing(v->v.getPropertyPath().toString()))
     .forEach(v->rejected.add(new RejectedRecord(number,v.getPropertyPath().toString(),v.getMessage())));
    continue;
   }
   try {
    if(repository.addIfAbsent(item)) added++;
    else rejected.add(new RejectedRecord(number,"identity","Duplicate identity"));
   } catch(RuntimeException ex) {
    rejected.add(new RejectedRecord(number,"identity",ex.getMessage()));
   }
  }
  log.info("File '{}': read={}, added={}, rejected={}",file,items.size(),added,new LoadResult(items.size(),added,rejected).recordsRejected());
  rejected.forEach(r->log.warn("Rejected record in '{}': {}",file,r));
  return new LoadResult(items.size(),added,rejected);
 }
}
