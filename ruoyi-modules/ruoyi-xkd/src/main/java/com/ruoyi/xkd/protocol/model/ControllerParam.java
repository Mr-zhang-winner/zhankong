package com.ruoyi.xkd.protocol.model;

import lombok.Data;

/**
 * 控制器参数。
 */
@Data
public class ControllerParam {
    private int satId;
    private int valid;
    private long gpsWeek;
    private long gpsSecond;
    private int gpsMicsecond;
    private long sendFreq;
    private long sendBwpFreq;
    private long recvFreq;
    private long recvBwpFreq;
    private int bucDecay;
    private int bdcDecay;
    private int antSwitch;
    private int antPolConfig;
    private int antStatus;
    private int antType;
    private int antRsrp;
    private int antAngle;
}
