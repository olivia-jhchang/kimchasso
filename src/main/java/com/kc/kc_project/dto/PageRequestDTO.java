package com.kc.kc_project.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private String approve_status;

    // 기존 생성자는 있어도 되고, 없어도 됩니다.
    public int getOffset() {
        return (page - 1) * size;
    }
}