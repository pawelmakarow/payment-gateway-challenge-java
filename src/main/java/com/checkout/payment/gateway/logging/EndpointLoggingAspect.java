package com.checkout.payment.gateway.logging;

import com.checkout.payment.gateway.exception.BusinessException;
import java.util.Arrays;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class EndpointLoggingAspect {

  private static final Logger LOG = LoggerFactory.getLogger(EndpointLoggingAspect.class);

  @Around("within(@org.springframework.web.bind.annotation.RestController *)")
  public Object logEndpointCall(ProceedingJoinPoint call) throws Throwable {
    String endpoint = call.getSignature().toShortString();
    LOG.info("{} request: {}", endpoint, Arrays.toString(call.getArgs()));
    try {
      Object response = call.proceed();
      LOG.info("{} response: {}", endpoint, response);
      return response;
    } catch (BusinessException ex) {
      LOG.warn("{} failed: {}", endpoint, ex.getMessage());
      throw ex;
    } catch (Throwable ex) {
      LOG.error("{} failed", endpoint, ex);
      throw ex;
    }
  }
}
