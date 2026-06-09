package com.ruoyi.xkd.protocol.service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import com.alibaba.fastjson2.JSON;
import org.springframework.stereotype.Service;

import com.ruoyi.common.core.utils.DateUtils;
import com.ruoyi.xkd.domain.TAlarmLog;
import com.ruoyi.xkd.domain.TAntennaProtocolLog;
import com.ruoyi.xkd.domain.TDeviceStatus;
import com.ruoyi.xkd.domain.dto.DeviceStatusPushDTO;
import com.ruoyi.xkd.domain.dto.ProtocolParseResult;
import com.ruoyi.xkd.domain.dto.WebSocketMessage;
import com.ruoyi.xkd.mapper.TAlarmLogMapper;
import com.ruoyi.xkd.mapper.TDeviceStatusMapper;
import com.ruoyi.xkd.protocol.codec.AntennaFrameCodec;
import com.ruoyi.xkd.protocol.codec.AntennaParamCodec;
import com.ruoyi.xkd.protocol.codec.ByteCodec;
import com.ruoyi.xkd.protocol.constants.AntennaProtocolConstants;
import com.ruoyi.xkd.protocol.model.AntennaFrame;
import com.ruoyi.xkd.service.DeviceStatusCacheService;
import com.ruoyi.xkd.service.ITAntennaProtocolLogService;
import com.ruoyi.xkd.udp.AntennaUdpClient;
import org.springframework.messaging.simp.SimpMessagingTemplate;

/**
 * CMD_REPORT 0x84 主动上报处理
 */
@Service
public class AntennaReportService
{
    private final AntennaParamCodec paramCodec;

    private final AntennaFrameCodec frameCodec;

    private final AntennaUdpClient udpClient;

    private final TDeviceStatusMapper tDeviceStatusMapper;

    private final TAlarmLogMapper tAlarmLogMapper;

    private final ITAntennaProtocolLogService antennaProtocolLogService;

    private final AntennaProtocolLogPayloadService protocolLogPayloadService;

    private final DeviceStatusCacheService deviceStatusCacheService;

    private final SimpMessagingTemplate messagingTemplate;

    public AntennaReportService(AntennaParamCodec paramCodec,
                                AntennaFrameCodec frameCodec,
                                AntennaUdpClient udpClient,
                                TDeviceStatusMapper tDeviceStatusMapper,
                                TAlarmLogMapper tAlarmLogMapper,
                                ITAntennaProtocolLogService antennaProtocolLogService,
                                AntennaProtocolLogPayloadService protocolLogPayloadService,
                                DeviceStatusCacheService deviceStatusCacheService,
                                SimpMessagingTemplate messagingTemplate)
    {
        this.paramCodec = paramCodec;
        this.frameCodec = frameCodec;
        this.udpClient = udpClient;
        this.tDeviceStatusMapper = tDeviceStatusMapper;
        this.tAlarmLogMapper = tAlarmLogMapper;
        this.antennaProtocolLogService = antennaProtocolLogService;
        this.protocolLogPayloadService = protocolLogPayloadService;
        this.deviceStatusCacheService = deviceStatusCacheService;
        this.messagingTemplate = messagingTemplate;
    }

    public void handleReport(AntennaFrame frame)
    {
        Map<String, Object> workParams = new HashMap<>(paramCodec.decodeReportParam(frame.getPayload()));

        String runStatus = "NORMAL";
        boolean needAlarm = isAbnormalSelfCheck(workParams);
        String alarmDesc = needAlarm ? "天线主动上报自检异常，code=" + workParams.get("selfCheckReady") : null;
        if (needAlarm) {
            runStatus = "ABNORMAL";
        }

        TDeviceStatus status = new TDeviceStatus();

        if (frame.getDeviceId() == null)
        {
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

        // WebSocket 推送设备状态更新
        WebSocketMessage message = new WebSocketMessage("DEVICE_STATUS_UPDATE", new DeviceStatusPushDTO(status));
        messagingTemplate.convertAndSend("/topic/antenna/status", message);

        // WebSocket 推送协议解析结果
        ProtocolParseResult parseResult = new ProtocolParseResult();
        parseResult.setCmdCode(String.format("0x%02X", AntennaProtocolConstants.CMD_REPORT));
        parseResult.setCmdName("CMD_REPORT");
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

        if (needAlarm)
        {
            insertDeviceAlarm(frame.getProtocolLogId(), frame.getDeviceCode(), alarmDesc);
        }

        sendReportAck(frame, AntennaProtocolConstants.PARAM_SET_OK);
    }

    private boolean isAbnormalSelfCheck(Map<String, Object> workParams) {
        Object selfCheck = workParams.get("selfCheckReady");
        if (selfCheck instanceof Number) {
            return ((Number) selfCheck).intValue() != 0;
        }
        return false;
    }

    private void sendReportAck(AntennaFrame frame, int status)
    {
        try
        {
            byte[] payload = new byte[] { (byte) status };
            byte[] ackFrame = frameCodec.encode(AntennaProtocolConstants.CMD_REPORT_ACK, payload);
            udpClient.send(frame.getRemoteIp(), frame.getRemotePort(), ackFrame);

            writeReportAckProtocolLog(frame, status, ackFrame, payload);
        }
        catch (Exception e)
        {
            throw new RuntimeException("发送主动上报 ACK 失败", e);
        }
    }

    private void writeReportAckProtocolLog(AntennaFrame frame, int status, byte[] ackFrame, byte[] payload)
    {
        try
        {
            TAntennaProtocolLog log = new TAntennaProtocolLog();

            log.setDeviceCode(frame.getDeviceCode());
            log.setDirection("SEND");
            log.setRemoteIp(frame.getRemoteIp());
            log.setRemotePort(frame.getRemotePort() != null ? frame.getRemotePort().longValue() : null);
            log.setCmdCode(String.format("0x%02X", AntennaProtocolConstants.CMD_REPORT_ACK));
            log.setCmdName("CMD_REPORT_ACK");
            log.setFrameHex(ByteCodec.toHex(ackFrame));
            log.setPayloadHex(ByteCodec.toHex(payload));
            log.setCheckStatus("OK");
            log.setResultStatus("SUCCESS");
            log.setCreateTime(DateUtils.getNowDate());

            antennaProtocolLogService.insertTAntennaProtocolLog(log);
        }
        catch (Exception e)
        {
            // 记录日志写入失败，但不影响主要业务
        }
    }

    private void insertDeviceAlarm(Long protocolLogId, String deviceCode, String desc)
    {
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
