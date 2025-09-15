package com.kc.kc_project.controller;

import com.kc.kc_project.aop.PreventDuplicateSubmission;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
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

                List<KcInfoDTO> adjustStatusList = kcRequestService.findAdjustListForStatusPage(pageRequestDTO);
                int totalStatusCount = kcRequestService.countAdjustListForStatusPage(pageRequestDTO);
                addPagingAttributesToModel(model, pageRequestDTO, totalStatusCount, adjustStatusList, "adjustList");

                addDynamicFilterAttributes(model, kcRequestService::findAdjustListForStatusPage);
                return handleSpaRequest(request, "admin/option_voucher_status");

            case 2:
                // 바우처 신청 관리
                List<KcInfoDTO> voucherList = kcRequestService.searchVoucherList(pageRequestDTO);
                int totalVoucherCount = kcRequestService.countSearchVoucherList(pageRequestDTO);
                addPagingAttributesToModel(model, pageRequestDTO, totalVoucherCount, voucherList, "voucherList");

                addDynamicFilterAttributes(model, kcRequestService::searchVoucherList);
                return handleSpaRequest(request, "admin/option_voucher_manage");

            case 3:
                // 정산 신청 관리
                List<KcInfoDTO> adjustList = kcRequestService.searchAdjustList(pageRequestDTO);
                int totalAdjustCount = kcRequestService.countSearchAdjustList(pageRequestDTO);
                addPagingAttributesToModel(model, pageRequestDTO, totalAdjustCount, adjustList, "voucherList");

                addDynamicFilterAttributes(model, kcRequestService::searchAdjustList);
                return handleSpaRequest(request, "admin/option_adjust_manage");

            case 4:
                // 공급업체 관리
                List<KcBoardDTO> supplyList = kcBoardService.searchSuppliers(pageRequestDTO);
                int totalSupplyCount = kcBoardService.countSuppliers(pageRequestDTO);
                addPagingAttributesToModel(model, pageRequestDTO, totalSupplyCount, supplyList, "supplyList");

                model.addAttribute("regionOptions", kcBoardService.getAllRegions());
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
//            case 1:
//                // 바우처현황 상세
//                KcInfoDTO voucherStatus = kcRequestService.findByIdVoucherAdjust(id);
//                model.addAttribute("detail", voucherStatus);
//
//                if ("E".equals(voucherStatus.getApprove_status())) {
//                    model.addAttribute("isAlreadyCompleted", true);
//                }
//
//                return handleSpaRequest(request, "admin/detail_voucher_status");

            case 2:
                // 바우처 신청 상세
                KcInfoDTO voucher = kcRequestService.findByIdVoucher(id);
                model.addAttribute("detail", voucher);
                return handleSpaRequest(request, "admin/detail_voucher_manage");

            case 3:
                // 정산 신청 상세
                KcInfoDTO adjust = kcRequestService.findByIdVoucherAdjust(id);
                if (adjust != null) {
                    // 연간 최대 사용량 조회
                    String kimchiUseLimit = kcRequestService.getKimchiUseLimit();
                    model.addAttribute("kimchiUseLimit", kimchiUseLimit);

                    // 김치 단가 조회
                    VoucherStatusDTO statusDTO = voucherStatusService.findStatusByPeriod(adjust.getRaw_app_period());
                    long kimchiPrice = (statusDTO != null && statusDTO.getKimchi_price() != null) ? statusDTO.getKimchi_price() : 0L;
                    model.addAttribute("kimchiPrice", kimchiPrice);

                    // 바우처 총량 및 기성 정산량 조회
                    Map<String, Object> voucherUsage = kcRequestService.getVoucherUsage(adjust.getVoucher_request_num());
                    model.addAttribute("totalVoucherKg", voucherUsage.getOrDefault("supply_limit", 0));
                    model.addAttribute("usedVoucherKg", voucherUsage.getOrDefault("used_kg", 0));
                }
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
        } catch (IllegalArgumentException e) { // 예외 처리 추가
            log.warn("Voucher status update failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            log.error("Voucher status update failed", e);
            return ResponseEntity.internalServerError().body("업데이트 중 오류가 발생했습니다.");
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
        } catch (IllegalArgumentException e) { // [수정] 예외 처리 추가
            log.warn("Adjust status update failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            log.error("Adjust status update failed", e);
            return ResponseEntity.internalServerError().body("업데이트 중 오류가 발생했습니다.");
        }
    }

    private void addPagingAttributesToModel(Model model, PageRequestDTO pageRequestDTO, int totalCount, List<?> list, String listName) {
        if (pageRequestDTO.getPage() <= 0) pageRequestDTO.setPage(1);
        if (pageRequestDTO.getSize() <= 0) pageRequestDTO.setSize(10);

        int totalPages = (int) Math.ceil((double) totalCount / pageRequestDTO.getSize());
        totalPages = Math.max(totalPages, 1); // 최소 1페이지 보장
        int currentPage = pageRequestDTO.getPage();

        // 페이지 블록 계산 (현재 페이지를 중심으로 앞뒤 2개씩, 총 5개)
        int startPage = Math.max(1, currentPage - 2);
        int endPage = Math.min(totalPages, currentPage + 2);

        // 페이지 블록 보정 로직 (항상 5개의 페이지 번호를 표시하도록 시도)
        if (endPage - startPage < 4) {
            if (startPage == 1) {
                endPage = Math.min(totalPages, startPage + 4);
            } else if (endPage == totalPages) {
                startPage = Math.max(1, endPage - 4);
            }
        }

        List<Integer> pageNumbers = IntStream.rangeClosed(startPage, endPage).boxed().collect(Collectors.toList());

        model.addAttribute(listName, list);
        model.addAttribute("pageRequestDTO", pageRequestDTO);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageNumbers", pageNumbers);
        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);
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
    @PostMapping(value = "/admin/supply/create", consumes = {"multipart/form-data"})
    @ResponseBody
    @PreventDuplicateSubmission
    public ResponseEntity<String> createSupply(@RequestParam(value = "company_name", required = false) String companyName,
                                               @RequestParam(value = "company_num", required = false) String companyNum,
                                               @RequestParam(value = "ceo_name", required = false) String ceoName,
                                               @RequestParam(value = "manager_phone", required = false) String managerPhone,
                                               @RequestParam(value = "email", required = false) String email,
                                               @RequestParam(value = "phone_num", required = false) String phoneNum,
                                               @RequestParam(value = "region", required = false) String region,
                                               @RequestParam(value = "excelFile", required = false) MultipartFile excelFile,
                                               HttpSession session) {

        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            return ResponseEntity.status(403).body("권한이 없습니다.");
        }

        // 엑셀 파일이 함께 전송되었는지 확인
        try {
            if (excelFile != null && !excelFile.isEmpty()) {
                int count = kcBoardService.registerSuppliersFromExcel(excelFile);
                return ResponseEntity.ok(count + "개의 공급업체가 성공적으로 등록되었습니다.");
            } else {
                if (companyName == null || companyName.trim().isEmpty() ||
                        companyNum == null || companyNum.trim().isEmpty()) {
                    return ResponseEntity.badRequest().body("업체명과 사업자등록번호는 필수입니다.");
                }

                // 받은 파라미터로 DTO 객체를 직접 생성
                KcBoardDTO dto = new KcBoardDTO();
                dto.setCompany_name(companyName);
                dto.setCompany_num(companyNum);
                dto.setCeo_name(ceoName);
                dto.setManager_phone(managerPhone);
                dto.setEmail(email);
                dto.setPhone_num(phoneNum);
                dto.setRegion(region);

                kcBoardService.createNewSupply(dto);
                return ResponseEntity.ok("신규 공급업체가 등록되었습니다.");
            }
        } catch (Exception e) {
            log.error("New supply creation/upload failed", e);
            return ResponseEntity.internalServerError().body("등록 중 오류가 발생했습니다: " + e.getMessage());
        }
    }

    //바우처 현황 분기별 설정
    @PostMapping("/admin/status/create")
    @ResponseBody
    @PreventDuplicateSubmission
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
    public String settingsPage(HttpServletRequest request, Model model) {
        List<KcBoardDTO> supplierList = kcBoardService.findAll();
        model.addAttribute("supplierList", supplierList);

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

    //공급업체 엑셀
    @PostMapping("/admin/supply/excel/preview")
    @ResponseBody
    public ResponseEntity<Map<String, Integer>> previewSupplyExcel(@RequestParam("excelFile") MultipartFile excelFile) {
        try {
            Map<String, Integer> result = kcBoardService.previewSuppliersFromExcel(excelFile);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            // 에러 발생 시 프론트엔드에서 처리할 수 있도록 500 상태 코드와 함께 빈 맵 반환
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("newCount", 0, "duplicateCount", 0));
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
    @PreventDuplicateSubmission
    public ResponseEntity<String> saveAdjustExcel(@RequestParam("excelFile") MultipartFile file,
                                                  @RequestParam("app_period") String appPeriod,
                                                  HttpSession session) {
        try {
            // 세션에서 현재 로그인한 관리자(사용자) 정보 가져오기
            KcBoardDTO loginUser = (KcBoardDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
            }
            // 서비스의 저장 메서드 호출 시 member_num 전달
            int count = kcRequestService.saveAdjustExcel(file, appPeriod, loginUser.getMember_num());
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

    //동적필터를 위해 데이터 모델에 담아주는 헬퍼메소드
    private void addDynamicFilterAttributes(Model model, Function<PageRequestDTO, List<KcInfoDTO>> listFetcher) {
        List<KcInfoDTO> fullList = listFetcher.apply(new PageRequestDTO()); // 전체 목록 조회
        model.addAttribute("regionOptions", fullList.stream().map(KcInfoDTO::getRegion).distinct().collect(Collectors.toList()));
        model.addAttribute("supplierOptions", fullList.stream().map(KcInfoDTO::getCompany_name).distinct().collect(Collectors.toList()));
        model.addAttribute("restaurantOptions", fullList.stream().map(KcInfoDTO::getRestauran_name).distinct().collect(Collectors.toList()));
    }

    @DeleteMapping("/admin/adjust/delete/{id}")
    @ResponseBody
    public ResponseEntity<String> deleteAdjust(@PathVariable("id") Long id, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한이 없습니다.");
        }
        try {
            kcRequestService.deleteVoucherAdjust(id);
            return ResponseEntity.ok("정산 신청 내역이 삭제되었습니다.");
        } catch (Exception e) {
            log.error("Adjust delete failed", e);
            return ResponseEntity.internalServerError().body("삭제 중 오류가 발생했습니다.");
        }
    }

    @PostMapping("/admin/status/check-suppliers-from-excel")
    @ResponseBody
    public ResponseEntity<List<String>> checkSuppliersFromExcel(@RequestParam("excelFile") MultipartFile excelFile) {
        try {
            List<String> companyNums = kcBoardService.getCompanyNumsFromExcel(excelFile);
            return ResponseEntity.ok(companyNums);
        } catch (Exception e) {
            log.error("엑셀 파일 처리 중 오류 발생", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ArrayList<>());
        }
    }

    @PostMapping("/admin/supply/check-duplicate")
    @ResponseBody
    public ResponseEntity<Map<String, Boolean>> checkDuplicateCompanyNum(@RequestBody Map<String, String> payload) {
        String companyNum = payload.get("company_num");
        boolean isDuplicate = kcBoardService.isCompanyNumDuplicate(companyNum);
        Map<String, Boolean> response = new HashMap<>();
        response.put("isDuplicate", isDuplicate);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/admin/voucher/delete/{id}")
    @ResponseBody
    public ResponseEntity<String> deleteVoucher(@PathVariable("id") Long id, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한이 없습니다.");
        }
        try {
            kcRequestService.deleteVoucher(id); // 기존 사용자 페이지용 삭제 서비스 재활용
            return ResponseEntity.ok("바우처 신청 내역이 삭제되었습니다.");
        } catch (Exception e) {
            log.error("Voucher delete failed", e);
            return ResponseEntity.internalServerError().body("삭제 중 오류가 발생했습니다.");
        }
    }

}