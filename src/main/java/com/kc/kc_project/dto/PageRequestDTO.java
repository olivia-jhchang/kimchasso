package com.kc.kc_project.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageRequestDTO {
    private int page = 1;
    private int size = 10;
    private int offset;

    private String startDate;
    private String endDate;
    private String searchType;
    private String keyword;
    private List<String> approve_status;
    private List<String> regions;
    private List<String> restauran_names;
    private String company_name;
    private String app_period;
    private Long member_num;
    private String search_year;
    private String search_period;

    public int getOffset() {
        return (page - 1) * size;
    }
}