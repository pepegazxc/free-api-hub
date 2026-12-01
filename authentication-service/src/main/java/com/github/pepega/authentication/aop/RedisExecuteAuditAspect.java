package com.github.pepega.authentication.aop;

import com.github.pepega.authentication.exception.exceptions.TokenRotateException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RedisExecuteAuditAspect {

    private final RedisScript<Long> logoutScript;
    private final RedisScript<Long> rotateTokenScript;

    @Around(
            "execution(* org.springframework.data.redis.core.RedisTemplate.execute(org.springframework.data.redis.core.script.RedisScript, ..))"
    )
    public Object auditRedisLogoutScriptExecution(ProceedingJoinPoint joinPoint) throws Throwable{
        Object[] args = joinPoint.getArgs();
        RedisScript<?> script = (RedisScript<?>) args[0];

        if (script.getSha1().equals(logoutScript.getSha1())){
            return proceedLogoutScript(joinPoint, args);

        }else if (script.getSha1().equals(rotateTokenScript.getSha1())){
            return proceedRotateTokenScript(joinPoint, args);

        }else{
            return joinPoint.proceed();
        }

    }

    private Object proceedLogoutScript(ProceedingJoinPoint joinPoint, Object[] args) throws Throwable {
        try {
            Object result = joinPoint.proceed();

            if (Long.valueOf(0).equals(result) || Boolean.FALSE.equals(result) || result == null){
                log.warn(
                        "Logout redis script failed. Result={}, Args={}",
                        result,
                        Arrays.deepToString(Arrays.copyOfRange(args, 1, args.length)),
                        new RuntimeException("Trace")
                );
            }
            return result;
        }catch (Throwable ex){
            log.error("Internal error", ex);
            throw ex;
        }
    }

    private Object proceedRotateTokenScript(ProceedingJoinPoint joinPoint, Object[] args) throws Throwable {
        Object result;

        try {
            result = joinPoint.proceed();
        } catch (Throwable ex) {
            log.error("Internal error during rotate token script. Args={}",
                    Arrays.deepToString(Arrays.copyOfRange(args, 1, args.length)), ex);
            throw ex;
        }

        if (Long.valueOf(0).equals(result) || Boolean.FALSE.equals(result) || result == null) {
            TokenRotateException exception = new TokenRotateException();

            log.warn(
                    "Rotate token redis script failed. Result={}, Args={}",
                    result,
                    Arrays.deepToString(Arrays.copyOfRange(args, 1, args.length)),
                    exception
            );

            throw exception;
        }

        return result;
    }
}
