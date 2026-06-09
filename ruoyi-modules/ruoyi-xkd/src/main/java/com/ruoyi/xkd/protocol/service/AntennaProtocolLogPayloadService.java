package com.ruoyi.xkd.protocol.service;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.xkd.domain.TAntennaProtocolLog;
import com.ruoyi.xkd.domain.dto.ProtocolParseResult;
import com.ruoyi.xkd.protocol.codec.ByteCodec;
import com.ruoyi.xkd.protocol.model.AntennaFrame;
import com.ruoyi.xkd.service.ITAntennaProtocolLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AntennaProtocolLogPayloadService {
    private static final Logger log = LoggerFactory.getLogger(AntennaProtocolLogPayloadService.class);

    private final ITAntennaProtocolLogService antennaProtocolLogService;

    public AntennaProtocolLogPayloadService(ITAntennaProtocolLogService antennaProtocolLogService) {
        this.antennaProtocolLogService = antennaProtocolLogService;
    }

    public void fillRawHex(AntennaFrame frame, ProtocolParseResult parseResult) {
        parseResult.setFrameHex(ByteCodec.toHex(frame.getRawFrame()));
        parseResult.setPayloadHex(ByteCodec.toHex(frame.getPayload()));
    }

    public void updateReceivePayloadJson(AntennaFrame frame, Object parsedPayload) {
        if (frame.getProtocolLogId() == null) {
            return;
        }

        try {
            TAntennaProtocolLog protocolLog = new TAntennaProtocolLog();
            protocolLog.setLogId(frame.getProtocolLogId());
            protocolLog.setPayloadJson(JSON.toJSONString(parsedPayload));
            antennaProtocolLogService.updateTAntennaProtocolLog(protocolLog);
        } catch (Exception e) {
            log.warn("回写天线接收协议日志解析内容失败，logId={}", frame.getProtocolLogId(), e);
        }
    }
}
