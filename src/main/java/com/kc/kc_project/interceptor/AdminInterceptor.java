package com.kc.kc_project.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

public class AdminInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);

        // 로그인 안됨
        if (session == null || session.getAttribute("loginUser") == null) {
            response.sendRedirect("/login/loginForm");
            return false;
        }

        // 권한 체크
        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"message\":\"관리자 권한이 필요합니다.\"}");
            return false;
        }

        return true;
    }
}