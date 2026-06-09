package com.ruoyi.xkd.protocol.service;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.ruoyi.common.core.utils.DateUtils;
import com.ruoyi.xkd.domain.dto.ProtocolParseResult;
import com.ruoyi.xkd.protocol.codec.AntennaParamCodec;
import com.ruoyi.xkd.protocol.constants.AntennaProtocolConstants;
import com.ruoyi.xkd.protocol.model.AntennaFrame;
import com.ruoyi.xkd.protocol.model.EphesParam;

@Service
public class AntennaEphemerisAckService
{
    private static final Logger log = LoggerFactory.getLogger(AntennaEphemerisAckService.class);

    private final AntennaParamCodec paramCodec;
    private final AntennaProtocolLogPayloadService protocolLogPayloadService;
    private final SimpMessagingTemplate messagingTemplate;

    public AntennaEphemerisAckService(AntennaParamCodec paramCodec,
                                      AntennaProtocolLogPayloadService protocolLogPayloadService,
                                      SimpMessagingTemplate messagingTemplate)
    {
        this.paramCodec = paramCodec;
        this.protocolLogPayloadService = protocolLogPayloadService;
        this.messagingTemplate = messagingTemplate;
    }

    public void handleEphemerisAck(AntennaFrame frame)
    {
        byte[] payload = frame.getPayload();

        if (payload == null || payload.length < 1)
        {
            throw new IllegalArgumentException("星历 ACK 参数体为空");
        }

        int status = payload[0] & 0xFF;
        Map<String, Object> params = new HashMap<>();
        params.put("status", String.format("0x%02X", status));
        params.put("statusName", ackStatusName(status));

        if (status == AntennaProtocolConstants.PARAM_SET_OK)
        {
            // 星历设置成功，可以记录日志或更新状态
        }
        else
        {
            // 星历设置失败
        }

        ProtocolParseResult parseResult = new ProtocolParseResult();
        parseResult.setCmdCode(String.format("0x%02X", AntennaProtocolConstants.CMD_EPHES_SET_ACK));
        parseResult.setCmdName("CMD_EPHES_SET_ACK");
        parseResult.setDeviceCode(frame.getDeviceCode());
        parseResult.setDirection("RECEIVE");
        parseResult.setRemoteIp(frame.getRemoteIp());
        parseResult.setRemotePort(frame.getRemotePort());
        parseResult.setParams(params);
        parseResult.setParseTime(DateUtils.getNowDate());
        parseResult.setCheckStatus("OK");
        protocolLogPayloadService.fillRawHex(frame, parseResult);
        protocolLogPayloadService.updateReceivePayloadJson(frame, params);
        messagingTemplate.convertAndSend("/topic/antenna/parse", parseResult);
    }

    private String ackStatusName(int status)
    {
        switch (status)
        {
            case AntennaProtocolConstants.PARAM_SET_OK:
                return "成功";
            case AntennaProtocolConstants.PARAM_SET_FAILED:
                return "失败";
            case AntennaProtocolConstants.PARAM_SET_TIMEOUT:
                return "超时";
            case AntennaProtocolConstants.PARAM_SET_UNKNOWN:
                return "未知";
            case AntennaProtocolConstants.PARAM_SET_RECEIVED:
                return "正常接收并下发";
            case AntennaProtocolConstants.PARAM_SET_INVALID:
                return "被控对象不存在";
            case AntennaProtocolConstants.PARAM_SET_ERROR:
                return "参数错误";
            case AntennaProtocolConstants.PARAM_SET_NOT_READY:
                return "条件不具备";
            case AntennaProtocolConstants.PARAM_SET_REFUSED:
                return "设备拒绝执行";
            case AntennaProtocolConstants.PARAM_FRAME_ERROR:
                return "帧格式错误";
            default:
                return "自定义或未知状态：0x" + Integer.toHexString(status).toUpperCase();
        }
    }

    /**
     * 解析星历数据（CMD_EPHES_SET_ACK 的响应处理）
     */
    public void handleEphemerisData(AntennaFrame frame)
    {
        // 使用 EphesParam 结构体解析星历数据
        EphesParam ephes = paramCodec.decodeEphesParam(frame.getPayload());

        // 获取星历信息
        int satId = ephes.getSatId().getA();
        int dataNum = ephes.getDataNum().getA();
        
        // 获取 GPS 周数和秒数数组（最多20个历元点）
        for (int i = 0; i < Math.min(dataNum, 20); i++) {
            long gpsWeek = ephes.getGpsWeek()[i].getA();
            long gpsSecond = ephes.getGpsSecond()[i].getA();
            double x = ephes.getWgs84X()[i].getA();
            double y = ephes.getWgs84Y()[i].getA();
            double z = ephes.getWgs84Z()[i].getA();
            
            log.debug("星历历元点[{}]: GPS周={}, GPS秒={}, X={}, Y={}, Z={}", i, gpsWeek, gpsSecond, x, y, z);
        }

        // 获取速度信息
        double vx = ephes.getWgs84Vx().getA();
        double vy = ephes.getWgs84Vy().getA();
        double vz = ephes.getWgs84Vz().getA();

        // 可以将星历数据保存到数据库或进行其他业务处理
    }
}
