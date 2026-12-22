package com.campus.workstudy.modules.notice.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.auth.entity.User;
import com.campus.workstudy.modules.auth.mapper.UserMapper;
import com.campus.workstudy.modules.notice.dto.NoticeCreateRequest;
import com.campus.workstudy.modules.notice.dto.NoticeUpdateRequest;
import com.campus.workstudy.modules.notice.entity.Notice;
import com.campus.workstudy.modules.notice.mapper.NoticeMapper;
import com.campus.workstudy.modules.notice.service.NoticeService;
import com.campus.workstudy.modules.notice.service.MessageService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.workstudy.modules.notice.vo.NoticeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {

    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_PUBLISHED = "PUBLISHED";
    private static final String STATUS_OFFLINE = "OFFLINE";

    private final NoticeMapper noticeMapper;
    private final UserMapper userMapper;
    private final MessageService messageService;

    @Override
    public Page<NoticeVO> page(String userType, Long page, Long size) {
        var wrapper = Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getStatus, STATUS_PUBLISHED)
                .and(w -> w.eq(Notice::getTargetType, "ALL")
                        .or(eq -> eq.eq(Notice::getTargetType, userType)))
                .orderByDesc(Notice::getPublishTime)
                .orderByDesc(Notice::getId);
        Page<Notice> paged = noticeMapper.selectPage(PageUtil.of(page, size), wrapper);
        Page<NoticeVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(toVOList(paged.getRecords()));
        return voPage;
    }

    @Override
    public Page<NoticeVO> pageForAdmin(String status, Long page, Long size) {
        var wrapper = Wrappers.<Notice>lambdaQuery()
                .eq(StringUtils.hasText(status), Notice::getStatus, status)
                .orderByDesc(Notice::getCreateTime)
                .orderByDesc(Notice::getId);
        Page<Notice> paged = noticeMapper.selectPage(PageUtil.of(page, size), wrapper);
        Page<NoticeVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(toVOList(paged.getRecords()));
        return voPage;
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long adminUserId, NoticeCreateRequest request) {
        validateTarget(request.getTargetType());
        String status = StringUtils.hasText(request.getStatus()) ? request.getStatus() : STATUS_DRAFT;
        if (!STATUS_DRAFT.equals(status) && !STATUS_PUBLISHED.equals(status)) {
            throw new BizException(ResultCode.BAD_REQUEST, "状态仅支持 DRAFT/PUBLISHED");
        }
        Notice notice = new Notice();
        notice.setTitle(request.getTitle());
        notice.setContent(request.getContent());
        notice.setTargetType(request.getTargetType());
        notice.setPublisherId(adminUserId);
        notice.setStatus(status);
        if (STATUS_PUBLISHED.equals(status)) {
            notice.setPublishTime(LocalDateTime.now());
        }
        noticeMapper.insert(notice);
        if (STATUS_PUBLISHED.equals(status)) {
            messageService.notifyRoles(notice.getTargetType(), "NOTICE", "新公告：" + notice.getTitle(),
                    notice.getContent(), notice.getId());
        }
        return notice.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long adminUserId, Long noticeId, NoticeUpdateRequest request) {
        Notice notice = noticeMapper.selectById(noticeId);
        if (notice == null) {
            throw new BizException(ResultCode.NOT_FOUND, "公告不存在");
        }
        validateTarget(request.getTargetType());
        String status = StringUtils.hasText(request.getStatus()) ? request.getStatus() : notice.getStatus();
        if (!STATUS_DRAFT.equals(status) && !STATUS_PUBLISHED.equals(status) && !STATUS_OFFLINE.equals(status)) {
            throw new BizException(ResultCode.BAD_REQUEST, "状态仅支持 DRAFT/PUBLISHED/OFFLINE");
        }
        LocalDateTime publishTime;
        if (STATUS_PUBLISHED.equals(status)) {
            publishTime = STATUS_PUBLISHED.equals(notice.getStatus()) && notice.getPublishTime() != null
                    ? notice.getPublishTime() : LocalDateTime.now();
        } else {
            publishTime = null;
        }
        noticeMapper.update(null, new LambdaUpdateWrapper<Notice>()
                .eq(Notice::getId, noticeId)
                .set(Notice::getTitle, request.getTitle())
                .set(Notice::getContent, request.getContent())
                .set(Notice::getTargetType, request.getTargetType())
                .set(Notice::getStatus, status)
                .set(Notice::getPublishTime, publishTime));
        boolean becamePublished = STATUS_PUBLISHED.equals(status) && !STATUS_PUBLISHED.equals(notice.getStatus());
        if (becamePublished) {
            messageService.notifyRoles(request.getTargetType(), "NOTICE", "新公告：" + request.getTitle(),
                    request.getContent(), noticeId);
        }
    }

    private void validateTarget(String targetType) {
        if (!"ALL".equals(targetType) && !"STUDENT".equals(targetType) && !"EMPLOYER".equals(targetType)) {
            throw new BizException(ResultCode.BAD_REQUEST, "发布范围仅支持 ALL/STUDENT/EMPLOYER");
        }
    }

    private List<NoticeVO> toVOList(List<Notice> notices) {
        if (notices.isEmpty()) {
            return List.of();
        }
        Set<Long> publisherIds = notices.stream().map(Notice::getPublisherId).collect(Collectors.toSet());
        Map<Long, String> names = publisherIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(publisherIds).stream()
                        .collect(Collectors.toMap(User::getId, User::getNickname, (a, b) -> a));
        return notices.stream().map(n -> {
            NoticeVO vo = new NoticeVO();
            vo.setId(n.getId());
            vo.setTitle(n.getTitle());
            vo.setContent(n.getContent());
            vo.setTargetType(n.getTargetType());
            vo.setPublisherName(names.get(n.getPublisherId()));
            vo.setPublishTime(n.getPublishTime());
            vo.setStatus(n.getStatus());
            vo.setCreateTime(n.getCreateTime());
            return vo;
        }).toList();
    }
}

