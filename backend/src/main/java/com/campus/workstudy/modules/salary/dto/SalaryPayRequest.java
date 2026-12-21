package com.campus.workstudy.modules.salary.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SalaryPayRequest {

    @NotNull(message = "发放凭证不能为空")
    private Long voucherId;
}
