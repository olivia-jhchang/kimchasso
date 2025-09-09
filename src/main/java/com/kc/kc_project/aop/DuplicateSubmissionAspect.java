package com.kc.kc_project.aop;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Aspect
@Component
@Slf4j
public class DuplicateSubmissionAspect {

    private static final Map<String, Long> userLastRequest = new ConcurrentHashMap<>();

    @Around("@annotation(preventDuplicateSubmission)")
    public Object preventDuplicateSubmission(ProceedingJoinPoint joinPoint, PreventDuplicateSubmission preventDuplicateSubmission) throws Throwable {

        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        String sessionId = request.getSession().getId();
        String requestUri = request.getRequestURI();

        //고유한 요청 키를 생성하고, intern() 메소드로 자물쇠 역할을 할 고유 객체를 가져옵니다.
        String uniqueRequestKey = (sessionId + ":" + requestUri).intern();

        //synchronized 블록으로 감싸서 동시 접근을 막습니다.
        synchronized (uniqueRequestKey) {
            long currentTime = System.currentTimeMillis();
            long timeoutMillis = preventDuplicateSubmission.timeUnit().toMillis(preventDuplicateSubmission.timeout());

            Long lastRequestTime = userLastRequest.get(uniqueRequestKey);

            if (lastRequestTime != null && (currentTime - lastRequestTime < timeoutMillis)) {
                log.warn("=== 중복 제출 감지됨 (무시 처리): {} ({}ms 이내) ===", uniqueRequestKey, timeoutMillis);
                // 중복 요청일 경우, 아무것도 하지 않고 요청을 종료
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(preventDuplicateSubmission);
            }

            // 중복이 아닐 경우, 현재 요청 시간을 기록
            userLastRequest.put(uniqueRequestKey, currentTime);
        } // 자물쇠 해제

        // 자물쇠 밖에서 원래의 컨트롤러 메소드를 안전하게 실행
        return joinPoint.proceed();
    }
}