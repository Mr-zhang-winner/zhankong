package com.ruoyi.xkd.protocol.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.alibaba.fastjson2.JSON;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.ruoyi.common.core.utils.DateUtils;
import com.ruoyi.xkd.domain.TAlarmLog;
import com.ruoyi.xkd.domain.TDeviceStatus;
import com.ruoyi.xkd.domain.dto.DeviceStatusPushDTO;
import com.ruoyi.xkd.domain.dto.ProtocolParseResult;
import com.ruoyi.xkd.domain.dto.WebSocketMessage;
import com.ruoyi.xkd.mapper.TAlarmLogMapper;
import com.ruoyi.xkd.mapper.TDeviceStatusMapper;
import com.ruoyi.xkd.protocol.codec.AntennaParamCodec;
import com.ruoyi.xkd.protocol.constants.AntennaProtocolConstants;
import com.ruoyi.xkd.protocol.model.AntennaDecodedParam;
import com.ruoyi.xkd.protocol.model.AntennaFrame;
import com.ruoyi.xkd.service.DeviceStatusCacheService;

/**
 * CMD_QUERY_ACK 0x83 查询响应处理。
 */
@Service
public class AntennaQueryAckService {
    private final AntennaParamCodec paramCodec;
    private final TDeviceStatusMapper tDeviceStatusMapper;
    private final TAlarmLogMapper tAlarmLogMapper;
    private final AntennaProtocolLogPayloadService protocolLogPayloadService;
    private final DeviceStatusCacheService deviceStatusCacheService;
    private final SimpMessagingTemplate messagingTemplate;

    public AntennaQueryAckService(AntennaParamCodec paramCodec,
                                  TDeviceStatusMapper tDeviceStatusMapper,
                                  TAlarmLogMapper tAlarmLogMapper,
                                  AntennaProtocolLogPayloadService protocolLogPayloadService,
                                  DeviceStatusCacheService deviceStatusCacheService,
                                  SimpMessagingTemplate messagingTemplate) {
        this.paramCodec = paramCodec;
        this.tDeviceStatusMapper = tDeviceStatusMapper;
        this.tAlarmLogMapper = tAlarmLogMapper;
        this.protocolLogPayloadService = protocolLogPayloadService;
        this.deviceStatusCacheService = deviceStatusCacheService;
        this.messagingTemplate = messagingTemplate;
    }

    public void handleQueryAck(AntennaFrame frame) {
        Map<Integer, AntennaDecodedParam> params = paramCodec.decodeQueryParam(frame.getPayload());
        Map<String, Object> workParams = paramCodec.toWorkParams(params);

        TDeviceStatus status = new TDeviceStatus();
        applyAttitude(status, params);

        List<String> alarmDescriptions = collectAbnormalDescriptions(params);
        String runStatus = alarmDescriptions.isEmpty() ? "NORMAL" : "ABNORMAL";

        if (frame.getDeviceId() == null) {
            throw new RuntimeException("设备ID为空，无法写入设备状态");
        }

        status.setDeviceId(frame.getDeviceId());
        status.setProtocolLogId(frame.getProtocolLogId());
        status.setDeviceCode(frame.getDeviceCode());
        status.setDeviceName(frame.getDeviceName());
        status.setRunStatus(runStatus);
        status.setWorkParams(JSON.toJSONString(workParams));
        status.setCollectTime(new Date());
        status.setReportTime(DateUtils.getNowDate());
        status.setCreateTime(DateUtils.getNowDate());

        tDeviceStatusMapper.insertTDeviceStatus(status);
        deviceStatusCacheService.cacheLatestStatus(status);

        WebSocketMessage message = new WebSocketMessage("DEVICE_STATUS_UPDATE", new DeviceStatusPushDTO(status));
        messagingTemplate.convertAndSend("/topic/antenna/status", message);

        ProtocolParseResult parseResult = new ProtocolParseResult();
        parseResult.setCmdCode(String.format("0x%02X", AntennaProtocolConstants.CMD_QUERY_ACK));
        parseResult.setCmdName("CMD_QUERY_ACK");
        parseResult.setDeviceCode(frame.getDeviceCode());
        parseResult.setDirection("RECEIVE");
        parseResult.setRemoteIp(frame.getRemoteIp());
        parseResult.setRemotePort(frame.getRemotePort());
        parseResult.setParams(workParams);
        parseResult.setParseTime(new Date());
        parseResult.setCheckStatus("OK");
        protocolLogPayloadService.fillRawHex(frame, parseResult);
        protocolLogPayloadService.updateReceivePayloadJson(frame, workParams);
        messagingTemplate.convertAndSend("/topic/antenna/parse", parseResult);

        if (!alarmDescriptions.isEmpty()) {
            insertDeviceAlarm(frame.getProtocolLogId(), frame.getDeviceCode(), String.join("；", alarmDescriptions));
        }
    }

    private void applyAttitude(TDeviceStatus status, Map<Integer, AntennaDecodedParam> params) {
        AntennaDecodedParam angle = params.get(AntennaProtocolConstants.KEY_ANT_ANGLE);
        if (angle != null && angle.getValue() instanceof Map) {
            Map<?, ?> attitude = (Map<?, ?>) angle.getValue();
            status.setAzimuth(toBigDecimal(attitude.get("azimuth")));
            status.setElevation(toBigDecimal(attitude.get("elevation")));
            return;
        }

        AntennaDecodedParam workStatus = params.get(AntennaProtocolConstants.KEY_ANT_WORK_STATUS);
        if (workStatus != null && workStatus.getValue() instanceof Map) {
            Map<?, ?> attitude = (Map<?, ?>) workStatus.getValue();
            status.setAzimuth(toBigDecimal(attitude.get("azimuth")));
            status.setElevation(toBigDecimal(attitude.get("elevation")));
        }
    }

    private List<String> collectAbnormalDescriptions(Map<Integer, AntennaDecodedParam> params) {
        List<String> descriptions = new ArrayList<>();
        for (AntennaDecodedParam param : params.values()) {
            if (Boolean.FALSE.equals(param.getNormal())) {
                descriptions.add(param.getName() + ":" + param.getDisplayValue()
                        + "(key=" + String.format("0x%02X", param.getKey()) + ")");
            }
        }
        return descriptions;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        if (value != null) {
            return new BigDecimal(String.valueOf(value));
        }
        return null;
    }

    private void insertDeviceAlarm(Long protocolLogId, String deviceCode, String desc) {
        TAlarmLog alarm = new TAlarmLog();
        alarm.setProtocolLogId(protocolLogId);
        alarm.setAlarmType("DEVICE");
        alarm.setAlarmLevel("ERROR");
        alarm.setAlarmDesc(desc);
        alarm.setAlarmLocation(deviceCode);
        alarm.setRelatedId(deviceCode);
        alarm.setOccurTime(DateUtils.getNowDate());
        alarm.setHandleStatus("0");
        alarm.setCreateTime(DateUtils.getNowDate());

        tAlarmLogMapper.insertTAlarmLog(alarm);
    }
}
