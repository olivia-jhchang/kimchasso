package com.kc.kc_project.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class VoucherStatusDTO {
    private Long status_id;
    private String app_period;
    private Long total_budget;
    private Long individual_limit;
    private Long completed_amount;
    private Long scheduled_amount;

    // 사용자 현황 표시를 위한 필드 추가
    private Long applied_voucher_amount;
    private Long remaining_voucher_amount;
}