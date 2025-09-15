package com.kc.kc_project.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class KcInfoSaveDTO {
    private Long request_num;
    private Long member_num;
    private String company_num;
    private String company_name;
    private String app_period;
    private String originalFilename;
    private String supplyOriginalFilename;
    private Long adjust_money; // 정산 희망 금액
    private Long voucher_request_num;
    private Long supply_money;
}