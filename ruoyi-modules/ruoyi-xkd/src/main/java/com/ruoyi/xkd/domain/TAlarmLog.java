package com.ruoyi.xkd.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.annotation.Excel;
import com.ruoyi.common.core.web.domain.BaseEntity;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 告警日志对象 t_alarm_log
 * 
 * @author ruoyi
 * @date 2026-05-06
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TAlarmLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 告警ID */
    private Long alarmId;

    /** 来源协议日志ID */
    @Excel(name = "来源协议日志ID")
    private Long protocolLogId;

    /** 告警类型：DEVICE/TASK/SYSTEM/NETWORK/ILLEGAL */
    @Excel(name = "告警类型：DEVICE/TASK/SYSTEM/NETWORK/ILLEGAL")
    private String alarmType;

    /** 告警级别：INFO/WARN/ERROR/CRITICAL */
    @Excel(name = "告警级别：INFO/WARN/ERROR/CRITICAL")
    private String alarmLevel;

    /** 告警描述 */
    @Excel(name = "告警描述")
    private String alarmDesc;

    /** 告警位置 */
    @Excel(name = "告警位置")
    private String alarmLocation;

    /** 关联ID：设备ID/任务ID等 */
    @Excel(name = "关联ID：设备ID/任务ID等")
    private String relatedId;

    /** 发生时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "发生时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date occurTime;

    /** 处理状态：0未处理 1已确认 2已处理 3已归档 */
    @Excel(name = "处理状态：0未处理 1已确认 2已处理 3已归档")
    private String handleStatus;

    /** 处理人 */
    @Excel(name = "处理人")
    private String handler;

    /** 处理时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "处理时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date handleTime;

    /** 处理结果 */
    @Excel(name = "处理结果")
    private String handleResult;
}
