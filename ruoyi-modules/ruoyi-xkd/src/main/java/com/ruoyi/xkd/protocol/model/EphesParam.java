package com.ruoyi.xkd.protocol.model;

import com.ruoyi.xkd.protocol.model.union.DoubleUnion;
import com.ruoyi.xkd.protocol.model.union.U16Union;
import com.ruoyi.xkd.protocol.model.union.U32Union;
import com.ruoyi.xkd.protocol.model.union.U8Union;
import lombok.Data;

/**
 * 星历参数，支持最多 20 个历元点。
 */
@Data
public class EphesParam {
    private static final int MAX_POINTS = 20;

    private U16Union satId;
    private U16Union dataNum;
    private U8Union curTotalNum;
    private U32Union[] gpsWeek;
    private U32Union[] gpsSecond;
    private DoubleUnion[] wgs84X;
    private DoubleUnion[] wgs84Y;
    private DoubleUnion[] wgs84Z;
    private DoubleUnion wgs84Vx;
    private DoubleUnion wgs84Vy;
    private DoubleUnion wgs84Vz;
    private U32Union dataSeq;
    private int getWeekOffsetOk;
    private int weekOffsetT;

    public EphesParam() {
        this.satId = new U16Union();
        this.dataNum = new U16Union();
        this.curTotalNum = new U8Union();
        this.gpsWeek = new U32Union[MAX_POINTS];
        this.gpsSecond = new U32Union[MAX_POINTS];
        this.wgs84X = new DoubleUnion[MAX_POINTS];
        this.wgs84Y = new DoubleUnion[MAX_POINTS];
        this.wgs84Z = new DoubleUnion[MAX_POINTS];
        this.wgs84Vx = new DoubleUnion();
        this.wgs84Vy = new DoubleUnion();
        this.wgs84Vz = new DoubleUnion();
        this.dataSeq = new U32Union();

        for (int i = 0; i < MAX_POINTS; i++) {
            this.gpsWeek[i] = new U32Union();
            this.gpsSecond[i] = new U32Union();
            this.wgs84X[i] = new DoubleUnion();
            this.wgs84Y[i] = new DoubleUnion();
            this.wgs84Z[i] = new DoubleUnion();
        }
    }
}
