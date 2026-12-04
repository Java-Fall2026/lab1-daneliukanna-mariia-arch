package ua.rental.api;
import ua.rental.api.filter.*; import ua.rental.api.servlet.*; import ua.rental.repository.*;
import jakarta.servlet.DispatcherType; import org.eclipse.jetty.server.Server; import org.eclipse.jetty.ee10.servlet.*;
import java.util.EnumSet;
public class ApiServer {
 private final Server server; private final int requestedPort;
 public ApiServer(int port,EquipmentRepository equipment,RentalAgreementRepository agreements,JsonSupport json){
  requestedPort=port;server=new Server(port);ServletContextHandler context=new ServletContextHandler();context.setContextPath("/");
  context.addServlet(new ServletHolder(new EquipmentServlet(equipment,json)),"/api/equipment/*");
  context.addServlet(new ServletHolder(new RentalAgreementServlet(agreements,json)),"/api/agreements/*");
  context.addServlet(new ServletHolder(new UnknownApiServlet()),"/api/*");
  context.addFilter(new FilterHolder(new RequestLoggingFilter()),"/*",EnumSet.of(DispatcherType.REQUEST));
  context.addFilter(new FilterHolder(new ErrorHandlingFilter(json)),"/*",EnumSet.of(DispatcherType.REQUEST));
  server.setHandler(context);
 }
 public void start()throws Exception{server.start();}
 public void stop()throws Exception{server.stop();}
 public int port(){return server.getURI()==null?requestedPort:server.getURI().getPort();}
}
