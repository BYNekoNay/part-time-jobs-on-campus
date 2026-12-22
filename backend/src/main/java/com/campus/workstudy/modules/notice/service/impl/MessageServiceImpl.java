package com.campus.workstudy.modules.notice.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.common.util.PageUtil;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.entity.User;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.auth.mapper.UserMapper;
import com.campus.workstudy.modules.notice.entity.Message;
import com.campus.workstudy.modules.notice.mapper.MessageMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import com.campus.workstudy.modules.notice.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final UserMapper userMapper;

    @Override
    public void notify(Long receiverUserId, String msgType, String title, String content, Long bizId) {
        if (receiverUserId == null) {
            return;
        }
        String safeTitle = title != null && title.length() > 200 ? title.substring(0, 200) : title;
        String safeContent = content != null && content.length() > 1000 ? content.substring(0, 997) + "..." : content;
        // 同一接收人 3 秒内相同类型/标题/业务对象的重复通知只落一条，避免链路重复触发
        var dup = Wrappers.<Message>lambdaQuery()
                .eq(Message::getReceiverId, receiverUserId)
                .eq(Message::getMsgType, msgType)
                .eq(Message::getTitle, safeTitle)
                .ge(Message::getCreateTime, LocalDateTime.now().minusSeconds(3));
        if (bizId == null) {
            dup.isNull(Message::getBizId);
        } else {
            dup.eq(Message::getBizId, bizId);
        }
        if (messageMapper.selectCount(dup) > 0) {
            return;
        }
        Message message = new Message();
        message.setReceiverId(receiverUserId);
        message.setMsgType(msgType);
        message.setTitle(safeTitle);
        message.setContent(safeContent);
        message.setBizId(bizId);
        message.setIsRead(false);
        message.setChannel("IN_APP");
        messageMapper.insert(message);
    }

    @Override
    public void notifyStudent(Long studentProfileId, String msgType, String title, String content, Long bizId) {
        StudentProfile profile = studentProfileId == null ? null : studentProfileMapper.selectById(studentProfileId);
        if (profile != null) {
            notify(profile.getUserId(), msgType, title, content, bizId);
        } else {
            log.warn("notifyStudent skipped: student profile {} not found", studentProfileId);
        }
    }

    @Override
    public void notifyEmployer(Long employerProfileId, String msgType, String title, String content, Long bizId) {
        EmployerProfile profile = employerProfileId == null ? null : employerProfileMapper.selectById(employerProfileId);
        if (profile != null) {
            notify(profile.getUserId(), msgType, title, content, bizId);
        } else {
            log.warn("notifyEmployer skipped: employer profile {} not found", employerProfileId);
        }
    }

    @Override
    public void notifyAdmins(String msgType, String title, String content, Long bizId) {
        List<User> admins = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .eq(User::getUserType, "ADMIN")
                .eq(User::getStatus, "ACTIVE"));
        for (User admin : admins) {
            notify(admin.getId(), msgType, title, content, bizId);
        }
    }

    @Override
    public void notifyRoles(String targetType, String msgType, String title, String content, Long bizId) {
        if ("STUDENT".equals(targetType) || "ALL".equals(targetType)) {
            Set<Long> userIds = studentProfileMapper.selectList(null).stream()
                    .map(StudentProfile::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
            userIds.forEach(uid -> notify(uid, msgType, title, content, bizId));
        }
        if ("EMPLOYER".equals(targetType) || "ALL".equals(targetType)) {
            Set<Long> userIds = employerProfileMapper.selectList(null).stream()
                    .map(EmployerProfile::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
            userIds.forEach(uid -> notify(uid, msgType, title, content, bizId));
        }
    }

    @Override
    public long unreadCount(Long userId) {
        return messageMapper.selectCount(Wrappers.<Message>lambdaQuery()
                .eq(Message::getReceiverId, userId)
                .eq(Message::getIsRead, false));
    }

    @Override
    public void markRead(Long userId, Long messageId) {
        Message message = messageMapper.selectById(messageId);
        if (message == null) {
            throw new BizException(ResultCode.NOT_FOUND, "消息不存在");
        }
        if (!userId.equals(message.getReceiverId())) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作该消息", 403);
        }
        if (Boolean.TRUE.equals(message.getIsRead())) {
            return;
        }
        Message update = new Message();
        update.setId(messageId);
        update.setIsRead(true);
        messageMapper.updateById(update);
    }

    @Override
    public void markAllRead(Long userId) {
        messageMapper.update(null, Wrappers.<Message>lambdaUpdate()
                .eq(Message::getReceiverId, userId)
                .eq(Message::getIsRead, false)
                .set(Message::getIsRead, true));
    }

    @Override
    public Page<MessageVO> page(Long userId, Long page, Long size) {
        var wrapper = Wrappers.<Message>lambdaQuery()
                .eq(Message::getReceiverId, userId)
                .orderByAsc(Message::getIsRead)
                .orderByDesc(Message::getId);
        Page<Message> paged = messageMapper.selectPage(PageUtil.of(page, size), wrapper);
        Page<MessageVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(paged.getRecords().stream().map(m -> {
            MessageVO vo = new MessageVO();
            vo.setId(m.getId());
            vo.setMsgType(m.getMsgType());
            vo.setTitle(m.getTitle());
            vo.setContent(m.getContent());
            vo.setBizId(m.getBizId());
            vo.setIsRead(m.getIsRead());
            vo.setCreateTime(m.getCreateTime());
            return vo;
        }).toList());
        return voPage;
    }
}