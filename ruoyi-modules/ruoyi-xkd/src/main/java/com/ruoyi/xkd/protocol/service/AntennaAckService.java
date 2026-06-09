package com.ruoyi.xkd.protocol.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.alibaba.fastjson2.JSON;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.ruoyi.common.core.utils.DateUtils;
import com.ruoyi.xkd.domain.TDeviceControlLog;
import com.ruoyi.xkd.domain.dto.ProtocolParseResult;
import com.ruoyi.xkd.mapper.TDeviceControlLogMapper;
import com.ruoyi.xkd.protocol.codec.AntennaAckCodec;
import com.ruoyi.xkd.protocol.constants.AntennaProtocolConstants;
import com.ruoyi.xkd.protocol.model.AntennaAckItem;
import com.ruoyi.xkd.protocol.model.AntennaFrame;

/**
 * CMD_SET_ACK 0x81 设置响应处理服务
 * 负责解析天线返回的设置响应数据（ACK）
 * 并更新设备控制日志表中的执行结果
 */
@Service
public class AntennaAckService
{
    /** ACK数据解码器 */
    private final AntennaAckCodec ackCodec;
    
    /** 设备控制日志数据访问层 */
    private final TDeviceControlLogMapper tDeviceControlLogMapper;

    private final AntennaProtocolLogPayloadService protocolLogPayloadService;
    
    /** WebSocket消息推送模板 */
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 构造函数，注入依赖
     * @param ackCodec ACK数据解码器
     * @param tDeviceControlLogMapper 设备控制日志Mapper
     * @param messagingTemplate WebSocket消息推送模板
     */
    public AntennaAckService(AntennaAckCodec ackCodec,
                             TDeviceControlLogMapper tDeviceControlLogMapper,
                             AntennaProtocolLogPayloadService protocolLogPayloadService,
                             SimpMessagingTemplate messagingTemplate)
    {
        this.ackCodec = ackCodec;
        this.tDeviceControlLogMapper = tDeviceControlLogMapper;
        this.protocolLogPayloadService = protocolLogPayloadService;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * 处理参数设置响应（CMD_SET_ACK 0x81）
     * 解析天线返回的ACK数据，更新对应的设备控制日志记录
     * 
     * @param frame 协议帧，包含响应数据和设备信息
     */
    public void handleSetAck(AntennaFrame frame)
    {
        // 解码ACK payload，获取每个参数的设置结果
        List<AntennaAckItem> items = ackCodec.decodeSetAck(frame.getPayload());

        boolean success = true;
        for (AntennaAckItem item : items)
        {
            item.setStatusName(ackStatusName(item.getStatus()));
            if (item.getStatus() != AntennaProtocolConstants.PARAM_SET_OK
                    && item.getStatus() != AntennaProtocolConstants.PARAM_SET_RECEIVED)
            {
                success = false;
            }
        }

        TDeviceControlLog log = tDeviceControlLogMapper.selectLatestControlLogByDeviceAndCmd(
                frame.getDeviceCode(),
                String.format("0x%02X", AntennaProtocolConstants.CMD_SET)
        );

        // 兼容历史上按单个 KEY 写入的控制日志。
        if (log == null && !items.isEmpty() && items.get(0).getKey() != null)
        {
            log = tDeviceControlLogMapper.selectLatestControlLogByDeviceAndKey(
                    frame.getDeviceCode(),
                    String.format("0x%02X", items.get(0).getKey())
            );
        }

        if (log != null)
        {
            log.setAckCmd(String.format("0x%02X", frame.getCmd()));  // ACK命令字
            log.setAckStatus(success ? "成功" : "失败");

            Map<String, Object> ackContent = new HashMap<>();
            ackContent.put("items", items);
            ackContent.put("result", success ? "SUCCESS" : "FAILED");
            log.setAckContent(JSON.toJSONString(ackContent));
            log.setAckTime(DateUtils.getNowDate());

            if (success)
            {
                log.setSendStatus("SUCCESS");
            }
            else
            {
                log.setSendStatus("FAILED");
                log.setErrorMsg(failedStatusNames(items));
            }

            tDeviceControlLogMapper.updateTDeviceControlLog(log);
        }

        // WebSocket 推送ACK解析结果
        ProtocolParseResult parseResult = new ProtocolParseResult();
        parseResult.setCmdCode(String.format("0x%02X", AntennaProtocolConstants.CMD_SET_ACK));
        parseResult.setCmdName("CMD_SET_ACK");
        parseResult.setDeviceCode(frame.getDeviceCode());
        parseResult.setDirection("RECEIVE");
        parseResult.setRemoteIp(frame.getRemoteIp());
        parseResult.setRemotePort(frame.getRemotePort());
        parseResult.setParseTime(DateUtils.getNowDate());
        parseResult.setCheckStatus("OK");
        protocolLogPayloadService.fillRawHex(frame, parseResult);
        // 构建ACK参数Map
        Map<String, Object> ackParams = new HashMap<>();
        ackParams.put("items", items);
        parseResult.setParams(ackParams);
        protocolLogPayloadService.updateReceivePayloadJson(frame, ackParams);
        messagingTemplate.convertAndSend("/topic/antenna/ack", parseResult);
    }

    private String failedStatusNames(List<AntennaAckItem> items)
    {
        List<String> names = new java.util.ArrayList<>();
        for (AntennaAckItem item : items)
        {
            if (item.getStatus() != AntennaProtocolConstants.PARAM_SET_OK
                    && item.getStatus() != AntennaProtocolConstants.PARAM_SET_RECEIVED)
            {
                if (item.getKey() == null)
                {
                    names.add(item.getStatusName());
                }
                else
                {
                    names.add(String.format("0x%02X:%s", item.getKey(), item.getStatusName()));
                }
            }
        }
        return String.join("；", names);
    }

    /**
     * 将ACK状态码转换为中文描述
     * 根据协议定义的ACK状态码返回对应的状态名称
     * 
     * @param status ACK状态码
     * @return 状态名称（中文）
     */
    public String ackStatusName(int status)
    {
        switch (status)
        {
            case AntennaProtocolConstants.PARAM_SET_OK:
                return "成功";                                    // 0x20
            case AntennaProtocolConstants.PARAM_SET_FAILED:
                return "失败";                                    // 0x21
            case AntennaProtocolConstants.PARAM_SET_TIMEOUT:
                return "超时";                                    // 0x22
            case AntennaProtocolConstants.PARAM_SET_UNKNOWN:
                return "未知";                                    // 0x23
            case AntennaProtocolConstants.PARAM_SET_RECEIVED:
                return "正常接收并下发";                          // 0x24
            case AntennaProtocolConstants.PARAM_SET_INVALID:
                return "被控对象不存在";                          // 0x25
            case AntennaProtocolConstants.PARAM_SET_ERROR:
                return "参数错误";                                // 0x26
            case AntennaProtocolConstants.PARAM_SET_NOT_READY:
                return "条件不具备";                              // 0x27
            case AntennaProtocolConstants.PARAM_SET_REFUSED:
                return "设备拒绝执行";                            // 0x28
            case AntennaProtocolConstants.PARAM_FRAME_ERROR:
                return "帧格式错误";                              // 0x29
            default:
                return "自定义或未知状态：0x" + Integer.toHexString(status).toUpperCase();
        }
    }
}
