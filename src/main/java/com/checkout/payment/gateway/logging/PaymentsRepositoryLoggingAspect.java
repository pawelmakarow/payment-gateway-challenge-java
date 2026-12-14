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
public class PaymentsRepositoryLoggingAspect {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentsRepositoryLoggingAspect.class);

  @Around("within(com.checkout.payment.gateway.repository.PaymentsRepository)")
  public Object logRepositoryCall(ProceedingJoinPoint call) throws Throwable {
    String repositoryCall = call.getSignature().toShortString();
    LOG.info("{} request: {}", repositoryCall, Arrays.toString(call.getArgs()));
    try {
      Object response = call.proceed();
      LOG.info("{} response: {}", repositoryCall, response);
      return response;
    } catch (Throwable ex) {
      LOG.error("{} failed", repositoryCall, ex);
      throw ex;
    }
  }
}
