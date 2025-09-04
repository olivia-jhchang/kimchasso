package com.kc.kc_project.service;

import com.kc.kc_project.dto.KcBoardDTO;
import com.kc.kc_project.dto.NoticeDTO;
import com.kc.kc_project.dto.PageRequestDTO;
import com.kc.kc_project.repository.KcRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

@Service
@RequiredArgsConstructor
public class KcBoardService {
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

    public void updateSupply(KcBoardDTO kcBoardDTO) {
        kcRepository.updateSupply(kcBoardDTO);
    }

    public void createNewSupply(KcBoardDTO dto) {
        // 기본 상태를 '등록(Y)'으로 설정
        dto.setApprove_YN("Y");
        kcRepository.createNewSupply(dto);
    }

    @Transactional
    public int registerSuppliersFromExcel(MultipartFile file) throws Exception {
        InputStream inputStream = file.getInputStream();
        DataFormatter formatter = new DataFormatter();

        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            int registeredCount = 0;

            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String companyName = formatter.formatCellValue(row.getCell(0)).trim();
                String companyNum = formatter.formatCellValue(row.getCell(1)).trim();

                if (companyName.isEmpty() || companyNum.isEmpty()) {
                    continue;
                }

                KcBoardDTO supply = new KcBoardDTO();
                supply.setCompany_name(companyName);
                supply.setCompany_num(companyNum);
                supply.setCeo_name(formatter.formatCellValue(row.getCell(2)).trim());
                supply.setPhone_num(formatter.formatCellValue(row.getCell(3)).trim());
                supply.setApprove_YN("Y");

                createNewSupply(supply);
                registeredCount++;
            }
            return registeredCount;
        }
    }

    //관리자페이지에서 바우처 현황 업데이트할때 사용자 입금일자와 지원금액을 최종정산하는부분
    public void updateMemberCompletion(KcBoardDTO dto) {
        kcRepository.updateMemberCompletion(dto);
    }
}
