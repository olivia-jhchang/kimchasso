package com.kc.kc_project.repository;

import com.kc.kc_project.dto.*;
import lombok.RequiredArgsConstructor;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class KcRepository {
    private final SqlSessionTemplate sql;

    //게시판 관련
    public void save(KcBoardDTO kcBoardDTO){
        sql.insert("KcBoard.save", kcBoardDTO);
    }

    public List<KcBoardDTO> findAll(){
        System.out.println("findAll");
        return sql.selectList("KcBoard.findAll");
    }

    public List<KcBoardDTO> findPage(int offset, int size){
        Map<String,Object> params = new HashMap<>();
        params.put("offset", offset);
        params.put("size", size);
        return sql.selectList("KcBoard.findPage",params);
    }

    public int countAll(){
        return sql.selectOne("KcBoard.countAll");
    }

    public KcBoardDTO findById(Long member_num){
        return sql.selectOne("KcBoard.findById", member_num);
    }

    public KcBoardDTO findByIdTemp(Long member_num){
        return sql.selectOne("KcBoard.findById_temp", member_num);
    }

    public void update(KcBoardDTO kcBoardDTO){
        sql.update("KcBoard.update", kcBoardDTO);
    }

    public void updateTemp(KcBoardDTO kcBoardDTO){
        sql.update("KcBoard.update_temp", kcBoardDTO);
    }

    public void delete(Long member_num){
        sql.delete("KcBoard.delete", member_num);
    }

    public List<KcInfoDTO> searchVoucherList(PageRequestDTO dto) {
        return sql.selectList("KcVoucher.searchVoucherList", dto);
    }

    public int countSearchVoucherList(PageRequestDTO dto) {
        return sql.selectOne("KcVoucher.countSearchVoucherList", dto);
    }

    //로그인 관련
    public KcBoardDTO loginCheck(KcBoardDTO kcBoardDTO){
        return sql.selectOne("KcLogin.loginCheck", kcBoardDTO);
    }

    public void register(KcBoardDTO dto) {
        sql.insert("KcLogin.register", dto);
    }

    //기주입된 사업체와 일치하는 값이 있는지 체크합니다.
    public boolean distinctComNm(KcBoardDTO kcBoardDTO){
        Integer count = sql.selectOne("KcBoard.distinctComNm", kcBoardDTO);
        return count != null && count > 0;
    }

    //중복회원 방지 _temp 테이블에 접근합니다.
    public boolean distinctComNmPhonN_temp(KcBoardDTO dto) {
        Integer count = sql.selectOne("KcLogin.distinctComNmPhonN_temp", dto);
        return count != null && count > 0;
    }

    //사업자등록번호와 회사명 두정보를 가지고 기주입된 사업체를 확인합니다.
    public boolean checkCompany(KcBoardDTO dto) {
        Integer count = sql.selectOne("KcLogin.existsCompany", dto);
        return count != null && count > 0;
    }

    //가입 확인로직 수행시 kc_member 테이블에서 승인상태를 확인
    public KcBoardDTO findCompanyForRegistration(KcBoardDTO dto) {
        return sql.selectOne("KcLogin.findCompanyForRegistration", dto);
    }

    public List<KcBoardDTO> search(PageRequestDTO req) {
        return sql.selectList("KcBoard.search", req);
    }

    public int countSearch(PageRequestDTO req) {
        return sql.selectOne("KcBoard.countSearch", req);
    }

    //바우처 신청
    public void saveVoucher(KcInfoSaveDTO kcInfoDTO, byte[] supportDocs) {
        Map<String, Object> param = new HashMap<>();
        param.put("support_docs", supportDocs);
        param.put("member_num", kcInfoDTO.getMember_num());
        param.put("company_num", kcInfoDTO.getCompany_num());
        param.put("company_name", kcInfoDTO.getCompany_name());
        param.put("app_period", kcInfoDTO.getApp_period());
        param.put("originalFilename", kcInfoDTO.getOriginalFilename());
        sql.insert("KcVoucher.save", param);
    }

    public KcInfoDTO findByIdVoucher(Long request_num){
        return sql.selectOne("KcVoucher.findById", request_num);
    }

    public void updateVoucher(KcInfoSaveDTO kcInfoDTO, byte[] supportDocs, boolean deleteSupportDocs) {
        Map<String, Object> param = new HashMap<>();
        param.put("request_num", kcInfoDTO.getRequest_num());
        param.put("company_num", kcInfoDTO.getCompany_num());
        param.put("company_name", kcInfoDTO.getCompany_name());
        param.put("app_period", kcInfoDTO.getApp_period());
        param.put("originalFilename", kcInfoDTO.getOriginalFilename());
        if (supportDocs != null) {
            param.put("support_docs", supportDocs);
        }
        param.put("deleteSupportDocs", deleteSupportDocs);
        sql.update("KcVoucher.update", param);
    }

    public void deleteVoucher(Long request_num){
        sql.delete("KcVoucher.delete", request_num);
    }

    public int countAllVoucher(){
        return sql.selectOne("KcVoucher.countAllVoucher");
    }

    public List<KcInfoDTO> findPageVoucher(int offset, int size){
        Map<String,Object> params = new HashMap<>();
        params.put("offset", offset);
        params.put("size", size);
        return sql.selectList("KcVoucher.findPage",params);
    }

    //정산
    public void saveVoucherAdjust(KcInfoSaveDTO kcInfoDTO, byte[] supportDocs, byte[] supplyDocs, String region) {
        Map<String, Object> param = new HashMap<>();
        param.put("support_docs", supportDocs);
        param.put("supply_docs", supplyDocs);
        param.put("member_num", kcInfoDTO.getMember_num());
        param.put("company_num", kcInfoDTO.getCompany_num());
        param.put("company_name", kcInfoDTO.getCompany_name());
        param.put("app_period", kcInfoDTO.getApp_period());
        param.put("originalFilename", kcInfoDTO.getOriginalFilename());
        param.put("supplyOriginalFilename", kcInfoDTO.getSupplyOriginalFilename());
        param.put("adjust_money", kcInfoDTO.getAdjust_money());
        param.put("region", region);
        sql.insert("KcVoucher.saveAdjust", param);
    }

    public String findRegionByVoucherInfo(KcInfoSaveDTO dto) {
        return sql.selectOne("KcVoucher.findRegionByVoucherInfo", dto);
    }

    public KcInfoDTO findByIdVoucherAdjust(Long request_num){
        return sql.selectOne("KcVoucher.findByIdAdjust", request_num);
    }

    public void updateVoucherAdjust(KcInfoSaveDTO kcInfoDTO, byte[] supportDocs, byte[] supplyDocs, boolean deleteSupportDocs, boolean deleteSupplyDocs) {
        Map<String, Object> param = new HashMap<>();
        param.put("request_num", kcInfoDTO.getRequest_num());
        param.put("company_num", kcInfoDTO.getCompany_num());
        param.put("company_name", kcInfoDTO.getCompany_name());
        param.put("app_period", kcInfoDTO.getApp_period());
        param.put("adjust_money", kcInfoDTO.getAdjust_money());
        if (supportDocs != null) {
            param.put("support_docs", supportDocs);
            param.put("originalFilename", kcInfoDTO.getOriginalFilename());
        }
        if (supplyDocs != null) {
            param.put("supply_docs", supplyDocs);
            param.put("supplyOriginalFilename", kcInfoDTO.getSupplyOriginalFilename());
        }

        param.put("deleteSupportDocs", deleteSupportDocs);
        param.put("deleteSupplyDocs", deleteSupplyDocs);

        sql.update("KcVoucher.updateAdjust", param);
    }

    public void deleteVoucherAdjust(Long request_num){
        sql.delete("KcVoucher.deleteAdjust", request_num);
    }

    public int countAllVoucherAdjust(){
        return sql.selectOne("KcVoucher.countAllVoucherAdjust");
    }

    public List<KcInfoDTO> findPageVoucherAdjust(int offset, int size){
        Map<String,Object> params = new HashMap<>();
        params.put("offset", offset);
        params.put("size", size);
        return sql.selectList("KcVoucher.findPageAdjust", params);
    }

    public KcInfoDTO findSupportDocsById(Long requestNum) {
        return sql.selectOne("KcVoucher.findSupportDocsById", requestNum);
    }

    public KcInfoDTO findSupportDocsByIdAdjust(Long requestNum) {
        return sql.selectOne("KcVoucher.findSupportDocsByIdAdjust", requestNum);
    }

    public void updateVoucherStatus(KcInfoDTO dto) {
        sql.update("KcVoucher.updateStatus", dto);
    }

    public List<KcInfoDTO> searchAdjustList(PageRequestDTO dto) {
        return sql.selectList("KcVoucher.searchAdjustList", dto);
    }

    public int countSearchAdjustList(PageRequestDTO dto) {
        return sql.selectOne("KcVoucher.countSearchAdjustList", dto);
    }

    public void updateAdjustStatus(KcInfoDTO dto) {
        sql.update("KcVoucher.updateAdjustStatus", dto);
    }

    public List<KcBoardDTO> searchSuppliers(PageRequestDTO dto) {
        return sql.selectList("KcBoard.searchSuppliers", dto);
    }

    public int countSuppliers(PageRequestDTO dto) {
        return sql.selectOne("KcBoard.countSuppliers", dto);
    }

    // company_num으로 kc_member_temp의 등록일 조회
    public String findTempRegistDateByCompanyNum(String company_num) {
        return sql.selectOne("KcBoard.findTempRegistDateByCompanyNum", company_num);
    }

    // 공급업체 정보 수정
    public void updateSupply(KcBoardDTO dto) {
        sql.update("KcBoard.updateSupply", dto);
    }

    public void createNewSupply(KcBoardDTO dto) {
        sql.insert("KcBoard.createNewSupply", dto);
    }

    //여기부터 고객안내기능
    public List<NoticeDTO> findNoticeList(PageRequestDTO dto, String boardType) {
        Map<String, Object> params = new HashMap<>();
        params.put("size", dto.getSize());
        params.put("offset", dto.getOffset());
        params.put("boardType", boardType);
        return sql.selectList("Notice.selectNoticeList", params);
    }

    public int countAllNotices(String boardType) {
        return sql.selectOne("Notice.countAllNotices", boardType);
    }

    public NoticeDTO findNoticeById(long board_num) {
        return sql.selectOne("Notice.selectNoticeDetail", board_num);
    }
    public List<NoticeFileDTO> findFilesByBoardNum(long board_num) {
        return sql.selectList("Notice.selectNoticeFiles", board_num);
    }
    public void increaseHitCount(long board_num) {
        sql.update("Notice.updateHitCount", board_num);
    }

    public NoticeFileDTO findFileById(long fileNum) {
        return sql.selectOne("Notice.selectFileById", fileNum);
    }

    public void deleteNoticeById(long board_num) {
        sql.delete("Notice.deleteNoticeById", board_num);
    }

    public void updateNotice(NoticeDTO noticeDto) {
        sql.update("Notice.updateNotice", noticeDto);
    }

    public void deleteFilesByBoardNum(long board_num) {
        sql.delete("Notice.deleteFilesByBoardNum", board_num);
    }

    public void deleteFilesByIds(List<Long> fileIds) {
        sql.delete("Notice.deleteFilesByIds", fileIds);
    }

    public void insertFile(NoticeFileDTO fileDto) {
        sql.insert("Notice.insertFile", fileDto);
    }

    public void insertNotice(NoticeDTO noticeDto) {
        sql.insert("Notice.insertNotice", noticeDto);
    }

    //여기서부터 바우처 분기별 정산금액 설정
    public void insertStatus(VoucherStatusDTO dto) {
        sql.insert("VoucherStatus.insertStatus", dto);
    }

    public List<VoucherStatusDTO> selectAllStatus() {
        return sql.selectList("VoucherStatus.selectAllStatus");
    }

    public VoucherStatusDTO selectStatusByPeriod(String appPeriod) {
        return sql.selectOne("VoucherStatus.selectStatusByPeriod", appPeriod);
    }

    public Long sumScheduledAmountByPeriod(String appPeriod) {
        return sql.selectOne("VoucherStatus.sumScheduledAmountByPeriod", appPeriod);
    }

    public void updateStatus(VoucherStatusDTO dto) {
        sql.update("VoucherStatus.updateStatus", dto);
    }

    public int countAdjustListForStatusPage(PageRequestDTO dto) {
        return sql.selectOne("KcVoucher.countAdjustListForStatusPage", dto);
    }

    public List<KcInfoDTO> findAdjustListForStatusPage(PageRequestDTO dto) {
        return sql.selectList("KcVoucher.findAdjustListForStatusPage", dto);
    }

    //관리자페이지 - 바우처현황 회원의 입금일자와 지원금 설정
    public void updateMemberCompletion(KcBoardDTO dto) {
        sql.update("KcBoard.updateMemberCompletion", dto);
    }

    public Long sumCompletedAmountByPeriod(String appPeriod) {
        return sql.selectOne("KcVoucher.sumCompletedAmountByPeriod", appPeriod);
    }

    public void updateTotalCompletedAmount(Long memberNum) {
        sql.update("KcBoard.updateTotalCompletedAmount", memberNum);
    }

    public void updateAdjustCompletion(KcInfoDTO dto) {
        sql.update("KcVoucher.updateAdjustCompletion", dto);
    }

    //바우처 현황 엑셀등록
    public Long findMemberNumByCompanyNum(String companyNum) {
        return sql.selectOne("KcBoard.findMemberNumByCompanyNum", companyNum);
    }
    public void updateCeoName(String companyNum, String ceoName) {
        Map<String, Object> params = new HashMap<>();
        params.put("company_num", companyNum);
        params.put("ceo_name", ceoName);
        sql.update("KcBoard.updateCeoName", params);
    }
    public void insertAdjustFromExcel(KcInfoDTO dto) {
        sql.insert("KcVoucher.insertAdjustFromExcel", dto);
    }

    //엑셀 다운
    public List<KcInfoDTO> findAllAdjustForStatusPageForExcel(PageRequestDTO dto) {
        return sql.selectList("KcVoucher.findAdjustListForStatusPageForExcel", dto);
    }
    public List<KcInfoDTO> findAllVoucherForExcel(PageRequestDTO dto) {
        return sql.selectList("KcVoucher.searchVoucherListForExcel", dto);
    }
    public List<KcInfoDTO> findAllAdjustForExcel(PageRequestDTO dto) {
        return sql.selectList("KcVoucher.searchAdjustListForExcel", dto);
    }
    public List<KcBoardDTO> findAllSuppliersForExcel(PageRequestDTO dto) {
        return sql.selectList("KcBoard.searchSuppliersForExcel", dto);
    }
    public List<KcInfoDTO> findAllMyVoucherForExcel(Long memberNum) {
        return sql.selectList("KcVoucher.findAllMyVoucherForExcel", memberNum);
    }
    public List<KcInfoDTO> findAllMyAdjustForExcel(Long memberNum) {
        return sql.selectList("KcVoucher.findAllMyAdjustForExcel", memberNum);
    }

    //바우쳐 승인 유효성 check
    public Long sumAppliedAmountByUserAndPeriod(Long memberNum, String period) {
        Map<String, Object> params = new HashMap<>();
        params.put("memberNum", memberNum);
        params.put("appPeriod", period);
        Long result = sql.selectOne("KcVoucher.sumAppliedAmountByUserAndPeriod", params);
        return result != null ? result : 0L;
    }

    public Long sumCompletedAmountByUserAndPeriod(Long memberNum, String period) {
        Map<String, Object> params = new HashMap<>();
        params.put("memberNum", memberNum);
        params.put("appPeriod", period);
        Long result = sql.selectOne("KcVoucher.sumCompletedAmountByUserAndPeriod", params);
        return result != null ? result : 0L;
    }

    public Long sumAllCompletedAmountForMember(Long memberNum) {
        Long result = sql.selectOne("KcVoucher.sumAllCompletedAmountForMember", memberNum);
        return result != null ? result : 0L;
    }

    public void updateMemberTempTotalAmount(Long memberNum, Long totalAmount) {
        Map<String, Object> params = new HashMap<>();
        params.put("memberNum", memberNum);
        params.put("totalAmount", totalAmount);
        sql.update("KcBoard.updateMemberTempTotalAmount", params);
    }

    public List<KcInfoDTO> findApprovedVouchersByUserAndPeriod(Long memberNum, String appPeriod) {
        Map<String, Object> params = new HashMap<>();
        params.put("memberNum", memberNum);
        params.put("appPeriod", appPeriod);
        return sql.selectList("KcVoucher.findApprovedVouchersByUserAndPeriod", params);
    }

    public boolean isVoucherApproved(KcInfoSaveDTO dto) {
        Integer count = sql.selectOne("KcVoucher.countApprovedVoucher", dto);
        return count != null && count > 0;
    }

    public List<String> findAllRegions() {
        return sql.selectList("KcBoard.findAllRegions");
    }
}