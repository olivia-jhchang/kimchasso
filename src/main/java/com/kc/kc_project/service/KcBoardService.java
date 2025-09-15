package com.kc.kc_project.service;

import com.kc.kc_project.dto.KcBoardDTO;
import com.kc.kc_project.dto.NoticeDTO;
import com.kc.kc_project.dto.PageRequestDTO;
import com.kc.kc_project.repository.KcRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class KcBoardService {
    Logger log = LoggerFactory.getLogger(KcBoardService.class);
    private final KcRepository kcRepository;

    public void save(KcBoardDTO kcBoardDTO){
        kcRepository.save(kcBoardDTO);
    }

    public boolean distinctComNm(KcBoardDTO kcBoardDTO){
        return kcRepository.distinctComNm(kcBoardDTO);
    }

    public List<KcBoardDTO> findAll(){
        return kcRepository.findAll();
    }

    public List<KcBoardDTO> findPage(int page, int size){
        int offset = (page - 1) * size;
        return kcRepository.findPage(offset, size);
    }

    public List<KcBoardDTO> search(PageRequestDTO req) {
        return kcRepository.search(req);
    }

    public int countSearch(PageRequestDTO req) {
        return kcRepository.countSearch(req);
    }

    public int getTotalCount(){
        return kcRepository.countAll();
    }

    public KcBoardDTO findById(Long member_num) {
        return kcRepository.findById(member_num);
    }

    public KcBoardDTO findByIdTemp(Long member_num) {
        return kcRepository.findByIdTemp(member_num);
    }

    public void update(KcBoardDTO kcBoardDTO) {
        kcRepository.update(kcBoardDTO);
    }

    public void updateTemp(KcBoardDTO kcBoardDTO) {
        kcRepository.updateTemp(kcBoardDTO);
    }

    public void delete(Long member_num){
        kcRepository.delete(member_num);
    }

    public List<KcBoardDTO> searchSuppliers(PageRequestDTO req) {
        return kcRepository.searchSuppliers(req);
    }

    public int countSuppliers(PageRequestDTO req) {
        return kcRepository.countSuppliers(req);
    }

    public KcBoardDTO findSupplyById(Long member_num) {
        KcBoardDTO supply = kcRepository.findById(member_num);
        if (supply != null && supply.getCompany_num() != null) {
            // company_num으로 temp 테이블의 최초 등록일 조회
            String initialDate = kcRepository.findTempRegistDateByCompanyNum(supply.getCompany_num());
            supply.setInitial_regist_date(initialDate);
        }
        return supply;
    }

    public boolean isCompanyNumDuplicate(String companyNum) {
        return kcRepository.checkDuplicateCompanyNum(companyNum);
    }

    public void updateSupply(KcBoardDTO kcBoardDTO) {
        kcRepository.updateSupply(kcBoardDTO);
    }

    public Map<String, Integer> previewSuppliersFromExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Map.of("newCount", 0, "duplicateCount", 0);
        }

        try {
            List<KcBoardDTO> suppliers = parseExcelFile(file); // 헬퍼 메소드는 그대로 사용
            if (suppliers.isEmpty()) {
                return Map.of("newCount", 0, "duplicateCount", 0);
            }

            // 엑셀 파일에서 사업자번호 목록 추출
            List<String> companyNumsInFile = suppliers.stream()
                    .map(KcBoardDTO::getCompany_num)
                    .filter(num -> num != null && !num.isEmpty())
                    .collect(Collectors.toList());

            if (companyNumsInFile.isEmpty()) {
                return Map.of("newCount", 0, "duplicateCount", 0);
            }

            // DB에서 이미 존재하는 사업자 번호 목록을 한 번에 조회
            List<String> existingCompanyNums = kcRepository.findExistingCompanyNums(companyNumsInFile);
            Set<String> existingNumSet = new HashSet<>(existingCompanyNums);

            int newCount = 0;
            int duplicateCount = 0;
            for (String companyNum : companyNumsInFile) {
                if (existingNumSet.contains(companyNum)) {
                    duplicateCount++;
                } else {
                    newCount++;
                }
            }
            return Map.of("newCount", newCount, "duplicateCount", duplicateCount);

        } catch (Exception e) {
            log.error("엑셀 미리보기 처리 중 오류 발생: {}", e.getMessage(), e);
            throw new RuntimeException("파일 미리보기 처리 중 오류가 발생했습니다: " + e.getMessage(), e);
        }
    }


    @Transactional
    public int registerSuppliersFromExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("파일이 비어있습니다.");
        }

        try {
            List<KcBoardDTO> suppliers = parseExcelFile(file);
            if (suppliers.isEmpty()) {
                return 0;
            }

            List<String> companyNumsInFile = suppliers.stream()
                    .map(KcBoardDTO::getCompany_num)
                    .filter(num -> num != null && !num.isEmpty())
                    .collect(Collectors.toList());

            if (companyNumsInFile.isEmpty()) {
                return 0;
            }

            List<String> existingCompanyNums = kcRepository.findExistingCompanyNums(companyNumsInFile);
            Set<String> existingNumSet = new HashSet<>(existingCompanyNums);

            int registeredCount = 0;
            for (KcBoardDTO supplier : suppliers) {
                // DB에 없는 공급업체만 등록
                if (supplier.getCompany_num() != null && !existingNumSet.contains(supplier.getCompany_num())) {
                    kcRepository.createNewSupply(supplier);
                    // 중복을 피하기 위해 방금 등록한 번호를 Set에 추가
                    existingNumSet.add(supplier.getCompany_num());
                    registeredCount++;
                }
            }

            log.info("{}개의 신규 공급업체가 성공적으로 DB에 등록되었습니다.", registeredCount);
            return registeredCount;

        } catch (Exception e) {
            log.error("파일 처리 중 심각한 오류 발생: {}", e.getMessage(), e);
            throw new RuntimeException("파일 처리 중 오류가 발생했습니다: " + e.getMessage(), e);
        }
    }

    public void createNewSupply(KcBoardDTO dto) {
        dto.setApprove_YN("Y");
        kcRepository.createNewSupply(dto);
    }

    private List<KcBoardDTO> parseExcelFile(MultipartFile file) throws Exception {
        List<KcBoardDTO> list = new ArrayList<>();
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 0; i <= sheet.getLastRowNum(); i++) { // 헤더(첫 줄)는 건너뛰기 위해 i=1부터 시작
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String companyName = getStringCellValue(row.getCell(0));
                String companyNum = getStringCellValue(row.getCell(1));

                // 필수 값이 없으면 해당 행은 건너뜀
                if (companyName.isEmpty() || companyNum.isEmpty()) continue;

                KcBoardDTO dto = new KcBoardDTO();
                dto.setCompany_name(companyName);
                dto.setCompany_num(companyNum);
                dto.setCeo_name(getStringCellValue(row.getCell(2)));
                dto.setPhone_num(getStringCellValue(row.getCell(3)));
                dto.setRegion(getStringCellValue(row.getCell(4)));
                list.add(dto);
            }
        }
        return list;
    }

    private List<KcBoardDTO> parseCsvFile(MultipartFile file) throws Exception {
        List<KcBoardDTO> list = new ArrayList<>();
        // CSV 파일은 UTF-8 형식이라고 가정 (만약 EUC-KR 이면 StandardCharsets.UTF_8 -> "EUC-KR" 로 변경)
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (lineNum == 1) continue; // 헤더(첫 줄) 건너뛰기

                String[] columns = line.split(",");
                if (columns.length < 2) continue; // 최소 2개 열이 없으면 건너뜀

                String companyName = columns[0].trim();
                String companyNum = columns[1].trim();

                // 필수 값이 없으면 해당 행은 건너뜀
                if (companyName.isEmpty() || companyNum.isEmpty()) continue;

                KcBoardDTO dto = new KcBoardDTO();
                dto.setCompany_name(companyName);
                dto.setCompany_num(companyNum);
                if (columns.length > 2) dto.setCeo_name(columns[2].trim());
                if (columns.length > 3) dto.setPhone_num(columns[3].trim());
                if (columns.length > 4) dto.setRegion(columns[4].trim());
                list.add(dto);
            }
        }
        return list;
    }

    // 셀 값을 안전하게 문자열로 변환하는 헬퍼 메소드
    private String getStringCellValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue().trim();
            case NUMERIC: return String.valueOf((long) cell.getNumericCellValue()).trim();
            default: return "";
        }
    }

    //관리자페이지에서 바우처 현황 업데이트할때 사용자 입금일자와 지원금액을 최종정산하는부분
    public void updateMemberCompletion(KcBoardDTO dto) {
        kcRepository.updateMemberCompletion(dto);
    }

    //공급업체 엑셀다운
    public void downloadSuppliersAsExcel(PageRequestDTO pageRequestDTO, OutputStream outputStream) throws IOException {
        List<KcBoardDTO> list = kcRepository.findAllSuppliersForExcel(pageRequestDTO);
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Supplier List");
            Row header = sheet.createRow(0);
            String[] headers = {"No.", "공급업체명", "사업자등록번호", "대표 연락처", "지역", "상태", "가입날짜"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);

            for (int i = 0; i < list.size(); i++) {
                KcBoardDTO dto = list.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(dto.getMember_num());
                row.createCell(1).setCellValue(dto.getCompany_name());
                row.createCell(2).setCellValue(dto.getCompany_num());
                row.createCell(3).setCellValue(dto.getPhone_num());
                row.createCell(4).setCellValue(dto.getRegion());
                row.createCell(5).setCellValue(dto.getApprove_YN());
                row.createCell(6).setCellValue(dto.getRegist_date());
            }
            workbook.write(outputStream);
            outputStream.flush();
        }
    }

    public List<String> getAllRegions() {
        return kcRepository.findAllRegions();
    }

    public List<String> getCompanyNumsFromExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            // 기존의 엑셀 파싱 로직을 재활용하여 DTO 리스트를 가져옵니다.
            List<KcBoardDTO> suppliers = parseExcelFile(file);
            // DTO 리스트에서 company_num만 추출하여 새로운 리스트를 만듭니다.
            return suppliers.stream()
                    .map(KcBoardDTO::getCompany_num)
                    .filter(num -> num != null && !num.isEmpty())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("엑셀에서 사업자번호 추출 중 오류 발생: {}", e.getMessage(), e);
            // 에러 발생 시 빈 리스트를 반환합니다.
            return new ArrayList<>();
        }
    }
}
