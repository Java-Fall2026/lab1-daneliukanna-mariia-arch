package ua.rental;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.*;
import ua.rental.api.*;
import ua.rental.model.*;
import ua.rental.repository.*;
import ua.rental.storage.MapperFactory;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class ApiServerTest {
 private ValidatorFactory factory; private EquipmentRepository repo; private RentalAgreementRepository agreements;
 private ApiServer server; private HttpClient client; private String base;
 private final String valid="{\"inventoryNumber\":\"EQ-TEST-1\",\"name\":\"Каяк\",\"category\":\"KAYAK\",\"pricePerDay\":120,\"condition\":\"GOOD\"}";
 @BeforeEach void setUp() throws Exception {
  factory=Validation.buildDefaultValidatorFactory(); repo=new EquipmentRepository(); agreements=new RentalAgreementRepository();
  server=new ApiServer(0,repo,agreements,new JsonSupport(MapperFactory.jsonMapper(),factory.getValidator()));
  server.start(); base="http://localhost:"+server.port(); client=HttpClient.newHttpClient();
 }
 @AfterEach void tearDown() throws Exception {server.stop();factory.close();}
 private HttpResponse<String> send(String method,String path,String body,String type)throws Exception{
  HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(base+path));
  if(body!=null)b.header("Content-Type",type).method(method,HttpRequest.BodyPublishers.ofString(body,StandardCharsets.UTF_8));
  else b.method(method,HttpRequest.BodyPublishers.noBody());
  return client.send(b.build(),HttpResponse.BodyHandlers.ofString());
 }
 
 @Test
 void getCollectionReturnsJsonArray() throws Exception {
     repo.add(new EquipmentItem("EQ-1", "Каяк", EquipmentCategory.KAYAK, 100, EquipmentCondition.GOOD));

     var r = send("GET", "/api/equipment", null, null);

     System.out.println("CONTENT TYPE: " + r.headers().firstValue("Content-Type").orElse("<missing>"));
     System.out.println("BODY: " + r.body());

     assertEquals(200, r.statusCode());
     assertTrue(r.headers().firstValue("Content-Type").orElse("").contains("charset=utf-8"));
     assertTrue(r.body().startsWith("["));
 }
 @Test void getExistingByIdentity()throws Exception{repo.add(new EquipmentItem("EQ-1","Каяк",EquipmentCategory.KAYAK,100,EquipmentCondition.GOOD));assertEquals(200,send("GET","/api/equipment/EQ-1",null,null).statusCode());}
 @Test void getMissingReturnsApiError()throws Exception{var r=send("GET","/api/equipment/missing",null,null);assertEquals(404,r.statusCode());assertTrue(r.body().contains("Not Found"));}
 @Test void postCreatesAndSetsLocation()throws Exception{var r=send("POST","/api/equipment",valid,"application/json");assertEquals(201,r.statusCode());String loc=r.headers().firstValue("Location").orElseThrow();assertEquals(200,send("GET",loc,null,null).statusCode());}
 @Test void postInvalidDoesNotInsert()throws Exception{var r=send("POST","/api/equipment","{\"inventoryNumber\":\"\",\"name\":\"\",\"category\":null,\"pricePerDay\":-1,\"condition\":null}","application/json");assertEquals(400,r.statusCode());assertTrue(r.body().contains("violations"));assertEquals(0,repo.size());}
 @Test void postBrokenJsonReturns400()throws Exception{assertEquals(400,send("POST","/api/equipment","{","application/json").statusCode());}
 @Test void postWrongContentTypeReturns415()throws Exception{assertEquals(415,send("POST","/api/equipment","hello","text/plain").statusCode());}
 @Test void duplicatePostReturns409()throws Exception{repo.add(new EquipmentItem("EQ-TEST-1","Каяк",EquipmentCategory.KAYAK,120,EquipmentCondition.GOOD));assertEquals(409,send("POST","/api/equipment",valid,"application/json").statusCode());assertEquals(1,repo.size());}
 @Test void putUpdatesExisting()throws Exception{repo.add(new EquipmentItem("EQ-TEST-1","Каяк",EquipmentCategory.KAYAK,120,EquipmentCondition.GOOD));String body=valid.replace("120","140");assertEquals(200,send("PUT","/api/equipment/EQ-TEST-1",body,"application/json").statusCode());assertEquals(140.0,repo.findByIdentity("EQ-TEST-1").orElseThrow().getPricePerDay(),0.001);}
 @Test void putIdentityMismatchReturns400()throws Exception{repo.add(new EquipmentItem("EQ-TEST-1","Каяк",EquipmentCategory.KAYAK,120,EquipmentCondition.GOOD));assertEquals(400,send("PUT","/api/equipment/EQ-TEST-1",valid.replace("EQ-TEST-1","EQ-OTHER"),"application/json").statusCode());}
 @Test void putMissingReturns404()throws Exception{assertEquals(404,send("PUT","/api/equipment/missing",valid,"application/json").statusCode());}
 @Test void deleteRemovesThenGet404()throws Exception{repo.add(new EquipmentItem("EQ-TEST-1","Каяк",EquipmentCategory.KAYAK,120,EquipmentCondition.GOOD));assertEquals(204,send("DELETE","/api/equipment/EQ-TEST-1",null,null).statusCode());assertEquals(404,send("GET","/api/equipment/EQ-TEST-1",null,null).statusCode());}
 @Test void unsupportedMethodReturns405()throws Exception{assertEquals(405,send("POST","/api/equipment/EQ-1",valid,"application/json").statusCode());}
 @Test void invalidSortReturns400()throws Exception{assertEquals(400,send("GET","/api/equipment?sort=unknown",null,null).statusCode());}
 @Test void paginationReturnsSubset()throws Exception{repo.add(new EquipmentItem("EQ-1","Каяк",EquipmentCategory.KAYAK,100,EquipmentCondition.GOOD));repo.add(new EquipmentItem("EQ-2","Каяк",EquipmentCategory.KAYAK,200,EquipmentCondition.GOOD));var r=send("GET","/api/equipment?limit=1&offset=1",null,null);assertEquals(200,r.statusCode());assertTrue(r.body().contains("EQ-2"));}
 @Test void parallelDuplicatePostsOnlyOneWins()throws Exception{
  var pool=Executors.newFixedThreadPool(8);try{var tasks=java.util.stream.IntStream.range(0,8).mapToObj(i->pool.submit(()->send("POST","/api/equipment",valid,"application/json").statusCode())).toList();
   long created=0,conflicts=0;for(var f:tasks){int status=f.get(10,TimeUnit.SECONDS);if(status==201)created++;if(status==409)conflicts++;}
   assertEquals(1,created);assertEquals(7,conflicts);assertEquals(1,repo.size());
  }finally{pool.shutdownNow();}
 }

 @Test void equipmentStatsReturnsAggregate()throws Exception{
  repo.add(new EquipmentItem("EQ-1","Каяк",EquipmentCategory.KAYAK,100,EquipmentCondition.GOOD));
  var r=send("GET","/api/equipment/stats",null,null);assertEquals(200,r.statusCode());assertTrue(r.body().contains("GOOD"));
 }
 @Test void unknownApiPathReturnsJson404()throws Exception{
  var r=send("GET","/api/unknown",null,null);assertEquals(404,r.statusCode());assertTrue(r.body().contains("Api")||r.body().contains("Not Found"));
 }
 @Test void unknownQueryParameterIsIgnored()throws Exception{
  var r=send("GET","/api/equipment?something=else",null,null);assertEquals(200,r.statusCode());
 }
 @Test void ukrainianTextSurvivesPostAndGet()throws Exception{
  String body=valid.replace("Каяк","Український човен");var created=send("POST","/api/equipment",body,"application/json");assertEquals(201,created.statusCode());
  var fetched=send("GET","/api/equipment/EQ-TEST-1",null,null);assertTrue(fetched.body().contains("Український човен"));
 }
}
