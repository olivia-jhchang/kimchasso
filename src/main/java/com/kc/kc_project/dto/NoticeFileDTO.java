package com.kc.kc_project.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class NoticeFileDTO {
    private Long file_num;
    private Long board_num;
    private String original_filename;

    private byte[] file_data;
}
