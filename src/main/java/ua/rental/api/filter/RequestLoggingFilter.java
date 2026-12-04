package ua.rental.api.filter;
import jakarta.servlet.*; import jakarta.servlet.http.*; import org.slf4j.*;
import java.io.IOException;
public class RequestLoggingFilter implements Filter {
 private static final Logger log=LoggerFactory.getLogger(RequestLoggingFilter.class);
 public void doFilter(ServletRequest req,ServletResponse res,FilterChain chain)throws IOException,ServletException{
  HttpServletRequest r=(HttpServletRequest)req; HttpServletResponse s=(HttpServletResponse)res; long start=System.nanoTime();
  try {chain.doFilter(req,res);} finally {
   long ms=(System.nanoTime()-start)/1_000_000; int status=s.getStatus();
   String line="{} {}{} status={} durationMs={}";
   String path=r.getRequestURI()+(r.getQueryString()==null?"":"?"+r.getQueryString());
   if(status>=500)log.error(line,r.getMethod(),path,"",status,ms);
   else if(status>=400)log.warn(line,r.getMethod(),path,"",status,ms);
   else log.info(line,r.getMethod(),path,"",status,ms);
  }
 }
}
