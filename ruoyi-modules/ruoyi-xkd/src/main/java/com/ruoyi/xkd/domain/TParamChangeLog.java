package com.ruoyi.xkd.domain;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.annotation.Excel;
import com.ruoyi.common.core.web.domain.BaseEntity;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 参数变更记录对象 t_param_change_log
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TParamChangeLog extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 日志ID */
    private Long logId;

    /** 参数ID */
    @Excel(name = "参数ID")
    private Long paramId;

    /** 参数编码 */
    @Excel(name = "参数编码")
    private String paramCode;

    /** 旧值 */
    @Excel(name = "旧值")
    private String oldValue;

    /** 新值 */
    @Excel(name = "新值")
    private String newValue;

    /** 修改人 */
    @Excel(name = "修改人")
    private String changeBy;

    /** 修改时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "修改时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date changeTime;

    /** 修改原因 */
    @Excel(name = "修改原因")
    private String changeReason;
}
