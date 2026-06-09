package com.ruoyi.xkd.protocol.service;

import java.util.Date;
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
import com.ruoyi.xkd.protocol.model.FactoryParam;

@Service
public class AntennaFactoryAckService
{
    private static final Logger log = LoggerFactory.getLogger(AntennaFactoryAckService.class);

    private final AntennaParamCodec paramCodec;
    private final AntennaProtocolLogPayloadService protocolLogPayloadService;
    private final SimpMessagingTemplate messagingTemplate;

    public AntennaFactoryAckService(AntennaParamCodec paramCodec,
                                    AntennaProtocolLogPayloadService protocolLogPayloadService,
                                    SimpMessagingTemplate messagingTemplate)
    {
        this.paramCodec = paramCodec;
        this.protocolLogPayloadService = protocolLogPayloadService;
        this.messagingTemplate = messagingTemplate;
    }

    public void handleFactoryAck(AntennaFrame frame)
    {
        // 使用 FactoryParam 结构体解析出厂信息
        FactoryParam factory = paramCodec.decodeFactoryParam(frame.getPayload());

        // 获取设备出厂信息
        String manufacturerCode = factory.getManufacturerCode();
        String deviceName = factory.getStrDeviceName();
        String deviceOem = factory.getStrDeviceOem();
        String deviceSn = factory.getStrDeviceSn();
        String deviceDate = factory.getStrDeviceDate();
        String softVersion = factory.getStrSoftVersion();
        int deviceInfoValid = factory.getDeviceInfoValid();

        log.info("天线厂家信息：manufacturerCode={}, deviceName={}, deviceOem={}, deviceSn={}, deviceDate={}, softVersion={}, valid={}",
                manufacturerCode, deviceName, deviceOem, deviceSn, deviceDate, softVersion, deviceInfoValid == 1);

        // WebSocket 推送出厂信息解析结果
        ProtocolParseResult parseResult = new ProtocolParseResult();
        parseResult.setCmdCode(String.format("0x%02X", AntennaProtocolConstants.CMD_FAC_QUERY_ACK));
        parseResult.setCmdName("CMD_FAC_QUERY_ACK");
        parseResult.setDeviceCode(frame.getDeviceCode());
        parseResult.setDirection("RECEIVE");
        parseResult.setRemoteIp(frame.getRemoteIp());
        parseResult.setRemotePort(frame.getRemotePort());
        parseResult.setParseTime(new Date());
        parseResult.setCheckStatus("OK");
        
        Map<String, Object> factoryParams = new HashMap<>();
        factoryParams.put("manufacturerCode", manufacturerCode);
        factoryParams.put("deviceName", deviceName);
        factoryParams.put("deviceOem", deviceOem);
        factoryParams.put("deviceSn", deviceSn);
        factoryParams.put("deviceDate", deviceDate);
        factoryParams.put("softVersion", softVersion);
        factoryParams.put("deviceInfoValid", deviceInfoValid);
        parseResult.setParams(factoryParams);
        protocolLogPayloadService.fillRawHex(frame, parseResult);
        protocolLogPayloadService.updateReceivePayloadJson(frame, factoryParams);
        
        messagingTemplate.convertAndSend("/topic/antenna/factory", parseResult);
    }
}
