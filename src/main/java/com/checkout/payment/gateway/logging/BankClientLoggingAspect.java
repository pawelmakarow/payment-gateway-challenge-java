package com.checkout.payment.gateway.logging;

import java.util.Arrays;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class BankClientLoggingAspect {

  private static final Logger LOG = LoggerFactory.getLogger(BankClientLoggingAspect.class);

  @Around("within(com.checkout.payment.gateway.client.BankClient)")
  public Object logBankClientCall(ProceedingJoinPoint call) throws Throwable {
    String bankCall = call.getSignature().toShortString();
    LOG.info("{} request: {}", bankCall, Arrays.toString(call.getArgs()));
    try {
      Object response = call.proceed();
      LOG.info("{} response: {}", bankCall, response);
      return response;
    } catch (Throwable ex) {
      LOG.error("{} failed", bankCall, ex);
      throw ex;
    }
  }
}
