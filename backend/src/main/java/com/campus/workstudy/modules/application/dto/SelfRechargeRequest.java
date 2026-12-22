package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 单位自助充值请求（毕业设计演示环境模拟支付，不对接真实支付渠道）。
 */
@Data
public class SelfRechargeRequest {

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于0")
    private BigDecimal amount;

    /** 可选幂等业务号；不传则由服务端生成唯一业务号 */
    @Size(max = 64, message = "业务流水号过长")
    private String relateBiz;

    @Size(max = 200, message = "备注过长")
    private String remark;
}