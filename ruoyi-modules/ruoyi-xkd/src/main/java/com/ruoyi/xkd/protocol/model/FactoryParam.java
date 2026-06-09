package com.ruoyi.xkd.protocol.model;

import lombok.Data;

/**
 * 出厂参数。
 */
@Data
public class FactoryParam {
    /** 厂家代码，87H 响应中 00H 关键字对应的值。 */
    private String manufacturerCode;

    /** 设备名称。 */
    private String strDeviceName;

    /** 设备制造商。 */
    private String strDeviceOem;

    /** 设备序列号。 */
    private String strDeviceSn;

    /** 生产日期，格式通常为 YYYYMMDD。 */
    private String strDeviceDate;

    /** 软件版本号。 */
    private String strSoftVersion;

    /** 设备信息有效性标识，0=无效，1=有效。 */
    private int deviceInfoValid;
}
