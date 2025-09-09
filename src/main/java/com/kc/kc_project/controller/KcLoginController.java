package com.kc.kc_project.controller;

import com.kc.kc_project.aop.PreventDuplicateSubmission;
import com.kc.kc_project.dto.KcBoardDTO;
import com.kc.kc_project.service.KcLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class KcLoginController {
    private final KcLoginService kcLoginService;

    @GetMapping("/login/loginForm")
    public String loginForm(HttpServletRequest request){
        // 요청 헤더를 확인하여 AJAX 요청인지 판별
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return "login/login"; // AJAX 요청이면 HTML 조각 반환
        }
        return "forward:/"; // 일반적인 GET 요청이면 index.html로 포워딩
    }

    @GetMapping("/register")
    public String registerFrom(){
        return "login/register";
    }

    @PostMapping("/register/check")
    @ResponseBody
    public Map<String, Object> checkCompany(@RequestBody KcBoardDTO dto) {
        Map<String, Object> res = new HashMap<>();

        KcBoardDTO company = kcLoginService.findCompanyForRegistration(dto);
        if (company == null) {
            res.put("code", 404);
            res.put("message", "등록되지 않은 사업자 정보입니다!");
            return res;
        }

        if ("X".equals(company.getApprove_YN())) {
            res.put("code", 403);
            res.put("message", "가입이 제한된 업체입니다. 자세한 사항은 협회로 문의해주세요.");
            return res;
        }

        if (kcLoginService.isAlreadyRegistered(dto)) {
            res.put("code", 409);
            res.put("message", "이미 가입된 업체입니다.");
            return res;
        }

        res.put("code", 200);
        res.put("message", "사업자 정보 확인 완료");
        return res;
    }

    @PostMapping("/register")
    @ResponseBody
    @PreventDuplicateSubmission
    public Map<String, Object> register(@RequestBody KcBoardDTO dto){
        Map<String, Object> res = new HashMap<>();

        if (dto.getCompany_name() != null
                && dto.getCompany_name().equalsIgnoreCase("administrator")) {
            res.put("code", 400);
            res.put("message", "해당 회사명은 사용할 수 없습니다.");
            return res;
        }

        kcLoginService.register(dto);

        res.put("code", 200);
        res.put("message", "회원가입 성공");
        return res;
    }

    @PostMapping("/login")
    @ResponseBody
    public Map<String, Object> loginCheck(@RequestParam String company_name, @RequestParam String phone_num, @RequestParam String company_num, HttpSession session){
        KcBoardDTO kcBoardDTO = new KcBoardDTO();
        kcBoardDTO.setCompany_name(company_name);
        kcBoardDTO.setPhone_num(phone_num);
        kcBoardDTO.setCompany_num(company_num);

        KcBoardDTO success = kcLoginService.loginCheck(kcBoardDTO);

        Map<String,Object> response = new HashMap<>();
        if(success != null){
            session.setAttribute("loginUser",success);

            KcBoardDTO companyMasterInfo = kcLoginService.findCompanyForRegistration(success);
            if (companyMasterInfo != null && "X".equals(companyMasterInfo.getApprove_YN())) {
                response.put("code", 403);
                response.put("message", "로그인이 제한된 계정입니다. 자세한 사항은 협회로 문의해주세요.");
                return response;
            }

            if ("administrator".equalsIgnoreCase(success.getCompany_name())) {
                session.setAttribute("role", "ADMIN");
            } else {
                session.setAttribute("role", "USER");
            }
            response.put("code","200");
            response.put("message", "로그인 되었습니다.");
            response.put("role", session.getAttribute("role"));
        } else {
            response.put("code","401");
            response.put("message", "사업자 등록번호/연락처를 다시 한번 확인해주세요");
        }
        return response;
    }

    @GetMapping("/logout")
    @ResponseBody
    public Map<String, Object> logout(HttpSession session){
        session.invalidate();
        Map<String, Object> res = new HashMap<>();
        res.put("code", 200);
        res.put("message", "로그아웃 성공");
        return res;
    }
}
