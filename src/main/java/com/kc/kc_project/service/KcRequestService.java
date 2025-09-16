package com.kc.kc_project.service;

import com.kc.kc_project.dto.*;
import com.kc.kc_project.repository.KcRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class KcRequestService {
    private final KcRepository kcRepository;
    private static final Logger log = LoggerFactory.getLogger(KcRequestService.class);

    public void saveVoucher(KcInfoSaveDTO kcInfoSaveDTO, byte[] supportDocs) {
        kcRepository.saveVoucher(kcInfoSaveDTO, supportDocs);
    }

    public int countAllVoucher(PageRequestDTO pageRequestDTO){
        return kcRepository.countMyVouchers(pageRequestDTO);
    }

    public List<KcInfoDTO> findPageVoucher(PageRequestDTO pageRequestDTO) {
        return kcRepository.searchMyVouchers(pageRequestDTO);
    }

    public KcInfoDTO findByIdVoucher(Long requestNum) {
        return kcRepository.findByIdVoucher(requestNum);
    }

    public KcInfoDTO findByIdVoucherForRequest(Long requestNum) {
        return kcRepository.findByIdForRequest(requestNum);
    }

    public void updateVoucher(KcInfoSaveDTO kcInfoSaveDTO, byte[] supportDocs, boolean deleteSupportDocs) {
        kcRepository.updateVoucher(kcInfoSaveDTO, supportDocs, deleteSupportDocs);
    }

    public void deleteVoucher(Long requestNum) {
        kcRepository.deleteVoucher(requestNum);
    }

    //정산
    @Transactional
    public void saveVoucherAdjust(KcInfoSaveDTO kcInfoSaveDTO, byte[] supportDocs, byte[] supplyDocs) {
        String quarterlyPeriod = kcInfoSaveDTO.getApp_period();
        Long voucherRequestNum = kcInfoSaveDTO.getVoucher_request_num();
        Long newUsageKg = kcInfoSaveDTO.getAdjust_money(); // adjust_money는 이제 kg 값을 의미

        if (voucherRequestNum == null || newUsageKg == null) {
            throw new IllegalArgumentException("필수 정보(바우처 선택, 사용량)가 누락되었습니다.");
        }

        KcInfoDTO voucherInfo = kcRepository.findVoucherBaseInfoById(voucherRequestNum);
        if (voucherInfo == null) {
            throw new IllegalArgumentException("존재하지 않는 바우처입니다.");
        }
        Long supplyLimit = voucherInfo.getSupply_money();
        Long alreadyUsedKg = kcRepository.sumUsedKgForVoucher(voucherRequestNum);

        if ((alreadyUsedKg + newUsageKg) > supplyLimit) {
            throw new IllegalArgumentException("신청량이 바우처의 잔여량을 초과합니다. (잔여량: " + (supplyLimit - alreadyUsedKg) + "kg)");
        }

        String region = kcRepository.findRegionByVoucherInfo(kcInfoSaveDTO);
        kcInfoSaveDTO.setApp_period(quarterlyPeriod);

        kcRepository.saveVoucherAdjust(kcInfoSaveDTO, supportDocs, supplyDocs, region);
    }

    public Map<String, Object> getVoucherUsage(Long voucherRequestNum) {
        Map<String, Object> usageData = new HashMap<>();
        KcInfoDTO voucherInfo = kcRepository.findVoucherBaseInfoById(voucherRequestNum);
        Long usedKg = kcRepository.sumUsedKgForVoucher(voucherRequestNum);

        usageData.put("supply_limit", voucherInfo != null ? voucherInfo.getSupply_money() : 0);
        usageData.put("used_kg", usedKg);
        return usageData;
    }

    public int countAllVoucherAdjust(PageRequestDTO pageRequestDTO) {
        return kcRepository.countMyAdjusts(pageRequestDTO);
    }

    public List<KcInfoDTO> findPageVoucherAdjust(PageRequestDTO pageRequestDTO) {
        return kcRepository.searchMyAdjusts(pageRequestDTO);
    }

    public KcInfoDTO findByIdVoucherAdjust(Long requestNum) {
        return kcRepository.findByIdVoucherAdjust(requestNum);
    }

    public void updateVoucherAdjust(KcInfoSaveDTO kcInfoSaveDTO, byte[] supportDocs, byte[] supplyDocs, boolean deleteSupportDocs, boolean deleteSupplyDocs) {
        kcRepository.updateVoucherAdjust(kcInfoSaveDTO, supportDocs, supplyDocs, deleteSupportDocs, deleteSupplyDocs);
    }

    public void deleteVoucherAdjust(Long requestNum) {
        kcRepository.deleteVoucherAdjust(requestNum);
    }

    public List<KcInfoDTO> searchVoucherList(PageRequestDTO pageRequestDTO) {
        return kcRepository.searchVoucherList(pageRequestDTO);
    }

    public int countSearchVoucherList(PageRequestDTO pageRequestDTO) {
        return kcRepository.countSearchVoucherList(pageRequestDTO);
    }

    public KcInfoDTO findSupportDocsById(Long requestNum) {
        return kcRepository.findSupportDocsById(requestNum);
    }

    public KcInfoDTO findSupportDocsByIdAdjust(Long requestNum) {
        return kcRepository.findSupportDocsByIdAdjust(requestNum);
    }

    public void updateVoucherStatus(KcInfoDTO dto) {
        int updatedRows = kcRepository.updateVoucherStatus(dto);
        if (updatedRows == 0) {
            throw new IllegalArgumentException("이미 삭제되었거나 존재하지 않는 신청 정보입니다.");
        }
    }

    public List<KcInfoDTO> searchAdjustList(PageRequestDTO pageRequestDTO) {
        return kcRepository.searchAdjustList(pageRequestDTO);
    }

    public int countSearchAdjustList(PageRequestDTO pageRequestDTO) {
        return kcRepository.countSearchAdjustList(pageRequestDTO);
    }

    @Transactional
    public void updateAdjustStatus(KcInfoDTO dto) {
        int updatedRows;
        if ("E".equals(dto.getApprove_status())) {
            if (dto.getAdjust_money() == null || (dto.getDeposit_date() == null || dto.getDeposit_date().isEmpty())) {
                throw new IllegalArgumentException("정산 완료 처리 시, 입금일은 필수입니다.");
            }
            dto.setComplete_adjust(dto.getAdjust_money());
            updatedRows = kcRepository.updateAdjustCompletion(dto);
        } else {
            updatedRows = kcRepository.updateAdjustStatus(dto);
        }

        if (updatedRows == 0) {
            throw new IllegalArgumentException("이미 삭제되었거나 존재하지 않는 신청 정보입니다.");
        }
    }

    public int countAdjustListForStatusPage(PageRequestDTO dto) {
        return kcRepository.countAdjustListForStatusPage(dto);
    }

    public List<KcInfoDTO> findAdjustListForStatusPage(PageRequestDTO dto) {
        return kcRepository.findAdjustListForStatusPage(dto);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void processAdjustmentCompletion(KcInfoDTO dto) {

        if (dto.getComplete_adjust() < 0) {
            throw new IllegalArgumentException("정산 완료 금액은 0 이상이어야 합니다.");
        }

        // 유효성 검사를 위한 데이터 조회
        KcInfoDTO originalRequest = kcRepository.findByIdVoucherAdjust(dto.getRequest_num());
        VoucherStatusDTO quarterlyStatus = kcRepository.selectStatusByPeriod(originalRequest.getApp_period());
        Long currentCompletedAmountInQuarter = kcRepository.sumCompletedAmountByPeriod(originalRequest.getApp_period());

        // 유효성 검사
        if (dto.getComplete_adjust() > originalRequest.getAdjust_money()) {
            throw new IllegalArgumentException("입력한 정산금액이 정산 예정금액을 초과할 수 없습니다.");
        }
        if (quarterlyStatus != null && dto.getComplete_adjust() > quarterlyStatus.getIndividual_limit()) {
            throw new IllegalArgumentException("입력한 정산금액이 개별 지원 상한액을 초과할 수 없습니다.");
        }
        if (quarterlyStatus != null && (currentCompletedAmountInQuarter + dto.getComplete_adjust()) > quarterlyStatus.getTotal_budget()) {
            throw new IllegalArgumentException("이번 정산으로 인해 분기별 총 지원예산을 초과하게 됩니다.");
        }

        // 1. 개별 정산 요청 건의 상태를 '정산완료(E)'로 업데이트
        kcRepository.updateAdjustCompletion(dto);

        // 2. 해당 회원의 전체 '정산완료' 금액을 다시 계산
        Long newTotalCompletedForMember = kcRepository.sumAllCompletedAmountForMember(dto.getMember_num());

        // 3. 회원 정보 테이블에 새로운 총 정산완료 금액을 업데이트
        kcRepository.updateMemberTempTotalAmount(dto.getMember_num(), newTotalCompletedForMember);
    }

    //바우처 현황 엑셀등록
    public Map<String, Object> previewAdjustExcel(MultipartFile file) {
        Map<String, Object> result = new HashMap<>();
        int rowCount = 0;
        long totalAdjustAmount = 0;

        if (file.isEmpty()) {
            result.put("rowCount", 0);
            result.put("totalAdjustAmount", 0L);
            return result;
        }

        try (InputStream is = file.getInputStream(); Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || getCellStringValue(row, 0, formatter).isEmpty()) {
                    continue; // 첫 번째 열(사업자번호)이 비어있으면 건너뛰기
                }
                rowCount++;
                totalAdjustAmount += parseLongFromCell(row, 2, formatter); // C열(정산금액) 합산
            }
        } catch (Exception e) {
            throw new RuntimeException("엑셀 파일 미리보기 분석 중 오류가 발생했습니다: " + e.getMessage(), e);
        }

        result.put("rowCount", rowCount);
        result.put("totalAdjustAmount", totalAdjustAmount);
        return result;
    }

    @Transactional
        public int saveAdjustExcel(MultipartFile file, String appPeriod, Long memberNum) throws Exception {
            if (file.isEmpty()) {
                throw new Exception("업로드된 파일이 비어있습니다.");
            }
            try (InputStream is = file.getInputStream(); Workbook workbook = WorkbookFactory.create(is)) {
                Sheet sheet = workbook.getSheetAt(0);
                DataFormatter formatter = new DataFormatter();
                int count = 0;

                for (int i = 0; i <= sheet.getLastRowNum(); i++) { // 헤더(첫 줄) 제외
                    Row row = sheet.getRow(i);
                    if (row == null || getCellStringValue(row, 0, formatter).isEmpty()) {
                        continue; // 첫 번째 열이 비어있으면 건너뛰기
                    }

                    KcInfoDTO dto = new KcInfoDTO();
                    dto.setMember_num(memberNum); // 세션에서 받은 member_num 설정
                    dto.setApp_period(appPeriod);
                    dto.setApprove_status("Y"); // 상태는 'Y'로 고정

                    dto.setCompany_num(getCellStringValue(row, 0, formatter));      // A열: 외식업체 사업자번호
                    dto.setCompany_name(getCellStringValue(row, 1, formatter));      // B열: 외식업체명
                    dto.setAdjust_money(parseLongFromCell(row, 2, formatter));         // C열: 정산금액
                    dto.setDeposit_date(getCellStringValue(row, 3, formatter));
                    dto.setRegion(getCellStringValue(row, 4, formatter));

                    kcRepository.insertAdjustFromExcel(dto);
                    count++;
                }

                if (count == 0) {
                    throw new Exception("엑셀 파일의 내용은 올바르나, 시스템에 등록할 유효한 데이터가 없습니다. 공급업체 사업자번호를 확인해주세요.");
                }

                return count;
            } catch (Exception e) {
                throw new Exception("엑셀 처리 중 오류가 발생했습니다: " + e.getMessage());
            }
        }

    private String getCellStringValue(Row row, int cellIndex, DataFormatter formatter) {
        if (row == null) return "";
        Cell cell = row.getCell(cellIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return "";
        return formatter.formatCellValue(cell).trim();
    }

    private long parseLongFromCell(Row row, int cellIndex, DataFormatter formatter) {
        try {
            String cellValue = getCellStringValue(row, cellIndex, formatter).replace(",", "");
            return Long.parseLong(cellValue);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    //엑셀 다운받기 (관리자 - 바우처 현황))
    public void downloadAdjustListForStatusPageAsExcel(PageRequestDTO pageRequestDTO, OutputStream outputStream) throws IOException {
        List<KcInfoDTO> list = kcRepository.findAllAdjustForStatusPageForExcel(pageRequestDTO);
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Voucher Status List");
            Row header = sheet.createRow(0);
            String[] headers = {"No.", "바우처 기간", "공급업체명", "공급업체 사업자번호", "외식업체명", "외식업체 사업자번호", "지역", "상태", "정산 금액"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);

            for (int i = 0; i < list.size(); i++) {
                KcInfoDTO dto = list.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(dto.getRequest_num());
                row.createCell(1).setCellValue(dto.getApp_period());
                row.createCell(2).setCellValue(dto.getCompany_name());
                row.createCell(3).setCellValue(dto.getCompany_num());
                row.createCell(4).setCellValue(dto.getRestauran_name());
                row.createCell(5).setCellValue(dto.getRestauran_num());
                row.createCell(6).setCellValue(dto.getRegion());
                row.createCell(7).setCellValue(Objects.equals(dto.getApprove_status(), "E") ? "정산완료" : "승인");
                if (dto.getAdjust_money() != null) row.createCell(8).setCellValue(dto.getAdjust_money());
            }
            workbook.write(outputStream);
            outputStream.flush();
        }
    }

    // 관리자 - 바우처 신청 관리
    public void downloadVoucherListAsExcel(PageRequestDTO pageRequestDTO, OutputStream outputStream) throws IOException {
        List<KcInfoDTO> list = kcRepository.findAllVoucherForExcel(pageRequestDTO);
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Voucher Request List");
            Row header = sheet.createRow(0);
            String[] headers = {"No.", "바우처 기간", "공급업체명", "외식업체명", "지역", "상태", "지원 금액"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);

            for (int i = 0; i < list.size(); i++) {
                KcInfoDTO dto = list.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(dto.getRequest_num());
                row.createCell(1).setCellValue(dto.getApp_period());
                row.createCell(2).setCellValue(dto.getCompany_name());
                row.createCell(3).setCellValue(dto.getRestauran_name());
                row.createCell(4).setCellValue(dto.getRegion());
                row.createCell(5).setCellValue(convertStatusToString(dto.getApprove_status()));
                if (dto.getSupply_money() != null) row.createCell(6).setCellValue(dto.getSupply_money());
            }
            workbook.write(outputStream);
            outputStream.flush();
        }
    }

    // 관리자 - 정산 신청 관리
    public void downloadAdjustListAsExcel(PageRequestDTO pageRequestDTO, OutputStream outputStream) throws IOException {
        List<KcInfoDTO> list = kcRepository.findAllAdjustForExcel(pageRequestDTO);
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Adjust Request List");
            Row header = sheet.createRow(0);
            String[] headers = {"No.", "바우처 기간", "공급업체명", "외식업체명", "지역", "상태", "정산 예정금액"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);

            for (int i = 0; i < list.size(); i++) {
                KcInfoDTO dto = list.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(dto.getRequest_num());
                row.createCell(1).setCellValue(dto.getApp_period());
                row.createCell(2).setCellValue(dto.getCompany_name());
                row.createCell(3).setCellValue(dto.getRestauran_name());
                row.createCell(4).setCellValue(dto.getRegion());
                row.createCell(5).setCellValue(convertStatusToString(dto.getApprove_status()));
                if (dto.getAdjust_money() != null) row.createCell(6).setCellValue(dto.getAdjust_money());
            }
            workbook.write(outputStream);
            outputStream.flush();
        }
    }

    // 바우처 신청
    public void downloadMyVoucherListAsExcel(Long memberNum, OutputStream outputStream) throws IOException {
        List<KcInfoDTO> list = kcRepository.findAllMyVoucherForExcel(memberNum);
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("My Voucher List");
            Row header = sheet.createRow(0);
            String[] headers = {"No.", "바우처 기간", "외식업체명", "상태", "지원 금액"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);

            for (int i = 0; i < list.size(); i++) {
                KcInfoDTO dto = list.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(dto.getRequest_num());
                row.createCell(1).setCellValue(dto.getApp_period());
                row.createCell(2).setCellValue(dto.getCompany_name());
                row.createCell(3).setCellValue(convertStatusToString(dto.getApprove_status()));
                if (dto.getSupply_money() != null) row.createCell(4).setCellValue(dto.getSupply_money());
            }
            workbook.write(outputStream);
            outputStream.flush();
        }
    }


    // 정산 신청
    public void downloadMyAdjustListAsExcel(Long memberNum, OutputStream outputStream) throws IOException {
        List<KcInfoDTO> list = kcRepository.findAllMyAdjustForExcel(memberNum);
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("My Adjust List");
            Row header = sheet.createRow(0);
            String[] headers = {"No.", "바우처 기간", "외식업체명", "상태", "정산 예정금액"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);

            for (int i = 0; i < list.size(); i++) {
                KcInfoDTO dto = list.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(dto.getRequest_num());
                row.createCell(1).setCellValue(dto.getApp_period());
                row.createCell(2).setCellValue(dto.getCompany_name());
                row.createCell(3).setCellValue(convertStatusToString(dto.getApprove_status()));
                if (dto.getAdjust_money() != null) row.createCell(4).setCellValue(dto.getAdjust_money());
            }
            workbook.write(outputStream);
            outputStream.flush();
        }
    }

    private String convertStatusToString(String status) {
        if (status == null) return "알 수 없음";
        return switch (status) {
            case "Y" -> "승인";
            case "N" -> "반려";
            case "W" -> "검토";
            case "E" -> "정산완료";
            default -> status;
        };
    }

    public String getKimchiUseLimit() {
        return kcRepository.findKimchiUseLimit();
    }

    public VoucherStatusDTO getVoucherStatusForUser(KcBoardDTO loginUser, String quarterlyPeriod) {
        if (quarterlyPeriod == null || quarterlyPeriod.contains("undefined") || !quarterlyPeriod.contains("/")) {
            VoucherStatusDTO emptyStatus = new VoucherStatusDTO();
            emptyStatus.setKimchi_price(0L);
            return emptyStatus;
        }

        String semiAnnualPeriod = convertToSemiAnnualPeriod(quarterlyPeriod);

        // 사용자의 신청 자격 여부를 확인
        boolean isEligible = kcRepository.isSupplierEligible(semiAnnualPeriod, loginUser.getCompany_num());

        VoucherStatusDTO status = kcRepository.selectStatusByPeriod(semiAnnualPeriod);
        if (status == null) {
            status = new VoucherStatusDTO();
            status.setIndividual_limit(0L);
        }

        status.setEligible(isEligible); // DTO에 자격 여부 설정

        String priceStr = kcRepository.findKimchiPriceByPeriod(semiAnnualPeriod);
        status.setKimchi_price(priceStr != null ? Long.parseLong(priceStr) : 0L);

        List<String> associatedQuarters = getAssociatedQuarters(quarterlyPeriod);

        Long memberNum = loginUser.getMember_num();
        Long appliedAmount = kcRepository.sumAppliedAmountByUserAndPeriod(memberNum, associatedQuarters);
        Long completedAmount = kcRepository.sumCompletedAmountByUserAndPeriod(memberNum, associatedQuarters);

        status.setApplied_voucher_amount(appliedAmount);
        status.setCompleted_amount(completedAmount);

        long maxApplicable = status.getIndividual_limit() - (appliedAmount + completedAmount);
        status.setMax_applicable_amount(Math.max(0, maxApplicable));

        return status;
    }

    private String convertToSemiAnnualPeriod(String quarterlyPeriod) {
        String[] parts = quarterlyPeriod.split("/");
        String year = parts[0];
        int quarter;
        try {
            quarter = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("잘못된 형식의 기간 값입니다: " + quarterlyPeriod);
        }

        switch (quarter) {
            case 1:
            case 2:
            case 5:
                return year + "/5";
            case 3:
            case 4:
            case 6:
                return year + "/6";
            default:
                throw new IllegalArgumentException("잘못된 분기 값입니다: " + quarterlyPeriod);
        }
    }

    private List<String> getAssociatedQuarters(String quarterlyPeriod) {
        if (quarterlyPeriod == null || !quarterlyPeriod.contains("/")) return List.of();
        String[] parts = quarterlyPeriod.split("/");
        String year = parts[0];
        int value;
        try {
            value = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return List.of();
        }

        switch (value) {
            case 1:
            case 2:
            case 5:
                return Arrays.asList(year + "/1", year + "/2");
            case 3:
            case 4:
            case 6:
                return Arrays.asList(year + "/3", year + "/4");
            default:
                return List.of();
        }
    }

    public List<KcInfoDTO> findApprovedVouchersForQuarter(Long memberNum, String quarterlyPeriod, Long currentAdjustRequestNum) {
        KcBoardDTO loginUser = kcRepository.findByIdTemp(memberNum);
        if (loginUser == null) {
            return new ArrayList<>(); // 사용자를 찾을 수 없으면 빈 목록 반환
        }
        String semiAnnualPeriod = convertToSemiAnnualPeriod(quarterlyPeriod);
        boolean isEligible = kcRepository.isSupplierEligible(semiAnnualPeriod, loginUser.getCompany_num());
        if (!isEligible) {
            return new ArrayList<>(); // 자격이 없으면 빈 목록을 즉시 반환
        }
        return kcRepository.findApprovedVouchersByUserAndPeriod(memberNum, semiAnnualPeriod, quarterlyPeriod, currentAdjustRequestNum);
    }

}