package com.kc.kc_project.controller;

import com.kc.kc_project.dto.KcBoardDTO;
import com.kc.kc_project.service.KcBoardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/mypage")
@RequiredArgsConstructor
@Slf4j
public class KcMypageController {
    private final KcBoardService kcBoardService;

    @GetMapping("/{member_num}")
    public String mypage(@PathVariable("member_num") Long member_num, HttpSession session, Model model, HttpServletRequest request) {
        KcBoardDTO kcBoardDTO = kcBoardService.findByIdTemp(member_num);

        if (kcBoardDTO == null) {
            return "redirect:/"; // 예외처리
        }

        model.addAttribute("KcBoard", kcBoardDTO);
        session.setAttribute("loginUser", kcBoardDTO);
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return "mypage/mypage"; // AJAX 요청
        }
        return "forward:/";
    }

    @PostMapping("/update/{member_num}")
    @ResponseBody
    public Map<String, Object> updateMyPage(KcBoardDTO kcBoardDTO) {
        Map<String, Object> res = new HashMap<>();

        kcBoardService.updateTemp(kcBoardDTO);
        res.put("code", 200);
        res.put("message", "정상적으로 수정되었습니다..");
        return res;
    }

}
