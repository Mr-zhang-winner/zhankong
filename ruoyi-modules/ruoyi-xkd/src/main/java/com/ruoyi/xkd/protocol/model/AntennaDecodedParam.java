package com.ruoyi.xkd.protocol.model;

import lombok.Data;

/**
 * 解码后的天线 TLV 参数。
 *
 * <p>协议处理保留三层信息：原始字节、工程值、中文描述。这样既方便前端展示，
 * 也方便告警判断和问题追溯。</p>
 */
@Data
public class AntennaDecodedParam {
    private int key;
    private int len;
    private String name;
    private byte[] rawValue;
    private String rawHex;
    private Object value;
    private String displayValue;
    private Boolean normal;

    public AntennaDecodedParam() {
    }

    public AntennaDecodedParam(int key, int len, String name, byte[] rawValue, String rawHex,
                               Object value, String displayValue, Boolean normal) {
        this.key = key;
        this.len = len;
        this.name = name;
        this.rawValue = rawValue;
        this.rawHex = rawHex;
        this.value = value;
        this.displayValue = displayValue;
        this.normal = normal;
    }

}
