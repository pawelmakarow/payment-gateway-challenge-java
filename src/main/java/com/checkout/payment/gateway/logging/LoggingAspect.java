package com.checkout.payment.gateway.logging;

import com.checkout.payment.gateway.exception.BusinessException;
import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

  @Around("within(@org.springframework.web.bind.annotation.RestController *)")
  public Object logEndpointCall(ProceedingJoinPoint call) throws Throwable {
    return logCall(call, true);
  }

  @Around("within(com.checkout.payment.gateway.client.BankClient)"
      + " || within(com.checkout.payment.gateway.repository.PaymentsRepository)")
  public Object logInternalCall(ProceedingJoinPoint call) throws Throwable {
    return logCall(call, false);
  }

  private static Object logCall(ProceedingJoinPoint call, boolean businessFailureIsExpected)
      throws Throwable {
    String name = call.getSignature().toShortString();
    LOG.info("{} request: {}", name, Arrays.toString(call.getArgs()));
    try {
      Object response = call.proceed();
      LOG.info("{} response: {}", name, response);
      return response;
    } catch (Throwable ex) {
      if (businessFailureIsExpected && ex instanceof BusinessException) {
        LOG.warn("{} failed: {}", name, ex.getMessage());
      } else {
        LOG.error("{} failed", name, ex);
      }
      throw ex;
    }
  }
}
