package com.kc.kc_project.service;

import com.kc.kc_project.dto.NoticeDTO;
import com.kc.kc_project.dto.NoticeFileDTO;
import com.kc.kc_project.dto.PageRequestDTO;
import com.kc.kc_project.repository.KcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService {
    private final KcRepository noticeRepository;

    public List<NoticeDTO> findNoticeList(PageRequestDTO dto, String boardType) {
        return noticeRepository.findNoticeList(dto, boardType);
    }
    public int getTotalCount(String boardType) {
        return noticeRepository.countAllNotices(boardType);
    }

    @Transactional // 조회수 증가와 조회가 한 트랜잭션으로 묶이도록
    public NoticeDTO findNoticeDetail(long board_num) {
        // 1. 조회수 증가
        noticeRepository.increaseHitCount(board_num);

        // 2. 게시글 상세 정보 조회
        NoticeDTO notice = noticeRepository.findNoticeById(board_num);

        if (notice != null) {
            // 3. 첨부파일 목록 조회 후 DTO에 추가
            List<NoticeFileDTO> files = noticeRepository.findFilesByBoardNum(board_num);
            notice.setFiles(files);
        }

        return notice;
    }

    public NoticeFileDTO findFileById(long fileNum) {
        return noticeRepository.findFileById(fileNum);
    }

    @Transactional
    public void deleteNotice(long board_num) {
        noticeRepository.deleteFilesByBoardNum(board_num);
        noticeRepository.deleteNoticeById(board_num);
    }

    public NoticeDTO findNoticeForModify(long board_num) {
        NoticeDTO notice = noticeRepository.findNoticeById(board_num);
        if (notice != null) {
            List<NoticeFileDTO> files = noticeRepository.findFilesByBoardNum(board_num);
            notice.setFiles(files);
        }
        return notice;
    }

    @Transactional // 여러 DB 작업을 하나의 단위로 묶어 안전성 확보
    public void updateNotice(NoticeDTO noticeDto, List<Long> deleteFileIds, List<MultipartFile> newFiles) throws Exception {

        // 1. 게시글의 제목과 내용 업데이트
        noticeRepository.updateNotice(noticeDto);

        // 2. 삭제하도록 선택된 기존 파일들 제거
        if (deleteFileIds != null && !deleteFileIds.isEmpty()) {
            noticeRepository.deleteFilesByIds(deleteFileIds);
        }

        // 3. 새로 추가된 파일들이 있다면 DB에 저장
        if (newFiles != null && !newFiles.isEmpty()) {
            for (MultipartFile file : newFiles) {
                if (!file.isEmpty()) {
                    NoticeFileDTO fileDto = new NoticeFileDTO();
                    fileDto.setBoard_num(noticeDto.getBoard_num());
                    fileDto.setOriginal_filename(file.getOriginalFilename());
                    fileDto.setFile_data(file.getBytes());
                    noticeRepository.insertFile(fileDto);
                }
            }
        }
    }

    @Transactional
    public void saveNotice(NoticeDTO noticeDto, List<MultipartFile> files, String boardType) throws Exception {
        noticeDto.setBoard_type(boardType);
        noticeRepository.insertNotice(noticeDto);
        Long boardNum = noticeDto.getBoard_num();

        if (boardNum == null) {
            throw new Exception("Failed to get generated board_num.");
        }

        if (files != null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    NoticeFileDTO fileDto = new NoticeFileDTO();
                    fileDto.setBoard_num(boardNum);
                    fileDto.setOriginal_filename(file.getOriginalFilename());
                    fileDto.setFile_data(file.getBytes());
                    noticeRepository.insertFile(fileDto);
                }
            }
        }
    }
}