package com.campus.workstudy.modules.job.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.job.dto.JobCategoryRequest;
import com.campus.workstudy.modules.job.entity.JobCategory;
import com.campus.workstudy.modules.job.mapper.JobCategoryMapper;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.service.JobCategoryService;
import com.campus.workstudy.modules.job.vo.JobCategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class JobCategoryServiceImpl implements JobCategoryService {

    private final JobCategoryMapper jobCategoryMapper;
    private final JobPositionMapper jobPositionMapper;

    @Override
    public List<JobCategoryVO> listAll() {
        List<JobCategory> list = jobCategoryMapper.selectList(Wrappers.<JobCategory>lambdaQuery()
                .orderByAsc(JobCategory::getSortNo)
                .orderByAsc(JobCategory::getId));
        return list.stream().map(c -> {
            JobCategoryVO vo = new JobCategoryVO();
            vo.setId(c.getId());
            vo.setCategoryName(c.getCategoryName());
            vo.setSortNo(c.getSortNo());
            return vo;
        }).toList();
    }

    @Override
    public JobCategoryVO create(Long userId, JobCategoryRequest request) {
        String name = request.getCategoryName() == null ? "" : request.getCategoryName().trim();
        if (name.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "分类名不能为空");
        }
        JobCategory existing = jobCategoryMapper.selectByNameIncludingDeleted(name);
        if (existing != null) {
            if (existing.getDeleted() == null || existing.getDeleted() == 0) {
                throw new BizException(ResultCode.DATA_CONFLICT, "分类名已存在");
            }
            // 重建已删除分类：恢复原记录，避免 uk_category_name 冲突并保留历史岗位引用
            int revived = jobCategoryMapper.revive(existing.getId(), request.getSortNo(), userId);
            if (revived == 0) {
                throw new BizException(ResultCode.DATA_CONFLICT, "分类名已存在");
            }
            existing.setCategoryName(name);
            existing.setSortNo(request.getSortNo());
            existing.setDeleted(0);
            return toVO(existing);
        }
        JobCategory category = new JobCategory();
        category.setCategoryName(name);
        category.setSortNo(request.getSortNo());
        try {
            jobCategoryMapper.insert(category);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw new BizException(ResultCode.DATA_CONFLICT, "分类名已存在");
        }
        return toVO(category);
    }

    @Override
    public void delete(Long userId, Long id) {
        JobCategory category = jobCategoryMapper.selectById(id);
        if (category == null) {
            throw new BizException(ResultCode.NOT_FOUND, "分类不存在");
        }
        Long used = jobPositionMapper.selectCount(Wrappers.<JobPosition>lambdaQuery().eq(JobPosition::getCategoryId, id));
        if (used > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该分类下仍有岗位，无法删除");
        }
        jobCategoryMapper.deleteById(id);
    }

    private JobCategoryVO toVO(JobCategory c) {
        JobCategoryVO vo = new JobCategoryVO();
        vo.setId(c.getId());
        vo.setCategoryName(c.getCategoryName());
        vo.setSortNo(c.getSortNo());
        return vo;
    }
}
