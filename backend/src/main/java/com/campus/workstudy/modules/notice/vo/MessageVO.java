package com.campus.workstudy.modules.notice.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageVO {

    private Long id;
    private String msgType;
    private String title;
    private String content;
    private Long bizId;
    private Boolean isRead;
    private LocalDateTime createTime;
}
