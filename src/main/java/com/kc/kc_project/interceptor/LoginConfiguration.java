package com.kc.kc_project.interceptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Controller
public class LoginConfiguration implements WebMvcConfigurer {
    @Autowired
    private CacheControlInterceptor cacheControlInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry){
        registry.addInterceptor(cacheControlInterceptor)
                .addPathPatterns("/**");

        registry.addInterceptor(new KcLoginInterceptoer())
                .addPathPatterns("/**") // 모든 경로(/**)를 인터셉터 대상으로 지정합니다.
                .excludePathPatterns(    // 로그인이 필요 없는 경로들을 모두 예외(exclude) 처리합니다.
                        "/",               // 메인 페이지
                        "/login/**",       // 로그인, 회원가입 관련 모든 경로
                        "/customer/**",    // 공지사항, FAQ 등 고객안내 페이지
                        "/introduce/**",   // 김치바우처 소개
                        "/nav/**",         // 사업안내
                        "/common/**",      // 공통 컴포넌트
                        "/main-content",   // 메인 콘텐츠
                        "/welcome",        // welcome 페이지
                        "/register/**",

                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/font/**"
                );

        registry.addInterceptor(new AdminInterceptor())
                .addPathPatterns("/admin/**");
    }
}
