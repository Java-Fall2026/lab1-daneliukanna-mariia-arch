package ua.rental.api.servlet;
import ua.rental.api.ApiException; import jakarta.servlet.http.*; import java.io.IOException;
public class UnknownApiServlet extends HttpServlet {
 protected void service(HttpServletRequest request,HttpServletResponse response)throws IOException { throw new ApiException(404,"API-маршрут не знайдено"); }
}
