package com.kc.kc_project.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
@Slf4j
public class LoggingAspect {
    // "com.kc.kc_project.repository 패키지 안에 있는 모든 클래스의 모든 메소드"를 감시
    @Pointcut("execution(* com.kc.kc_project.repository.KcRepository.*(..))")
    private void repositoryMethods() {}

    // Repository의 메소드가 성공적으로 실행된 '후에' 이 코드를 실행
    @AfterReturning(pointcut = "repositoryMethods()", returning = "result")
    public void logAfterReturning(JoinPoint joinPoint, Object result) {

        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        // UPDATE, INSERT, DELETE와 관련된 메소드일 경우에만 로그를 남깁니다.
        if (methodName.startsWith("update") || methodName.startsWith("insert") || methodName.startsWith("delete") || methodName.startsWith("save") || methodName.startsWith("create")) {

            // DTO 객체처럼 복잡한 파라미터는 toString()으로 내용을 보여줍니다.
            String params = Arrays.toString(args);

            // 결과값(영향 받은 행의 수 등)이 있다면 함께 기록합니다.
            String resultInfo = (result != null) ? " -> 결과: " + result.toString() : "";

            log.info("[DB LOG] 메소드 실행: {}({}), {}", methodName, params, resultInfo);
        }
    }
}
