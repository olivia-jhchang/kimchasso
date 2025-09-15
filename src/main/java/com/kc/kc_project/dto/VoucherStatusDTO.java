package com.kc.kc_project.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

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
    private Long kimchi_price;
    private boolean isEligible;

    // 사용자 현황 표시를 위한 필드 추가
    private Long applied_voucher_amount;
    private Long max_applicable_amount;

    private List<Long> eligibleSuppliers;
}