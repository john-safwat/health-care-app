package com.elevate.health_care.common.audit;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

/**
 * Logs every write operation (create/update/delete/...) executed by a feature's
 * {@code *ServiceImpl}, so the operation is captured without each service having to log it by
 * hand. Deliberately logs only class/method/duration/outcome - never method arguments or return
 * values, since those may carry PHI (see CLAUDE.md §11/§12).
 */
@Aspect
@Component
@Slf4j
public class UpdateAuditAspect {

    @Pointcut("execution(* com.elevate.health_care..*ServiceImpl.create*(..))")
    private void createMethods() {}

    @Pointcut("execution(* com.elevate.health_care..*ServiceImpl.update*(..))")
    private void updateMethods() {}

    @Pointcut("execution(* com.elevate.health_care..*ServiceImpl.patch*(..))")
    private void patchMethods() {}

    @Pointcut("execution(* com.elevate.health_care..*ServiceImpl.save*(..))")
    private void saveMethods() {}

    @Pointcut("execution(* com.elevate.health_care..*ServiceImpl.delete*(..))")
    private void deleteMethods() {}

    @Pointcut("execution(* com.elevate.health_care..*ServiceImpl.remove*(..))")
    private void removeMethods() {}

    @Pointcut("execution(* com.elevate.health_care..*ServiceImpl.cancel*(..))")
    private void cancelMethods() {}

    @Around(
            "createMethods() || updateMethods() || patchMethods() || saveMethods() "
                    + "|| deleteMethods() || removeMethods() || cancelMethods()")
    public Object logUpdate(ProceedingJoinPoint joinPoint) throws Throwable {
        String type = joinPoint.getTarget().getClass().getSimpleName();
        String method = joinPoint.getSignature().getName();
        long start = System.currentTimeMillis();

        log.info("UPDATE start  {}.{}", type, method);
        try {
            Object result = joinPoint.proceed();
            log.info("UPDATE done   {}.{} ({} ms)", type, method, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable ex) {
            log.warn(
                    "UPDATE failed {}.{} ({} ms): {}",
                    type,
                    method,
                    System.currentTimeMillis() - start,
                    ex.toString());
            throw ex;
        }
    }
}
