package com.kc.kc_project.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

@Target(ElementType.METHOD) // 이 어노테이션은 메소드에만 붙일 수 있습니다.
@Retention(RetentionPolicy.RUNTIME) // 런타임까지 어노테이션 정보를 유지합니다.
public @interface PreventDuplicateSubmission {

    long timeout() default 5L;

    TimeUnit timeUnit() default TimeUnit.SECONDS;
}