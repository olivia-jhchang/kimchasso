package com.kc.kc_project.interceptor;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class KcLoginInterceptoer implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception{
        HttpSession session = request.getSession(false);

        if(session==null || session.getAttribute("loginUser")==null){
            String ajaxHeader = request.getHeader("X-Requested-With");
            if("XMLHttpRequest".equals(ajaxHeader)){
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"message\":\"로그인이 필요한 서비스입니다..\"}");
            } else {
                response.sendRedirect("/?loginRequired=true");
            }
            return false;
        }
        return true;
    }

}