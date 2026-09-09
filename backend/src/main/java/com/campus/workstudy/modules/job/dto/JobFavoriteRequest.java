package com.campus.workstudy.modules.job.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class JobFavoriteRequest {

    @NotNull(message = "岗位id不能为空")
    private Long jobId;
}