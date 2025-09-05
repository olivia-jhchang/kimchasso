package com.kc.kc_project.service;

import com.kc.kc_project.dto.*;
import com.kc.kc_project.repository.KcRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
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
        kcRepository.saveVoucherAdjust(kcInfoSaveDTO, supportDocs, supplyDocs);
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

    @Transactional
    public void processAdjustmentCompletion(KcInfoDTO dto) {

        // 유효성 검사를 위한 데이터 조회

        // 이 정산 요청(adjust_request)의 원본 정보를 가져옵니다. (정산 예정금액, 기간 등)
        KcInfoDTO originalRequest = kcRepository.findByIdVoucherAdjust(dto.getRequest_num());

        // 이 요청이 속한 분기(quarter)의 현황 정보를 가져옵니다. (총 지원예산, 개별 상한액 등)
        VoucherStatusDTO quarterlyStatus = kcRepository.selectStatusByPeriod(originalRequest.getApp_period());

        // 이 분기에 이미 정산 완료된 금액의 총합을 계산합니다.
        Long currentCompletedAmount = kcRepository.sumCompletedAmountByPeriod(originalRequest.getApp_period());

        // 유효성 검사 (3가지 규칙)

        // 규칙 1. 새로 입력한 정산금액이 '정산 예정금액'을 초과할 수 없습니다.
        if (dto.getComplete_adjust() > originalRequest.getAdjust_money()) {
            throw new IllegalArgumentException("입력한 정산금액이 정산 예정금액을 초과할 수 없습니다.");
        }

        // 규칙 2. 새로 입력한 정산금액이 설정된 '개별 지원 상한액'을 초과할 수 없습니다.
        if (quarterlyStatus != null && dto.getComplete_adjust() > quarterlyStatus.getIndividual_limit()) {
            throw new IllegalArgumentException("입력한 정산금액이 개별 지원 상한액을 초과할 수 없습니다.");
        }

        // 규칙 3. (기존 정산 완료 총액 + 신규 정산금액)이 '총 지원예산'을 초과할 수 없습니다.
        if (quarterlyStatus != null && (currentCompletedAmount + dto.getComplete_adjust()) > quarterlyStatus.getTotal_budget()) {
            throw new IllegalArgumentException("이번 정산으로 인해 분기별 총 지원예산을 초과하게 됩니다.");
        }

        //유효성 검사 통과 시, DB 업데이트

        //kc_member_temp 테이블에 최종 정산 정보 업데이트
        KcBoardDTO boardDto = new KcBoardDTO();
        boardDto.setMember_num(dto.getMember_num());
        boardDto.setComplete_adjust(Long.valueOf(dto.getComplete_adjust()));
        
        // 개별요청
        // adjust_request 테이블에 이 건의 최종 정산액과 입금일을 기록합니다.
        kcRepository.updateAdjustCompletion(dto);

//        // 상태변경 (개별요청에 로직통합)
//        // adjust_request 테이블의 상태를 'E'(정산완료)로 변경합니다.
//        kcRepository.updateAdjustStatusOnly(dto.getRequest_num(), "E");

        // 회원정보 총액
        // 이 회원의 모든 '정산완료' 건들의 금액을 다시 계산해서
        // kc_member_temp 테이블에 최종 총액으로 업데이트합니다.
        kcRepository.updateTotalCompletedAmount(dto.getMember_num());
    }

    //바우처 현황 엑셀등록
    public Map<String, Object> previewAdjustExcel(MultipartFile file) {
        //엑셀 파일을 읽어서 rowCount, totalScheduledAmount, totalCompletedAmount를 계산
        Map<String, Object> result = new HashMap<>();
        int rowCount = 0;
        long totalScheduledAmount = 0;
        long totalCompletedAmount = 0;

        try (InputStream is = file.getInputStream(); Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                // 최종 저장 로직과 동일한 유효성 검사를 수행합니다.
                String supplierCompanyNum = formatter.formatCellValue(row.getCell(0)).trim();
                if (supplierCompanyNum.isEmpty()) continue;

                // DB에서 해당 사업자번호로 member_num을 조회합니다.
                Long memberNum = kcRepository.findMemberNumByCompanyNum(supplierCompanyNum);

                // 만약 member_num이 없다면(DB에 존재하지 않는 공급업체), 이 행은 건너뜁니다.
                if (memberNum == null) {
                    continue;
                }

                // 유효한 행만 카운트하고 금액을 합산합니다.
                rowCount++;
                try {
                    totalScheduledAmount += Long.parseLong(formatter.formatCellValue(row.getCell(4)));
                } catch (NumberFormatException e) { /* 숫자가 아니면 0 */ }
                try {
                    totalCompletedAmount += Long.parseLong(formatter.formatCellValue(row.getCell(5)));
                } catch (NumberFormatException e) { /* 숫자가 아니면 0 */ }
            }
        } catch (Exception e) {
            throw new RuntimeException("엑셀 분석 중 오류 발생", e);
        }

        result.put("rowCount", rowCount);
        result.put("totalScheduledAmount", totalScheduledAmount);
        result.put("totalCompletedAmount", totalCompletedAmount);

        return result;
    }

    public int saveAdjustExcel(MultipartFile file, String appPeriod) throws Exception {
        try (InputStream is = file.getInputStream(); Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            int count = 0;

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String supplierCompanyNum = formatter.formatCellValue(row.getCell(0)).trim(); // A열
                if (supplierCompanyNum.isEmpty()) continue;

                Long memberNum = kcRepository.findMemberNumByCompanyNum(supplierCompanyNum);
                if (memberNum == null) continue;

                KcInfoDTO dto = new KcInfoDTO();
                dto.setMember_num(memberNum);
                dto.setApp_period(appPeriod);
                dto.setCompany_name(formatter.formatCellValue(row.getCell(1)).trim());      // B열
                dto.setCompany_num(formatter.formatCellValue(row.getCell(2)).trim());       // C열

                String ceoName = formatter.formatCellValue(row.getCell(3)).trim();          // D열
                if (!ceoName.isEmpty()) {
                    kcRepository.updateCeoName(supplierCompanyNum, ceoName);
                }

                try {
                    Long adjustMoney = Long.parseLong(formatter.formatCellValue(row.getCell(4)));    // E열
                    Long completeAdjust = Long.parseLong(formatter.formatCellValue(row.getCell(5))); // F열
                    dto.setAdjust_money(adjustMoney);
                    dto.setComplete_adjust(completeAdjust);
                    dto.setApprove_status((completeAdjust > 0) ? "E" : "Y");
                } catch (NumberFormatException e) {
                    dto.setAdjust_money(0L);
                    dto.setComplete_adjust(0L);
                    dto.setApprove_status("Y");
                }

                kcRepository.insertAdjustFromExcel(dto);
                count++;
            }
            return count;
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
}