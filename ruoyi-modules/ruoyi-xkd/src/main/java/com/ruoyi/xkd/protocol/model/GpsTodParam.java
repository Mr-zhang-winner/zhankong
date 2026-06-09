package com.ruoyi.xkd.protocol.model;

import com.ruoyi.xkd.protocol.model.union.S32Union;
import com.ruoyi.xkd.protocol.model.union.U16Union;
import com.ruoyi.xkd.protocol.model.union.U32Union;
import lombok.Data;

/**
 * GPS 时间和位置参数。
 */
@Data
public class GpsTodParam {
    private U16Union year;
    private int month;
    private int day;
    private U32Union utcSecond;
    private S32Union longitude;
    private S32Union latitude;
    private S32Union altitude;
    private S32Union ve;
    private S32Union vn;
    private S32Union vu;

    public GpsTodParam() {
        this.year = new U16Union();
        this.utcSecond = new U32Union();
        this.longitude = new S32Union();
        this.latitude = new S32Union();
        this.altitude = new S32Union();
        this.ve = new S32Union();
        this.vn = new S32Union();
        this.vu = new S32Union();
    }
}
