package com.kc.kc_project.controller;

import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

@Controller
@Slf4j
public class indexController {

    @GetMapping("/")
    public String index(){
        log.info("index");
        return "index";
    }

    @GetMapping("/introduce")
    public String introduce(){
        return "common/introduce";
    }

    @GetMapping("/nav")
    public String nav(){
        return "common/nav";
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

    @GetMapping("/request/**")
    public String request(){ return "/";}

    @GetMapping("/welcome")
    public String welcomePage() {
        return "welcome";
    }

}
