package com.campus.workstudy.modules.job.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.workstudy.modules.job.entity.JobCategory;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface JobCategoryMapper extends BaseMapper<JobCategory> {

    /** 按名称查询（包含已逻辑删除分类），用于重建分类时复用原记录并保持历史岗位外键有效 */
    @Select("SELECT id, category_name, sort_no, create_by, create_time, update_by, update_time, deleted "
            + "FROM work_job_category WHERE category_name = #{name} LIMIT 1")
    JobCategory selectByNameIncludingDeleted(@Param("name") String name);

    /** 恢复逻辑删除分类 */
    @Update("UPDATE work_job_category SET deleted = 0, sort_no = #{sortNo}, update_by = #{userId}, "
            + "update_time = NOW() WHERE id = #{id} AND deleted = 1")
    int revive(@Param("id") Long id, @Param("sortNo") Integer sortNo, @Param("userId") Long userId);
}