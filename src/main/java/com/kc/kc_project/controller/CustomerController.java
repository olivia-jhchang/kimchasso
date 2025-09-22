package com.kc.kc_project.controller;

import com.kc.kc_project.aop.PreventDuplicateSubmission;
import com.kc.kc_project.dto.KcBoardDTO;
import com.kc.kc_project.dto.NoticeDTO;
import com.kc.kc_project.dto.NoticeFileDTO;
import com.kc.kc_project.dto.PageRequestDTO;
import com.kc.kc_project.service.EmailService;
import com.kc.kc_project.service.NoticeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/customer")
public class CustomerController {

    private final NoticeService noticeService;

    private String handleSpaRequest(HttpServletRequest request, String fragmentPath) {
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return fragmentPath;
        }
        return "forward:/";
    }

    @GetMapping("")
    public String customerServicePage(HttpServletRequest request){
        return handleSpaRequest(request, "customer/customer_service");
    }

    @GetMapping("/notice")
    public String noticePage(Model model, @ModelAttribute PageRequestDTO pageRequestDTO, HttpServletRequest request) {

        if (pageRequestDTO.getPage() <= 0) pageRequestDTO.setPage(1);
        if (pageRequestDTO.getSize() <= 0) pageRequestDTO.setSize(10);

        List<NoticeDTO> noticeList = noticeService.findNoticeList(pageRequestDTO, "NOTICE"); // 타입: NOTICE
        int totalCount = noticeService.getTotalCount("NOTICE");

        Map<String, Object> paging = new HashMap<>();
        int page = pageRequestDTO.getPage();
        int size = pageRequestDTO.getSize();
        int totalPage = (int) Math.ceil((double) totalCount / size);
        int pageBlockSize = 10;
        int startPage = ((page - 1) / pageBlockSize) * pageBlockSize + 1;
        int endPage = Math.min(startPage + pageBlockSize - 1, totalPage);

        paging.put("currentPage", page);
        paging.put("totalCount", totalCount);
        paging.put("totalPage", totalPage);
        paging.put("startPage", startPage);
        paging.put("endPage", endPage);
        paging.put("hasPrevBlock", startPage > 1);
        paging.put("hasNextBlock", endPage < totalPage);

        model.addAttribute("paging", paging);
        model.addAttribute("noticeList", noticeList);

        return handleSpaRequest(request, "customer/notice");
    }

    @GetMapping("/notice/{id}")
    public String noticeDetailPage(@PathVariable("id") Long id, Model model, HttpServletRequest request) {
        NoticeDTO notice = noticeService.findNoticeDetail(id);
        model.addAttribute("notice", notice);
        return handleSpaRequest(request, "customer/detail_notice");
    }

    @GetMapping("/notice/file/{fileNum}")
    public ResponseEntity<byte[]> downloadNoticeFile(@PathVariable Long fileNum) {
        // 1. fileNum으로 DB에서 파일 정보(파일명, 파일데이터) 조회 (NoticeService에 메소드 추가 필요)
        NoticeFileDTO fileDto = noticeService.findFileById(fileNum);

        if (fileDto == null || fileDto.getFile_data() == null) {
            return ResponseEntity.notFound().build();
        }

        // 2. 다운로드 헤더 설정 후 반환
        try {
            String encodedFilename = URLEncoder.encode(fileDto.getOriginal_filename(), "UTF-8").replaceAll("\\+", "%20");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", encodedFilename);
            return new ResponseEntity<>(fileDto.getFile_data(), headers, HttpStatus.OK);
        } catch (UnsupportedEncodingException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/faq/file/{fileNum}")
    public ResponseEntity<byte[]> downloadFaqFile(@PathVariable Long fileNum) {
        // 내부 로직은 downloadNoticeFile과 완전히 동일합니다.
        NoticeFileDTO fileDto = noticeService.findFileById(fileNum);
        if (fileDto == null || fileDto.getFile_data() == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            String encodedFilename = URLEncoder.encode(fileDto.getOriginal_filename(), "UTF-8").replaceAll("\\+", "%20");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", encodedFilename);
            return new ResponseEntity<>(fileDto.getFile_data(), headers, HttpStatus.OK);
        } catch (UnsupportedEncodingException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    //자료실 파일 다운로드
    @GetMapping("/archive/file/{fileNum}")
    public ResponseEntity<byte[]> downloadArchiveFile(@PathVariable Long fileNum) {
        // 내부 로직은 downloadNoticeFile과 완전히 동일합니다.
        NoticeFileDTO fileDto = noticeService.findFileById(fileNum);
        if (fileDto == null || fileDto.getFile_data() == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            String encodedFilename = URLEncoder.encode(fileDto.getOriginal_filename(), "UTF-8").replaceAll("\\+", "%20");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", encodedFilename);
            return new ResponseEntity<>(fileDto.getFile_data(), headers, HttpStatus.OK);
        } catch (UnsupportedEncodingException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @DeleteMapping("/notice/{id}") // DELETE 요청을 받도록 매핑
    @ResponseBody
    public ResponseEntity<String> deleteNotice(@PathVariable("id") Long id, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("삭제 권한이 없습니다.");
        }

        log.info("### 게시글 삭제 시도: board_num = {}", id);

        try {
            noticeService.deleteNotice(id);
            return ResponseEntity.ok("게시글이 성공적으로 삭제되었습니다.");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("삭제 중 오류가 발생했습니다.");
        }
    }

    @GetMapping("/notice/modify/{id}")
    public String modifyNoticeForm(@PathVariable("id") Long id, Model model, HttpSession session, HttpServletRequest request) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) { return "redirect:/customer/notice"; } // 권한 없으면 목록으로

        NoticeDTO notice = noticeService.findNoticeForModify(id);
        model.addAttribute("notice", notice);
        return handleSpaRequest(request, "customer/modify_notice");
    }

    // 수정 처리
    @PostMapping("/notice/update")
    @ResponseBody //
    public ResponseEntity<String> updateNotice(@ModelAttribute NoticeDTO noticeDto,
                                               @RequestParam(value="deleteFileIds", required=false) List<Long> deleteFileIds,
                                               @RequestParam(value="newFiles", required=false) List<MultipartFile> newFiles,
                                               HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("수정 권한이 없습니다.");
        }

        try {
            noticeService.updateNotice(noticeDto, deleteFileIds, newFiles);
            return ResponseEntity.ok("게시글이 성공적으로 수정되었습니다.");
        } catch (Exception e) {
            log.error("Notice update failed", e);
            return ResponseEntity.internalServerError().body("수정 중 오류가 발생했습니다.");
        }
    }

    @GetMapping("/notice/write")
    public String writeNoticeForm(HttpSession session, HttpServletRequest request) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return "redirect:/customer/notice"; // 권한 없으면 목록으로
        }
        return handleSpaRequest(request, "customer/write_notice");
    }

    @PostMapping("/notice/save")
    @ResponseBody
    public ResponseEntity<String> saveNotice(
            @RequestParam("board_title") String boardTitle,
            @RequestParam("board_content") String boardContent,
            @RequestParam(value = "files", required = false) List<MultipartFile> files,
            HttpSession session) {

        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("글쓰기 권한이 없습니다.");
        }

        try {
            KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
            }

            NoticeDTO noticeDto = new NoticeDTO();
            noticeDto.setBoard_title(boardTitle);
            noticeDto.setBoard_content(boardContent);
            noticeDto.setMember_num(loginUser.getMember_num());

            noticeService.saveNotice(noticeDto, files, "NOTICE");
            return ResponseEntity.ok("공지사항이 성공적으로 등록되었습니다.");

        } catch (Exception e) {
            log.error("Notice save failed", e);
            return ResponseEntity.internalServerError().body("등록 중 오류가 발생했습니다.");
        }
    }


    @GetMapping("/faq")
    public String faqPage(Model model, @ModelAttribute PageRequestDTO pageRequestDTO, HttpServletRequest request) {
        if (pageRequestDTO.getPage() <= 0) pageRequestDTO.setPage(1);
        if (pageRequestDTO.getSize() <= 0) pageRequestDTO.setSize(10);

        List<NoticeDTO> faqList = noticeService.findNoticeList(pageRequestDTO, "FAQ"); // 타입: FAQ
        int totalCount = noticeService.getTotalCount("FAQ");

        Map<String, Object> paging = new HashMap<>();
        int page = pageRequestDTO.getPage();
        int size = pageRequestDTO.getSize();
        int totalPage = (int) Math.ceil((double) totalCount / size);
        int pageBlockSize = 10;
        int startPage = ((page - 1) / pageBlockSize) * pageBlockSize + 1;
        int endPage = Math.min(startPage + pageBlockSize - 1, totalPage);

        paging.put("currentPage", page);
        paging.put("totalCount", totalCount);
        paging.put("totalPage", totalPage);
        paging.put("startPage", startPage);
        paging.put("endPage", endPage);
        paging.put("hasPrevBlock", startPage > 1);
        paging.put("hasNextBlock", endPage < totalPage);

        model.addAttribute("paging", paging);
        model.addAttribute("faqList", faqList);

        return handleSpaRequest(request, "customer/faq");
    }

    @GetMapping("/faq/{id}")
    public String faqDetailPage(@PathVariable("id") Long id, Model model, HttpServletRequest request) {
        NoticeDTO faq = noticeService.findNoticeDetail(id);
        model.addAttribute("notice", faq);
        return handleSpaRequest(request, "customer/detail_faq");
    }

    @GetMapping("/faq/write")
    public String writeFaqForm(HttpSession session, HttpServletRequest request) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return handleSpaRequest(request, "customer/faq");
        }
        return handleSpaRequest(request, "customer/write_faq");
    }

    @PostMapping("/faq/save")
    @ResponseBody
    public ResponseEntity<String> saveFaq(
            @RequestParam("board_title") String boardTitle,
            @RequestParam("board_content") String boardContent,
            @RequestParam(value = "files", required = false) List<MultipartFile> files,
            HttpSession session) {

        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("글쓰기 권한이 없습니다.");
        }
        try {
            KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
            }

            NoticeDTO noticeDto = new NoticeDTO();
            noticeDto.setBoard_title(boardTitle);
            noticeDto.setBoard_content(boardContent);
            noticeDto.setMember_num(loginUser.getMember_num());

            noticeService.saveNotice(noticeDto, files, "FAQ");
            return ResponseEntity.ok("FAQ가 성공적으로 등록되었습니다.");

        } catch (Exception e) {
            log.error("FAQ save failed", e);
            return ResponseEntity.internalServerError().body("등록 중 오류가 발생했습니다.");
        }
    }

    @DeleteMapping("/faq/{id}")
    @ResponseBody
    public ResponseEntity<String> deleteFaq(@PathVariable("id") Long id, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("삭제 권한이 없습니다.");
        }
        try {
            noticeService.deleteNotice(id);
            return ResponseEntity.ok("FAQ가 성공적으로 삭제되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("삭제 중 오류가 발생했습니다.");
        }
    }

    @GetMapping("/faq/modify/{id}")
    public String modifyFaqForm(@PathVariable("id") Long id, Model model, HttpSession session, HttpServletRequest request) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return handleSpaRequest(request, "customer/faq");
        }
        NoticeDTO faq = noticeService.findNoticeForModify(id);
        model.addAttribute("notice", faq);
        return handleSpaRequest(request, "customer/modify_faq");
    }

    @PostMapping("/faq/update")
    @ResponseBody
    public ResponseEntity<String> updateFaq(@ModelAttribute NoticeDTO noticeDto,
                                            @RequestParam(value="deleteFileIds", required=false) List<Long> deleteFileIds,
                                            @RequestParam(value="newFiles", required=false) List<MultipartFile> newFiles,
                                            HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("수정 권한이 없습니다.");
        }
        try {
            noticeService.updateNotice(noticeDto, deleteFileIds, newFiles);
            return ResponseEntity.ok("FAQ가 성공적으로 수정되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("수정 중 오류가 발생했습니다.");
        }
    }

    @GetMapping("/archive")
    public String archivePage(Model model, @ModelAttribute PageRequestDTO pageRequestDTO, HttpServletRequest request) {
        if (pageRequestDTO.getPage() <= 0) pageRequestDTO.setPage(1);
        if (pageRequestDTO.getSize() <= 0) pageRequestDTO.setSize(10);

        List<NoticeDTO> archiveList = noticeService.findNoticeList(pageRequestDTO, "ARCHIVE");
        int totalCount = noticeService.getTotalCount("ARCHIVE");

        Map<String, Object> paging = new HashMap<>();
        int page = pageRequestDTO.getPage();
        int size = pageRequestDTO.getSize();
        int totalPage = (int) Math.ceil((double) totalCount / size);
        int pageBlockSize = 10;
        int startPage = ((page - 1) / pageBlockSize) * pageBlockSize + 1;
        int endPage = Math.min(startPage + pageBlockSize - 1, totalPage);

        paging.put("currentPage", page);
        paging.put("totalCount", totalCount);
        paging.put("totalPage", totalPage);
        paging.put("startPage", startPage);
        paging.put("endPage", endPage);
        paging.put("hasPrevBlock", startPage > 1);
        paging.put("hasNextBlock", endPage < totalPage);

        model.addAttribute("paging", paging);
        model.addAttribute("archiveList", archiveList);
        return handleSpaRequest(request, "customer/archive");
    }

    @GetMapping("/archive/{id}")
    public String archiveDetailPage(@PathVariable("id") Long id, Model model, HttpServletRequest request) {
        NoticeDTO archive = noticeService.findNoticeDetail(id);
        model.addAttribute("notice", archive);
        return handleSpaRequest(request, "customer/detail_archive");
    }

    @GetMapping("/archive/write")
    public String writeArchiveForm(HttpSession session, HttpServletRequest request) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return handleSpaRequest(request, "customer/archive");
        }
        return handleSpaRequest(request, "customer/write_archive");
    }

    @PostMapping("/archive/save")
    @ResponseBody
    public ResponseEntity<String> saveArchive(@RequestParam("board_title") String boardTitle,
                                              @RequestParam("board_content") String boardContent,
                                              @RequestParam(value = "files", required = false) List<MultipartFile> files,
                                              HttpSession session) {
        try {
            KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
            NoticeDTO noticeDto = new NoticeDTO();
            noticeDto.setBoard_title(boardTitle);
            noticeDto.setBoard_content(boardContent);
            noticeDto.setMember_num(loginUser.getMember_num());

            noticeService.saveNotice(noticeDto, files, "ARCHIVE");
            return ResponseEntity.ok("자료가 성공적으로 등록되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("등록 중 오류가 발생했습니다.");
        }
    }

    @DeleteMapping("/archive/{id}")
    @ResponseBody
    public ResponseEntity<String> deleteArchive(@PathVariable("id") Long id, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("삭제 권한이 없습니다.");
        }
        try {
            noticeService.deleteNotice(id);
            return ResponseEntity.ok("자료실 게시글이 성공적으로 삭제되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("삭제 중 오류가 발생했습니다.");
        }
    }

    @GetMapping("/archive/modify/{id}")
    public String modifyArchiveForm(@PathVariable("id") Long id, Model model, HttpSession session, HttpServletRequest request) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return handleSpaRequest(request, "customer/archive");
        }
        NoticeDTO archive = noticeService.findNoticeForModify(id);
        model.addAttribute("notice", archive);
        return handleSpaRequest(request, "customer/modify_archive");
    }

    @PostMapping("/archive/update")
    @ResponseBody
    public ResponseEntity<String> updateArchive(@ModelAttribute NoticeDTO noticeDto,
                                            @RequestParam(value="deleteFileIds", required=false) List<Long> deleteFileIds,
                                            @RequestParam(value="newFiles", required=false) List<MultipartFile> newFiles,
                                            HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("수정 권한이 없습니다.");
        }
        try {
            noticeService.updateNotice(noticeDto, deleteFileIds, newFiles);
            return ResponseEntity.ok("FAQ가 성공적으로 수정되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("수정 중 오류가 발생했습니다.");
        }
    }

    @GetMapping("/inquiry")
    public String inquiryPage(HttpServletRequest request) {
        return handleSpaRequest(request, "customer/inquiry");
    }

    //이메일 발송 관련코드
    private final EmailService emailService;
    @PostMapping("/inquiry/send")
    @ResponseBody
    @PreventDuplicateSubmission
    public ResponseEntity<String> sendInquiry(
            @RequestParam("author") String author,
            @RequestParam("fromEmail") String fromEmail,
            @RequestParam("title") String title,
            @RequestParam("content") String content,
            @RequestParam(value = "files", required = false) List<MultipartFile> files,
            HttpSession session) {

        log.info("--- 1:1 문의 메일 발송 요청 수신 ---");
        log.info("작성자: {}", author);
        log.info("이메일: {}", fromEmail);
        log.info("제목: {}", title);

        try {
            emailService.sendInquiryEmail(author, fromEmail, title, content, files);
            emailService.sendInquiryConfirmationToUser(author, fromEmail, title, content);
            return ResponseEntity.ok("문의 내용이 성공적으로 전송되었습니다.");
        } catch (Exception e) {
            log.error("Failed to send inquiry email", e);
            return ResponseEntity.internalServerError().body("메일 전송 중 오류가 발생했습니다.");
        }
    }
}

