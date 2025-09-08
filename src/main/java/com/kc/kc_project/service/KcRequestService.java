package com.kc.kc_project.service;

import com.kc.kc_project.dto.*;
import com.kc.kc_project.repository.KcRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class KcRequestService {
    private final KcRepository kcRepository;

    public void saveVoucher(KcInfoSaveDTO kcInfoSaveDTO, byte[] supportDocs) {
        kcRepository.saveVoucher(kcInfoSaveDTO, supportDocs);
    }

    public int countAllVoucher(){
        return kcRepository.countAllVoucher();
    }

    public List<KcInfoDTO> findPageVoucher(int page, int size) {
        int offset = (page - 1) * size;
        return kcRepository.findPageVoucher(offset, size);
    }

    public KcInfoDTO findByIdVoucher(Long requestNum) {
        return kcRepository.findByIdVoucher(requestNum);
    }

    public void updateVoucher(KcInfoSaveDTO kcInfoSaveDTO, byte[] supportDocs, boolean deleteSupportDocs) {
        kcRepository.updateVoucher(kcInfoSaveDTO, supportDocs, deleteSupportDocs);
    }

    public void deleteVoucher(Long requestNum) {
        kcRepository.deleteVoucher(requestNum);
    }

    //정산
    public void saveVoucherAdjust(KcInfoSaveDTO kcInfoSaveDTO, byte[] supportDocs, byte[] supplyDocs) {
        if (!kcRepository.isVoucherApproved(kcInfoSaveDTO)) {
            throw new IllegalArgumentException("해당 분기에 승인되지 않은 외식업체입니다. 정보를 다시 확인해주세요.");
        }
        String region = kcRepository.findRegionByVoucherInfo(kcInfoSaveDTO);
        kcRepository.saveVoucherAdjust(kcInfoSaveDTO, supportDocs, supplyDocs, region);
    }

    public int countAllVoucherAdjust() {
        return kcRepository.countAllVoucherAdjust();
    }

    public List<KcInfoDTO> findPageVoucherAdjust(int page, int size) {
        int offset = (page - 1) * size;
        return kcRepository.findPageVoucherAdjust(offset, size);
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
        kcRepository.updateVoucherStatus(dto);
    }

    public List<KcInfoDTO> searchAdjustList(PageRequestDTO pageRequestDTO) {
        return kcRepository.searchAdjustList(pageRequestDTO);
    }

    public int countSearchAdjustList(PageRequestDTO pageRequestDTO) {
        return kcRepository.countSearchAdjustList(pageRequestDTO);
    }

    public void updateAdjustStatus(KcInfoDTO dto) {
        kcRepository.updateAdjustStatus(dto);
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

    public VoucherStatusDTO getVoucherStatusForUser(Long memberNum, String period) {
        VoucherStatusDTO status = kcRepository.selectStatusByPeriod(period);
        if (status == null) {
            status = new VoucherStatusDTO(); // 데이터가 없을 경우 기본 객체 생성
            status.setIndividual_limit(0L);
        }

        Long appliedAmount = kcRepository.sumAppliedAmountByUserAndPeriod(memberNum, period);
        Long completedAmount = kcRepository.sumCompletedAmountByUserAndPeriod(memberNum, period);

        status.setApplied_voucher_amount(appliedAmount);
        status.setCompleted_amount(completedAmount);

        status.setRemaining_voucher_amount(status.getIndividual_limit() - (appliedAmount + completedAmount));

        return status;
    }
}