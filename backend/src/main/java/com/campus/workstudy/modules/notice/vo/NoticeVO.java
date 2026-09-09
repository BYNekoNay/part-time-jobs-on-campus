package com.campus.workstudy.modules.notice.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoticeVO {

    private Long id;
    private String title;
    private String content;
    private String targetType;
    private String publisherName;
    private LocalDateTime publishTime;
    private String status;
    private LocalDateTime createTime;
}
