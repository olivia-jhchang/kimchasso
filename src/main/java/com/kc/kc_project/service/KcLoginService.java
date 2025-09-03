package com.kc.kc_project.service;

import com.kc.kc_project.dto.KcBoardDTO;
import com.kc.kc_project.repository.KcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KcLoginService {
    private final KcRepository kcRepository;

    public KcBoardDTO loginCheck(KcBoardDTO kcBoardDTO){
        return kcRepository.loginCheck(kcBoardDTO);
    }

    public boolean register(KcBoardDTO dto) {
        if (kcRepository.distinctComNmPhonN_temp(dto)) {
            return false; // 중복회원
        }
        kcRepository.register(dto);
        return true;
    }

//    public boolean checkCompanyExists(KcBoardDTO dto) {
//        return kcRepository.checkCompany(dto); // kc_member 화이트리스트 확인
//    }

    public KcBoardDTO findCompanyForRegistration(KcBoardDTO dto) {
        return kcRepository.findCompanyForRegistration(dto);
    }

    public boolean isAlreadyRegistered(KcBoardDTO dto) {
        return kcRepository.distinctComNmPhonN_temp(dto); // kc_member_temp 중복 여부 확인
    }

}
