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
}
