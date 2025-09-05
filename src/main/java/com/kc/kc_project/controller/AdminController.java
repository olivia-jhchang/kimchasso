package com.kc.kc_project.controller;

import com.kc.kc_project.dto.KcBoardDTO;
import com.kc.kc_project.dto.PageRequestDTO;
import com.kc.kc_project.dto.VoucherStatusDTO;
import com.kc.kc_project.service.KcBoardService;
import com.kc.kc_project.service.VoucherStatusService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import com.kc.kc_project.dto.KcInfoDTO;
import com.kc.kc_project.service.KcRequestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

@Controller
@RequiredArgsConstructor
@Slf4j
public class AdminController {
    private final KcRequestService kcRequestService;
    private final KcBoardService kcBoardService;
    private final VoucherStatusService voucherStatusService;

    private String handleSpaRequest(HttpServletRequest request, String fragmentPath) {
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return fragmentPath;
        }
        return "forward:/";
    }

    @GetMapping("/admin")
    public String adminDashboard(HttpSession session, HttpServletRequest request) {
        String role = (String) session.getAttribute("role");
        if (role == null || !role.equals("ADMIN")) {
            return "redirect:/";
        }

        return handleSpaRequest(request, "admin/admin_page");
    }

    // 관리자 옵션별 탭 로딩 (Ajax로 불러옴)
    @GetMapping("/admin/option/{option}")
    public String loadAdminOption(@PathVariable("option") int option,
                                  @ModelAttribute PageRequestDTO pageRequestDTO,
                                  Model model,
                                  HttpSession session,
                                  HttpServletRequest request) {

        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            log.warn("권한 없는 사용자가 관리자 옵션 접근 시도");
            return "redirect:/"; // 안전 처리
        }

        switch (option) {
            case 1:
                // 바우처 현황
                List<VoucherStatusDTO> statusList = voucherStatusService.findAllStatusWithScheduledAmount();
                model.addAttribute("statusList", statusList);

                // 기간별 정산 내역 조회 (페이징 포함)
                if (pageRequestDTO.getPage() <= 0) pageRequestDTO.setPage(1);
                if (pageRequestDTO.getSize() <= 0) pageRequestDTO.setSize(10);

                List<KcInfoDTO> adjustList = kcRequestService.findAdjustListForStatusPage(pageRequestDTO);
                int totalCount = kcRequestService.countAdjustListForStatusPage(pageRequestDTO);
                int totalPages = (int) Math.ceil((double) totalCount / pageRequestDTO.getSize());
                int start = Math.max(1, pageRequestDTO.getPage() - 5);
                int end = Math.min(totalPages == 0 ? 1 : totalPages, pageRequestDTO.getPage() + 5);
                List<Integer> pageNumbers = java.util.stream.IntStream.rangeClosed(start, end).boxed().toList();

                model.addAttribute("adjustList", adjustList);
                model.addAttribute("pageRequestDTO", pageRequestDTO);
                model.addAttribute("pageNumbers", pageNumbers);
                model.addAttribute("totalPages", totalPages);

                return handleSpaRequest(request, "admin/option_voucher_status");

            case 2:
                // 바우처 신청 관리 (검색 조건 포함)
                addPagingAttributesToModel(model, pageRequestDTO,
                        kcRequestService::searchVoucherList,
                        kcRequestService::countSearchVoucherList);
                return handleSpaRequest(request, "admin/option_voucher_manage");

            case 3:
                // 정산 신청 관리
                addPagingAttributesToModel(model, pageRequestDTO,
                        kcRequestService::searchAdjustList,
                        kcRequestService::countSearchAdjustList);
                return handleSpaRequest(request, "admin/option_adjust_manage");

            case 4:
                // 공급업체 관리
                addBoardPagingAttributesToModel(model, pageRequestDTO,
                        kcBoardService::searchSuppliers, // 새로 만들 메소드
                        kcBoardService::countSuppliers);
                return handleSpaRequest(request, "admin/option_supply_manage");

            default:
                return handleSpaRequest(request, "admin/admin_default"); // fallback
        }
    }

    @GetMapping("/admin/detail/{option}/{id}")
    public String loadDetailPage(@PathVariable("option") int option,
                                 @PathVariable("id") Long id,
                                 Model model,
                                 HttpSession session,
                                 HttpServletRequest request) {
        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            return "redirect:/";
        }

        switch (option) {
            case 1:
                // 바우처현황 상세
                KcInfoDTO voucherStatus = kcRequestService.findByIdVoucherAdjust(id);
                model.addAttribute("detail", voucherStatus);
                return handleSpaRequest(request, "admin/detail_voucher_status");

            case 2:
                // 바우처 신청 상세
                KcInfoDTO voucher = kcRequestService.findByIdVoucher(id);
                model.addAttribute("detail", voucher);
                return handleSpaRequest(request, "admin/detail_voucher_manage");

            case 3:
                // 정산 신청 상세
                KcInfoDTO adjust = kcRequestService.findByIdVoucherAdjust(id);
                model.addAttribute("detail", adjust);
                return handleSpaRequest(request, "admin/detail_adjust_manage");

            case 4:
                // 공급업체 관리 상세
                KcBoardDTO supply = kcBoardService.findSupplyById(id);
                model.addAttribute("supply", supply); // 모델명을 supply로 변경
                return handleSpaRequest(request, "admin/detail_supply_manage");

            default:
                return handleSpaRequest(request, "admin/admin_default");
        }
    }

    @PostMapping("/admin/voucher/updateStatus")
    @ResponseBody // 페이지 리프레시 없이 데이터만 반환
    public ResponseEntity<String> updateVoucherStatus(@RequestBody KcInfoDTO dto, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            return ResponseEntity.status(403).body("권한이 없습니다."); // 403 Forbidden
        }

        try {
            log.info("Update Status DTO: {}", dto);
            kcRequestService.updateVoucherStatus(dto);
            return ResponseEntity.ok("상태가 성공적으로 업데이트되었습니다.");
        } catch (Exception e) {
            log.error("Voucher status update failed", e);
            return ResponseEntity.internalServerError().body("업데이트 중 오류가 발생했습니다."); // 500 Internal Server Error
        }
    }

    @PostMapping("/admin/adjust/updateStatus")
    @ResponseBody
    public ResponseEntity<String> updateAdjustStatus(@RequestBody KcInfoDTO dto, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            return ResponseEntity.status(403).body("권한이 없습니다.");
        }
        try {
            log.info("Update Adjust Status DTO: {}", dto);
            kcRequestService.updateAdjustStatus(dto); // 새 서비스 메소드 호출
            return ResponseEntity.ok("상태가 성공적으로 업데이트되었습니다.");
        } catch (Exception e) {
            log.error("Adjust status update failed", e);
            return ResponseEntity.internalServerError().body("업데이트 중 오류가 발생했습니다.");
        }
    }

    private void addPagingAttributesToModel(Model model, PageRequestDTO pageRequestDTO,
                                            Function<PageRequestDTO, List<KcInfoDTO>> listFetcher,
                                            Function<PageRequestDTO, Integer> countFetcher) {
        // 1. 페이지 번호, 사이즈 기본값 설정
        if (pageRequestDTO.getPage() <= 0) pageRequestDTO.setPage(1);
        if (pageRequestDTO.getSize() <= 0) pageRequestDTO.setSize(10);

        log.info("[ADMIN] Listing params: {}", pageRequestDTO);

        // 2. 파라미터로 받은 메소드를 실행하여 데이터와 카운트를 가져옴
        List<KcInfoDTO> list = listFetcher.apply(pageRequestDTO);
        int totalCount = countFetcher.apply(pageRequestDTO);

        // 3. 페이징 계산 (공통 로직)
        int totalPages = (int) Math.ceil((double) totalCount / pageRequestDTO.getSize());
        int start = Math.max(1, pageRequestDTO.getPage() - 5);
        int end = Math.min(totalPages == 0 ? 1 : totalPages, pageRequestDTO.getPage() + 5);
        List<Integer> pageNumbers = IntStream.rangeClosed(start, end).boxed().toList();

        log.info("[ADMIN] Listing result: count={}, pages={}", list.size(), totalPages);

        // 4. 모델에 데이터 추가 (공통 로직)
        model.addAttribute("voucherList", list); // HTML에서는 voucherList라는 이름으로 공통 사용
        model.addAttribute("pageRequestDTO", pageRequestDTO);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageNumbers", pageNumbers);
    }

    private void addBoardPagingAttributesToModel(Model model, PageRequestDTO pageRequestDTO,
                                                 Function<PageRequestDTO, List<KcBoardDTO>> listFetcher,
                                                 Function<PageRequestDTO, Integer> countFetcher) {
        if (pageRequestDTO.getPage() <= 0) pageRequestDTO.setPage(1);
        if (pageRequestDTO.getSize() <= 0) pageRequestDTO.setSize(10);

        List<KcBoardDTO> list = listFetcher.apply(pageRequestDTO);
        int totalCount = countFetcher.apply(pageRequestDTO);

        int totalPages = (int) Math.ceil((double) totalCount / pageRequestDTO.getSize());
        int start = Math.max(1, pageRequestDTO.getPage() - 5);
        int end = Math.min(totalPages == 0 ? 1 : totalPages, pageRequestDTO.getPage() + 5);
        List<Integer> pageNumbers = IntStream.rangeClosed(start, end).boxed().toList();

        model.addAttribute("supplyList", list); // HTML과 변수명 일치
        model.addAttribute("pageRequestDTO", pageRequestDTO);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageNumbers", pageNumbers);
    }

    @PostMapping("/admin/supply/update")
    @ResponseBody
    public ResponseEntity<String> updateSupply(@ModelAttribute KcBoardDTO dto, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            return ResponseEntity.status(403).body("권한이 없습니다.");
        }
        try {
            kcBoardService.updateSupply(dto);
            return ResponseEntity.ok("공급업체 정보가 성공적으로 수정되었습니다.");
        } catch (Exception e) {
            log.error("Supply update failed", e);
            return ResponseEntity.internalServerError().body("수정 중 오류가 발생했습니다.");
        }
    }

    // 신규 등록 페이지로 이동
    @GetMapping("/admin/supply/new")
    public String newSupplyForm(HttpServletRequest request) {
        return handleSpaRequest(request, "admin/newinst_supply_manage");
    }

    // 신규 등록 처리 (직접 입력 방식) 아래는 엑셀
    @PostMapping("/admin/supply/create")
    @ResponseBody
    public ResponseEntity<String> createSupply(@ModelAttribute KcBoardDTO dto, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            return ResponseEntity.status(403).body("권한이 없습니다.");
        }
        try {
            kcBoardService.createNewSupply(dto);
            return ResponseEntity.ok("신규 공급업체가 등록되었습니다.");
        } catch (Exception e) {
            log.error("New supply creation failed", e);
            return ResponseEntity.internalServerError().body("등록 중 오류가 발생했습니다.");
        }
    }

    @PostMapping("/admin/supply/upload-excel")
    @ResponseBody // 페이지 리다이렉트 대신 메시지를 직접 반환
    public ResponseEntity<String> uploadExcel(@RequestParam("excelFile") MultipartFile file) {
        //권한 체크
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("엑셀 파일을 선택해주세요.");
        }
        try {
            int count = kcBoardService.registerSuppliersFromExcel(file);
            return ResponseEntity.ok(count + "개의 공급업체가 성공적으로 등록되었습니다.");
        } catch (Exception e) {
            log.error("Excel upload failed", e);
            return ResponseEntity.internalServerError().body("엑셀 처리 중 오류가 발생했습니다: " + e.getMessage());
        }
    }

    //바우처 현황 분기별 설정
    @PostMapping("/admin/status/create")
    @ResponseBody
    public ResponseEntity<String> createStatus(@RequestBody VoucherStatusDTO dto) {
        try {
            voucherStatusService.createStatus(dto);
            return ResponseEntity.ok("새로운 분기 현황이 설정 되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("등록 중 오류가 발생했습니다: " + e.getMessage());
        }
    }

    @PostMapping("/admin/status/update")
    @ResponseBody
    public ResponseEntity<String> updateStatus(@RequestBody VoucherStatusDTO dto) {
        try {
            voucherStatusService.updateStatus(dto);
            return ResponseEntity.ok("현황 정보가 재설정 되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("수정 중 오류가 발생했습니다: " + e.getMessage());
        }
    }


    @GetMapping("/admin/status/settings")
    public String settingsPage(HttpServletRequest request) {
        return handleSpaRequest(request, "admin/status_settings");
    }

    @GetMapping("/admin/status/api/data")
    @ResponseBody
    public VoucherStatusDTO getStatusData(@RequestParam("period") String period) {
        return voucherStatusService.findStatusByPeriod(period);
    }

    @PostMapping("/admin/adjust/complete")
    @ResponseBody
    public ResponseEntity<String> completeAdjustment(@RequestBody KcInfoDTO dto) { // KcInfoDTO로 받음
        try {
            kcRequestService.processAdjustmentCompletion(dto);
            return ResponseEntity.ok("정산 정보가 등록되었습니다.");
        } catch (IllegalArgumentException e) {
            // 유효성 검사 실패 시(400)
            log.warn("Adjust completion validation failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            // 그 외 서버 오류(500)
            log.error("Adjust completion update failed.", e);
            return ResponseEntity.internalServerError().body("처리 중 오류가 발생했습니다.");
        }
    }

    //바우쳐 현황 엑셀등록
    @GetMapping("/admin/adjust/excel-upload")
    public String adjustExcelUploadPage(HttpServletRequest request) {
        return handleSpaRequest(request, "admin/adjust_excel_upload");
    }

    @PostMapping("/admin/adjust/excel/preview")
    @ResponseBody
    public Map<String, Object> previewAdjustExcel(@RequestParam("excelFile") MultipartFile file) {
        // KcRequestService에 새로 만들 메소드
        return kcRequestService.previewAdjustExcel(file);
    }

    @PostMapping("/admin/adjust/excel/save")
    @ResponseBody
    public ResponseEntity<String> saveAdjustExcel(@RequestParam("excelFile") MultipartFile file,
                                                  @RequestParam("app_period") String appPeriod) {
        try {
            // KcRequestService에 새로 만들 메소드
            int count = kcRequestService.saveAdjustExcel(file, appPeriod);
            return ResponseEntity.ok(count + "건의 정산 내역이 성공적으로 등록되었습니다.");
        } catch (Exception e) {
            log.error("Excel adjust save failed", e);
            return ResponseEntity.internalServerError().body("등록 중 오류가 발생했습니다: " + e.getMessage());
        }
    }

    //엑셀로 다운받아오는 메소드
    @GetMapping("/admin/download/status")
    public void downloadStatusExcel(@ModelAttribute PageRequestDTO pageRequestDTO, HttpServletResponse response) throws IOException {
        setExcelResponseHeaders(response, "ADM_Voucher_Status_List");
        kcRequestService.downloadAdjustListForStatusPageAsExcel(pageRequestDTO, response.getOutputStream());
    }

    @GetMapping("/admin/download/voucher")
    public void downloadVoucherExcel(@ModelAttribute PageRequestDTO pageRequestDTO, HttpServletResponse response) throws IOException {
        setExcelResponseHeaders(response, "ADM_Voucher_Request_List");
        kcRequestService.downloadVoucherListAsExcel(pageRequestDTO, response.getOutputStream());
    }

    @GetMapping("/admin/download/adjust")
    public void downloadAdjustExcel(@ModelAttribute PageRequestDTO pageRequestDTO, HttpServletResponse response) throws IOException {
        setExcelResponseHeaders(response, "ADM_Adjust_Request_List");
        kcRequestService.downloadAdjustListAsExcel(pageRequestDTO, response.getOutputStream());
    }

    @GetMapping("/admin/download/supply")
    public void downloadSupplyExcel(@ModelAttribute PageRequestDTO pageRequestDTO, HttpServletResponse response) throws IOException {
        setExcelResponseHeaders(response, "ADM_Supply_List");
        kcBoardService.downloadSuppliersAsExcel(pageRequestDTO, response.getOutputStream());
    }

    private void setExcelResponseHeaders(HttpServletResponse response, String baseFileName) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss");
        String timestamp = dateFormat.format(new Date());
        String fileName = baseFileName + "_" + timestamp + ".xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
    }
}