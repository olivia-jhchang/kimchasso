package com.kc.kc_project.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import jakarta.servlet.RequestDispatcher;

import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.http.HttpSession;


@Controller
@Slf4j
public class indexController implements ErrorController {

    @GetMapping("/")
    public String index(){
        log.info("index");
        return "index";
    }

    @GetMapping("/main-content")
    public String mainContent() {
        return "common/main_content";
    }

    @GetMapping("/error")
    public String handleError(HttpServletRequest request) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);

        if (status != null) {
            Integer statusCode = Integer.valueOf(status.toString());
            if (statusCode == HttpStatus.NOT_FOUND.value()) {
                if (!isApiRequest(request)) {
                    return "forward:/";
                }
            }
        }
        return "error";
    }
    private boolean isApiRequest(HttpServletRequest request) {
        String acceptHeader = request.getHeader("Accept");
        return acceptHeader != null && acceptHeader.contains("application/json");
    }

    @GetMapping("/introduce")
    public String introduce(HttpServletRequest request) {
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return "common/introduce"; // AJAX 요청
        }
        return "forward:/";
    }

    @GetMapping("/nav")
    public String nav(HttpServletRequest request){
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return "common/nav"; // AJAX 요청
        }
        return "forward:/";
    }

    @GetMapping("/login/status")
    @ResponseBody
    public Map<String, Object> loginStatus(HttpSession session){
        Map<String, Object> response = new HashMap<>();
        response.put("isLogin", session.getAttribute("loginUser") != null);
        return response;
    }

    @GetMapping("/common/need_login")
    public String requireLogin(){ return "common/requirelogin";}

    @GetMapping("/common/success_mypage")
    public String mypagePopup(){ return "common/mypage_popup";}

    @GetMapping("/common/failedlogin")
    public String failedLogin(){ return "common/failedlogin";}

    @GetMapping("/common/registerror_popup1")
    public String registErrorPopup1(){ return "common/registerror_popup1";}

    @GetMapping("/common/registerror_popup2")
    public String registErrorPopup2(){ return "common/registerror_popup2";}

    @GetMapping("/welcome")
    public String welcomePage(HttpServletRequest request) {
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return "welcome";
        }
        return "forward:/";
    }
}

