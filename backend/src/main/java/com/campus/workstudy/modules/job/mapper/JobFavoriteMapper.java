package com.campus.workstudy.modules.job.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.workstudy.modules.job.entity.JobFavorite;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface JobFavoriteMapper extends BaseMapper<JobFavorite> {

    /** 物理删除收藏记录，保证取消后可以再次收藏（唯一键 student_id + job_id） */
    @Delete("DELETE FROM work_job_favorite WHERE id = #{id} AND student_id = #{studentId}")
    int hardDelete(@Param("id") Long id, @Param("studentId") Long studentId);

    @Delete("DELETE FROM work_job_favorite WHERE job_id = #{jobId} AND student_id = #{studentId}")
    int hardDeleteByJob(@Param("jobId") Long jobId, @Param("studentId") Long studentId);
}
