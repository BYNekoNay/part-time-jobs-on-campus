package com.campus.workstudy.modules.notice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.notice.vo.MessageVO;

public interface MessageService {

    void notify(Long receiverUserId, String msgType, String title, String content, Long bizId);

    void notifyStudent(Long studentProfileId, String msgType, String title, String content, Long bizId);

    void notifyEmployer(Long employerProfileId, String msgType, String title, String content, Long bizId);

    void notifyAdmins(String msgType, String title, String content, Long bizId);

    void notifyRoles(String targetType, String msgType, String title, String content, Long bizId);

    long unreadCount(Long userId);

    void markRead(Long userId, Long messageId);

    void markAllRead(Long userId);

    Page<MessageVO> page(Long userId, Long page, Long size);
}