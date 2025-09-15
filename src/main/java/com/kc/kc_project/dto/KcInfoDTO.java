package com.kc.kc_project.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
@ToString
public class KcInfoDTO {
    private Long request_num;
    private Long member_num;
    private String company_num;
    private String company_name;
    private String restauran_num;
    private String restauran_name;
    private String app_period;
    private String approve_status;
    private String status_updatedate;
    private String reject_reason;
    private Long supply_money;
    private Long adjust_money;
    private byte[] support_docs;
    private byte[] supply_docs;
    private int file_exists;
    private int file_exists_supply;
    private String originalFilename;
    private String supplyOriginalFilename;
    private String region;
    private Long voucher_request_num;
    private String raw_app_period;

    private Long max_support_amount;
    private Long used_amount;
    private Long remaining_amount;
    private String ceo_name;
    private Long complete_adjust;
    private String deposit_date;
}