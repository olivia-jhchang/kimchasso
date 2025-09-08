package com.kc.kc_project.interceptor;

import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Controller
public class LoginConfiguration implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry){
        registry.addInterceptor(new KcLoginInterceptoer())
                .addPathPatterns("/save/**", "/list/**", "/request/**", "/mypage/**", "/customer/**")
                .excludePathPatterns("/login/**", "/css/**", "/js/**", "/images/**", "/common/**", "/common/**", "/customer", "/customer/inquiry", "/customer/inquiry/send", "/");

        registry.addInterceptor(new AdminInterceptor())
                .addPathPatterns("/admin/**");
    }
}
