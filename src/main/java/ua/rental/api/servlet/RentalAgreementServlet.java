package ua.rental.api.servlet;
import ua.rental.api.*; import ua.rental.model.*; import ua.rental.repository.*;
import jakarta.servlet.http.*; import java.io.*; import java.net.*; import java.nio.charset.StandardCharsets; import java.time.LocalDate; import java.util.*;
public class RentalAgreementServlet extends HttpServlet {
 private final RentalAgreementRepository repository; private final JsonSupport json;
 private final Map<String,Comparator<RentalAgreement>> comparators;
 public RentalAgreementServlet(RentalAgreementRepository repository,JsonSupport json){this.repository=repository;this.json=json;
 comparators=Map.of("startDate",Comparator.comparing(RentalAgreement::rentStartDate),"deposit",Comparator.comparingDouble(RentalAgreement::depositPaid),"identity",Comparator.comparing(repository::identityOf));}
 protected void service(HttpServletRequest r,HttpServletResponse s)throws IOException{
  String path=r.getPathInfo(),method=r.getMethod();
  if(path==null||path.equals("/")||path.isEmpty()){
   if(method.equals("GET")){json.write(s,200,collection(r));return;}
   if(method.equals("POST")){RentalAgreement item=json.readValid(r,RentalAgreement.class);repository.add(item);s.setHeader("Location",r.getContextPath()+"/api/agreements/"+encode(repository.identityOf(item)));json.write(s,201,item);return;}
   throw new ApiException(405,"Метод не підтримується для колекції");
  }
  if(path.equals("/stats")){if(!method.equals("GET"))throw new ApiException(405,"Метод не підтримується");json.write(s,200,repository.averageDepositByCategory());return;}
  if(path.substring(1).contains("/"))throw new ApiException(404,"Шлях не знайдено");
  String id=URLDecoder.decode(path.substring(1),StandardCharsets.UTF_8);
  switch(method){
   case "GET" -> json.write(s,200,repository.findByIdentity(id).orElseThrow(()->new ApiException(404,"Договір не знайдено")));
   case "PUT" -> {RentalAgreement item=json.readValid(r,RentalAgreement.class);if(!repository.identityOf(item).equals(id))throw new ApiException(400,"Identity у тілі не збігається зі шляхом");if(!repository.replace(item))throw new ApiException(404,"Договір не знайдено");json.write(s,200,item);}
   case "DELETE" -> {if(!repository.removeByIdentity(id))throw new ApiException(404,"Договір не знайдено");s.setStatus(204);}
   default -> throw new ApiException(405,"Метод не підтримується для цього шляху");
  }
 }
 private List<RentalAgreement> collection(HttpServletRequest r){
  List<RentalAgreement> out=repository.findAll();String q=r.getParameter("q"),from=r.getParameter("from"),to=r.getParameter("to");
  if(q!=null)out=repository.searchByCustomerName(q);
  if(from!=null||to!=null){try{LocalDate a=from==null?LocalDate.MIN:LocalDate.parse(from),b=to==null?LocalDate.MAX:LocalDate.parse(to);out=repository.searchByStartDateRange(a,b);}catch(RuntimeException e){throw new ApiException(400,"Невалідний діапазон дат");}}
  String sort=r.getParameter("sort"),order=r.getParameter("order");if(sort!=null){Comparator<RentalAgreement> c=comparators.get(sort);if(c==null)throw new ApiException(400,"Невідоме поле sort");if(order!=null){SortOrder sortOrder;try{sortOrder=SortOrder.valueOf(order);}catch(IllegalArgumentException ex){throw new ApiException(400,"order має бути ASC або DESC");}if(sortOrder==SortOrder.DESC)c=c.reversed();}out=repository.findAllSorted(c);}
  else if(order!=null&&!order.equals("ASC")&&!order.equals("DESC"))throw new ApiException(400,"order має бути ASC або DESC");
  int offset=integer(r.getParameter("offset"),0),limit=integer(r.getParameter("limit"),Integer.MAX_VALUE);return out.stream().skip(offset).limit(limit).toList();
 }
 private int integer(String x,int d){try{int n=x==null?d:Integer.parseInt(x);if(n<0)throw new NumberFormatException();return n;}catch(NumberFormatException e){throw new ApiException(400,"Параметр limit/offset має бути невід'ємним цілим числом");}}
 private String encode(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8).replace("+","%20");}
}
