package com.kc.kc_project.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class KcBoardDTO {
    private Long member_num;
    private String company_num;
    private String company_name;
    private String manager_phone;
    private String email;
    private String phone_num;
    private String regist_date;
    private String approve_YN;
    private String phone_promo;
    private String email_promo;
    private String status_updatedate;
    private String ceo_name;
    private String reject_reason;
    private String region;
    private Long complete_adjust;
    private String deposit_date;

    //kc_member_temp의 최초 등록일을 담을 임시 필드
    private String initial_regist_date;
}