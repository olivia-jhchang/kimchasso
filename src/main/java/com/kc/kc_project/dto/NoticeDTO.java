package com.kc.kc_project.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@ToString
public class NoticeDTO {
    private Long board_num;
    private Long member_num;
    private String board_title;
    private String writer_name;
    private String create_date;
    private Long hit_count;
    private Long file_count;

    private String board_content;
    private List<NoticeFileDTO> files;

    private Long prev_num;
    private String prev_title;
    private Long next_num;
    private String next_title;
    private String board_type;
}
