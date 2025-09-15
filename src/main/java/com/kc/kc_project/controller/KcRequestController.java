package com.kc.kc_project.controller;

import com.kc.kc_project.aop.PreventDuplicateSubmission;
import com.kc.kc_project.dto.KcBoardDTO;
import com.kc.kc_project.dto.KcInfoDTO;
import com.kc.kc_project.dto.KcInfoSaveDTO;
import com.kc.kc_project.dto.PageRequestDTO;
import com.kc.kc_project.dto.VoucherStatusDTO;
import com.kc.kc_project.repository.KcRepository;
import com.kc.kc_project.service.KcBoardService;
import com.kc.kc_project.service.KcRequestService;
import com.kc.kc_project.service.VoucherStatusService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@RequestMapping("/request")
@Slf4j
public class KcRequestController {
    private final KcRequestService kcRequestService;
    private final KcRepository kcRepository;
    private final VoucherStatusService voucherStatusService;

    private String handleSpaRequest(HttpServletRequest request, String fragmentPath) {
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return fragmentPath; // AJAX 요청이면 HTML 조각 반환
        }
        return "forward:/";
    }

    @GetMapping("/main")
    public String requestMainPage(HttpServletRequest request) {
        return handleSpaRequest(request, "request/request_main");
    }

    @GetMapping("/status")
    @ResponseBody
    public VoucherStatusDTO getVoucherStatus(@RequestParam("period") String period, HttpSession session) {
        KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
        if (loginUser == null) {
            return null;
        }
        return kcRequestService.getVoucherStatusForUser(loginUser, period);
    }

    @GetMapping("/save")
    public String save(Model model, HttpServletRequest request) {
        model.addAttribute("request", new KcInfoDTO());
        String kimchiUseLimit = kcRequestService.getKimchiUseLimit();
        model.addAttribute("kimchiUseLimit", kimchiUseLimit);
        return handleSpaRequest(request, "request/request_save :: saveFragment");
    }

    @PostMapping("/save")
    @ResponseBody
    @PreventDuplicateSubmission
    public Map<String, Object> save(KcInfoSaveDTO kcInfoSaveDTO,
                                    @RequestParam("support_docs") MultipartFile supportDocs) {
        Map<String, Object> res = new HashMap<>();

        try {
            byte[] supportDocsBytes = null;
            if (!supportDocs.isEmpty()) {
                supportDocsBytes = supportDocs.getBytes();
                log.info("filename:{}", supportDocs.getOriginalFilename());
                kcInfoSaveDTO.setOriginalFilename(supportDocs.getOriginalFilename());
            }

            kcRequestService.saveVoucher(kcInfoSaveDTO, supportDocsBytes);

            res.put("code", 200);
            res.put("message", "정상적으로 등록되었습니다.");
        } catch (Exception e) {
            res.put("code", 500);
            res.put("message", "에러 발생: " + e.getMessage());
        }
        return res;
    }

    @GetMapping("/list")
    public String findAll(@ModelAttribute PageRequestDTO pageRequestDTO,
                          Model model, HttpServletRequest request, HttpSession session) {

        KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
        if (loginUser == null) {
            return handleSpaRequest(request, "request/voucher_list");
        }
        pageRequestDTO.setMember_num(loginUser.getMember_num());

        List<KcInfoDTO> list = kcRequestService.findPageVoucher(pageRequestDTO);
        int totalCount = kcRequestService.countAllVoucher(pageRequestDTO);

        int currentPage = pageRequestDTO.getPage();
        int size = pageRequestDTO.getSize();
        int totalPages = (int) Math.ceil((double) totalCount / size);
        totalPages = Math.max(totalPages, 1);
        int startPage = Math.max(1, currentPage - 2);
        int endPage = Math.min(totalPages, currentPage + 2);

        if (endPage - startPage < 4) {
            if (startPage == 1) endPage = Math.min(totalPages, startPage + 4);
            else if (endPage == totalPages) startPage = Math.max(1, endPage - 4);
        }

        // 모델에 데이터 추가
        model.addAttribute("KcRequestList", list);
        model.addAttribute("pageRequestDTO", pageRequestDTO); // DTO 자체를 전달하여 검색 조건 유지
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageNumbers", IntStream.rangeClosed(startPage, endPage).boxed().collect(Collectors.toList()));
        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);

        return handleSpaRequest(request, "request/voucher_list");
    }

    @GetMapping("detail/{requestNum}")
    public String findById(@PathVariable("requestNum") Long requestNum, Model model, HttpServletRequest request, HttpSession session, HttpServletResponse response) throws IOException {
        KcInfoDTO kcInfoDTO = kcRequestService.findByIdVoucherForRequest(requestNum);
        KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
        String userRole = (String) session.getAttribute("role");

        if (kcInfoDTO == null || loginUser == null ||
                (!"ADMIN".equals(userRole) && !loginUser.getMember_num().equals(kcInfoDTO.getMember_num()))) {

            log.warn("권한 없는 사용자가 바우처 상세 페이지 접근 시도. 사용자: {}, 요청번호: {}", loginUser != null ? loginUser.getMember_num() : "비로그인", requestNum);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN); // 403 상태 코드
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("권한이 없는 접근입니다.");
            return null;
        }

        String kimchiUseLimit = kcRequestService.getKimchiUseLimit();
        model.addAttribute("kimchiUseLimit", kimchiUseLimit);

        model.addAttribute("request", kcInfoDTO);
        return handleSpaRequest(request, "request/request_detail :: detailFragment");
    }

    @PostMapping("/update/{requestNum}")
    @ResponseBody
    public Map<String, Object> update(@PathVariable("requestNum") Long requestNum,
                                      KcInfoSaveDTO kcInfoSaveDTO,
                                      @RequestParam(value = "support_docs", required = false) MultipartFile supportDocs,
                                      @RequestParam(value = "delete_support_docs", defaultValue = "false") boolean deleteSupportDocs) {
        Map<String, Object> res = new HashMap<>();
        try {
            kcInfoSaveDTO.setRequest_num(requestNum);

            byte[] supportDocsBytes = null;
            if (supportDocs != null && !supportDocs.isEmpty()) {
                supportDocsBytes = supportDocs.getBytes();
                log.info("update filename: {}", supportDocs.getOriginalFilename());
                kcInfoSaveDTO.setOriginalFilename(supportDocs.getOriginalFilename());
            }

            kcRequestService.updateVoucher(kcInfoSaveDTO, supportDocsBytes, deleteSupportDocs);

            res.put("code", 200);
            res.put("message", "정상적으로 수정되었습니다.");
        } catch (Exception e) {
            res.put("code", 500);
            res.put("message", "에러 발생: " + e.getMessage());
        }
        return res;
    }

    @GetMapping("/delete/{requestNum}")
    @ResponseBody
    public String delete(@PathVariable("requestNum") Long requestNum) {
        kcRequestService.deleteVoucher(requestNum);
        return "OK";
    }

    // 여기서부터 정산

    @GetMapping("/save_adjust")
    public String saveAdjust(Model model, HttpServletRequest request) {
        model.addAttribute("request", new KcInfoDTO());
        String kimchiUseLimit = kcRequestService.getKimchiUseLimit();

        model.addAttribute("kimchiUseLimit", kimchiUseLimit);
        return handleSpaRequest(request, "request/adjustment_save :: saveFragment");
    }

    @PostMapping("/save_adjust")
    @ResponseBody
    @PreventDuplicateSubmission
    public Map<String, Object> saveAdjust(KcInfoSaveDTO kcInfoSaveDTO,
                                          @RequestParam("support_docs") MultipartFile supportDocs,
                                          @RequestParam("supply_docs") MultipartFile supplyDocs) {
        Map<String, Object> res = new HashMap<>();

        try {
            byte[] supportDocsBytes = null;
            byte[] supplyDocsBytes = null;
            if (!supportDocs.isEmpty()) {
                supportDocsBytes = supportDocs.getBytes();
                log.info("filename:{}", supportDocs.getOriginalFilename());
                kcInfoSaveDTO.setOriginalFilename(supportDocs.getOriginalFilename());
            }
            if (!supplyDocs.isEmpty()) {
                supplyDocsBytes = supplyDocs.getBytes();
                log.info("filename:{}", supplyDocs.getOriginalFilename());
                kcInfoSaveDTO.setSupplyOriginalFilename(supplyDocs.getOriginalFilename());
            }

            kcRequestService.saveVoucherAdjust(kcInfoSaveDTO, supportDocsBytes, supplyDocsBytes);

            res.put("code", 200);
            res.put("message", "정상적으로 등록되었습니다.");
        } catch (Exception e) {
            res.put("code", 500);
            res.put("message", "에러 발생: " + e.getMessage());
        }
        return res;
    }

    @GetMapping("/list_adjust")
    public String findAllAdjust(@ModelAttribute PageRequestDTO pageRequestDTO,
                                Model model, HttpServletRequest request, HttpSession session) {

        KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
        if (loginUser == null) {
            return handleSpaRequest(request, "request/adjustment_list");
        }
        pageRequestDTO.setMember_num(loginUser.getMember_num());

        // DTO를 사용하여 목록과 총 개수 조회
        List<KcInfoDTO> list = kcRequestService.findPageVoucherAdjust(pageRequestDTO);
        int totalCount = kcRequestService.countAllVoucherAdjust(pageRequestDTO);

        // DTO의 page, size를 사용하여 페이징 블록 계산
        int currentPage = pageRequestDTO.getPage();
        int size = pageRequestDTO.getSize();
        int totalPages = (int) Math.ceil((double) totalCount / size);
        totalPages = Math.max(totalPages, 1);
        int startPage = Math.max(1, currentPage - 2);
        int endPage = Math.min(totalPages, currentPage + 2);

        if (endPage - startPage < 4) {
            if (startPage == 1) endPage = Math.min(totalPages, startPage + 4);
            else if (endPage == totalPages) startPage = Math.max(1, endPage - 4);
        }

        // 모델에 데이터 추가
        model.addAttribute("KcRequestList", list);
        model.addAttribute("pageRequestDTO", pageRequestDTO);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageNumbers", IntStream.rangeClosed(startPage, endPage).boxed().collect(Collectors.toList()));
        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);

        return handleSpaRequest(request, "request/adjustment_list");
    }

    @GetMapping("/detail_adjust/{requestNum}")
    public String findByIdAdjust(@PathVariable("requestNum") Long requestNum, Model model, HttpServletRequest request, HttpSession session, HttpServletResponse response)  throws IOException {
        KcInfoDTO kcInfoDTO = kcRequestService.findByIdVoucherAdjust(requestNum);
        KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
        String userRole = (String) session.getAttribute("role");

        if (kcInfoDTO == null || loginUser == null ||
                (!"ADMIN".equals(userRole) && !loginUser.getMember_num().equals(kcInfoDTO.getMember_num()))) {

            log.warn("권한 없는 사용자가 정산 상세 페이지 접근 시도. 사용자: {}, 요청번호: {}", loginUser != null ? loginUser.getMember_num() : "비로그인", requestNum);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN); // 403 상태 코드
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("권한이 없는 접근입니다.");
            return null;
        }
        String kimchiUseLimit = kcRequestService.getKimchiUseLimit();

        VoucherStatusDTO statusDTO = voucherStatusService.findStatusByPeriod(kcInfoDTO.getRaw_app_period());
        long kimchiPrice = (statusDTO != null && statusDTO.getKimchi_price() != null) ? statusDTO.getKimchi_price() : 0L;

        Map<String, Object> voucherUsage = kcRequestService.getVoucherUsage(kcInfoDTO.getVoucher_request_num());
        long totalVoucherKg = ((Number) voucherUsage.getOrDefault("supply_limit", 0)).longValue();
        long usedVoucherKg = ((Number) voucherUsage.getOrDefault("used_kg", 0)).longValue();

        model.addAttribute("kimchiUseLimit", kimchiUseLimit);
        model.addAttribute("kimchiPrice", kimchiPrice);
        model.addAttribute("totalVoucherKg", totalVoucherKg);
        model.addAttribute("usedVoucherKg", usedVoucherKg);
        model.addAttribute("request", kcInfoDTO);

        return handleSpaRequest(request, "request/adjustment_detail :: detailFragment");
    }

    @PostMapping("/update_adjust/{requestNum}")
    @ResponseBody
    public Map<String, Object> updateAdjust(@PathVariable("requestNum") Long requestNum,
                                            KcInfoSaveDTO kcInfoSaveDTO,
                                            @RequestParam(value = "support_docs", required = false) MultipartFile supportDocs,
                                            @RequestParam(value = "supply_docs", required = false) MultipartFile supplyDocs,
                                            @RequestParam(value = "delete_support_docs", defaultValue = "false") boolean deleteSupportDocs,
                                            @RequestParam(value = "delete_supply_docs", defaultValue = "false") boolean deleteSupplyDocs) {
        Map<String, Object> res = new HashMap<>();
        try {
            kcInfoSaveDTO.setRequest_num(requestNum);

            byte[] supportDocsBytes = null;
            byte[] supplyDocsBytes = null;

            if (supportDocs != null && !supportDocs.isEmpty()) {
                supportDocsBytes = supportDocs.getBytes();
                log.info("update filename: {}", supportDocs.getOriginalFilename());
                kcInfoSaveDTO.setOriginalFilename(supportDocs.getOriginalFilename());
            }
            if (supplyDocs != null && !supplyDocs.isEmpty()) {
                supplyDocsBytes = supplyDocs.getBytes();
                log.info("filename:{}", supplyDocs.getOriginalFilename());
                kcInfoSaveDTO.setSupplyOriginalFilename(supplyDocs.getOriginalFilename());
            }
            kcRequestService.updateVoucherAdjust(kcInfoSaveDTO, supportDocsBytes, supplyDocsBytes, deleteSupportDocs, deleteSupplyDocs);

            res.put("code", 200);
            res.put("message", "정상적으로 수정되었습니다.");
        } catch (Exception e) {
            res.put("code", 500);
            res.put("message", "에러 발생: " + e.getMessage());
        }
        return res;
    }

    @GetMapping("/delete_adjust/{requestNum}")
    @ResponseBody
    public String deleteAdjust(@PathVariable("requestNum") Long requestNum) {
        kcRequestService.deleteVoucherAdjust(requestNum);
        return "OK";
    }

    @GetMapping("/file/{requestNum}")
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long requestNum) {
        KcInfoDTO fileInfo = kcRequestService.findSupportDocsById(requestNum);

        if (fileInfo == null || fileInfo.getSupport_docs() == null) {
            return ResponseEntity.notFound().build();
        }

        byte[] fileData = fileInfo.getSupport_docs();
        String originalFilename = fileInfo.getOriginalFilename() != null ? fileInfo.getOriginalFilename() : "downloaded_file";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition
                .attachment()
                .filename(originalFilename, StandardCharsets.UTF_8)
                .build());

        return new ResponseEntity<>(fileData, headers, HttpStatus.OK);
    }

    @GetMapping("/file_adjust/{requestNum}")
    public ResponseEntity<byte[]> downloadFileAdjust(@PathVariable Long requestNum,
                                                     @RequestParam("fileType") String fileType) {
        // 파일 정보와 원본 파일명을 담을 변수
        byte[] fileData = null;
        String originalFilename = "downloaded_file";

        if ("support_docs".equals(fileType)) {
            // '증명서류' 다운로드 요청일 경우
            KcInfoDTO fileInfo = kcRequestService.findSupportDocsByIdAdjust(requestNum);
            if (fileInfo != null) {
                fileData = fileInfo.getSupport_docs();
                originalFilename = fileInfo.getOriginalFilename();
            }
        } else if ("supply_docs".equals(fileType)) {
            // '김치공급증명' 다운로드 요청일 경우 (새로운 서비스 메소드 호출)
            KcInfoDTO fileInfo = kcRequestService.findSupportDocsByIdAdjust(requestNum);
            if (fileInfo != null) {
                fileData = fileInfo.getSupply_docs(); //
                originalFilename = fileInfo.getSupplyOriginalFilename(); //
            }
        }

        if (fileData == null || fileData.length == 0) {
            return ResponseEntity.notFound().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition
                .attachment()
                .filename(originalFilename != null ? originalFilename : "downloaded_file", StandardCharsets.UTF_8)
                .build());

        return new ResponseEntity<>(fileData, headers, HttpStatus.OK);
    }

    //엑셀다운
    @GetMapping("/download/voucher")
    public void downloadVoucherExcel(HttpSession session, HttpServletResponse response) throws IOException {
        KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
        setExcelResponseHeaders(response, "Voucher_List");
        kcRequestService.downloadMyVoucherListAsExcel(loginUser.getMember_num(), response.getOutputStream());
    }

    @GetMapping("/download/adjust")
    public void downloadAdjustExcel(HttpSession session, HttpServletResponse response) throws IOException {
        KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
        setExcelResponseHeaders(response, "Adjust_List");
        kcRequestService.downloadMyAdjustListAsExcel(loginUser.getMember_num(), response.getOutputStream());
    }

    private void setExcelResponseHeaders(HttpServletResponse response, String baseFileName) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String timestamp = dateFormat.format(new Date());
        String fileName = baseFileName + "_" + timestamp + ".xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
    }

    @GetMapping("/approved-restaurants")
    @ResponseBody
    public List<KcInfoDTO> getApprovedRestaurants(@RequestParam("period") String period,
                                                  @RequestParam(value="current_adjust_num", required=false) Long currentAdjustRequestNum, // [수정] 파라미터 추가
                                                  HttpSession session) {
        KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
        if (loginUser == null) {
            return new java.util.ArrayList<>();
        }
        return kcRequestService.findApprovedVouchersForQuarter(loginUser.getMember_num(), period, currentAdjustRequestNum);
    }

    @GetMapping("/voucher-usage/{voucherRequestNum}")
    @ResponseBody
    public Map<String, Object> getVoucherUsage(@PathVariable("voucherRequestNum") Long voucherRequestNum) {
        return kcRequestService.getVoucherUsage(voucherRequestNum);
    }
}