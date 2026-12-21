package com.campus.workstudy.modules.notice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.notice.dto.NoticeCreateRequest;
import com.campus.workstudy.modules.notice.dto.NoticeUpdateRequest;
import com.campus.workstudy.modules.notice.vo.NoticeVO;

public interface NoticeService {

    Page<NoticeVO> page(String userType, Long page, Long size);

    /** 管理员视角：可见草稿/下线及全部发布范围 */
    Page<NoticeVO> pageForAdmin(String status, Long page, Long size);

    Long create(Long adminUserId, NoticeCreateRequest request);

    void update(Long adminUserId, Long noticeId, NoticeUpdateRequest request);
}

