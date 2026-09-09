package com.campus.workstudy.modules.notice.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.notice.entity.Message;
import com.campus.workstudy.modules.notice.mapper.MessageMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import com.campus.workstudy.modules.notice.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;

    @Override
    public void notify(Long receiverUserId, String msgType, String title, String content, Long bizId) {
        Message message = new Message();
        message.setReceiverId(receiverUserId);
        message.setMsgType(msgType);
        message.setTitle(title);
        message.setContent(content);
        message.setBizId(bizId);
        message.setIsRead(false);
        message.setChannel("IN_APP");
        messageMapper.insert(message);
    }

    @Override
    public void notifyStudent(Long studentProfileId, String msgType, String title, String content, Long bizId) {
        StudentProfile profile = studentProfileMapper.selectById(studentProfileId);
        if (profile != null) {
            notify(profile.getUserId(), msgType, title, content, bizId);
        }
    }

    @Override
    public void notifyEmployer(Long employerProfileId, String msgType, String title, String content, Long bizId) {
        EmployerProfile profile = employerProfileMapper.selectById(employerProfileId);
        if (profile != null) {
            notify(profile.getUserId(), msgType, title, content, bizId);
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
        Page<Message> paged = messageMapper.selectPage(new Page<>(page, size), wrapper);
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
