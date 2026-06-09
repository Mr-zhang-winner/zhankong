package com.ruoyi.xkd.protocol.model;

import lombok.Data;

/**
 * 惯导姿态和角速度参数。
 */
@Data
public class InsParam {
    private int heading;
    private int pitch;
    private int roll;
    private int wx;
    private int wy;
    private int wz;
}
