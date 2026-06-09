package com.ruoyi.xkd.task;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ruoyi.common.core.utils.DateUtils;
import com.ruoyi.xkd.mapper.TDeviceControlLogMapper;

/**
 * Marks antenna control commands as timed out when no ACK is received in time.
 */
@Component
public class AntennaAckTimeoutTask {
    private static final Logger log = LoggerFactory.getLogger(AntennaAckTimeoutTask.class);

    private static final long ACK_TIMEOUT_MILLIS = 30_000L;

    private final TDeviceControlLogMapper tDeviceControlLogMapper;

    public AntennaAckTimeoutTask(TDeviceControlLogMapper tDeviceControlLogMapper) {
        this.tDeviceControlLogMapper = tDeviceControlLogMapper;
    }

    @Scheduled(fixedDelay = 5000)
    public void markTimeoutControls() {
        Date now = DateUtils.getNowDate();
        Date timeoutBefore = new Date(now.getTime() - ACK_TIMEOUT_MILLIS);
        int rows = tDeviceControlLogMapper.markWaitingControlLogsTimeout(
                timeoutBefore,
                now,
                "ACK response timeout after 30 seconds"
        );
        if (rows > 0) {
            log.warn("Marked {} antenna control command(s) as TIMEOUT", rows);
        }
    }
}
