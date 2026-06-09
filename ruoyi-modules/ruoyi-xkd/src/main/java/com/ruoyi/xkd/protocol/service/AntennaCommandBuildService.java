package com.ruoyi.xkd.protocol.service;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.ruoyi.xkd.protocol.codec.AntennaParamCodec;
import com.ruoyi.xkd.protocol.codec.ByteCodec;
import com.ruoyi.xkd.protocol.constants.AntennaProtocolConstants;

@Service
public class AntennaCommandBuildService {
    private final AntennaParamCodec paramCodec;

    public AntennaCommandBuildService(AntennaParamCodec paramCodec) {
        this.paramCodec = paramCodec;
    }

    public byte[] buildSetPayload(Map<String, Object> body) {
        Object params = body.get("params");
        if (params instanceof Map) {
            return buildSetPayloadFromMap(toMap(params, "params"));
        }
        if (params instanceof List) {
            return buildSetPayloadFromList((List<?>) params);
        }
        return buildSetPayloadFromMap(body);
    }

    private byte[] buildSetPayloadFromMap(Map<String, Object> body) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        append(out, body, "antMode", value -> buildSetAntModePayload(toInt(value)));
        append(out, body, "txFreq", value -> buildSetTxFreqPayload(toLong(value)));
        append(out, body, "rxFreq", value -> buildSetRxFreqPayload(toLong(value)));
        append(out, body, "txBwpFreq", value -> buildSetTxBwpFreqPayload(toLong(value)));
        append(out, body, "rxBwpFreq", value -> buildSetRxBwpFreqPayload(toLong(value)));
        append(out, body, "bucDecay", value -> buildSetBucDecayPayload(toDouble(value)));
        append(out, body, "bdcDecay", value -> buildSetBdcDecayPayload(toDouble(value)));
        append(out, body, "cBucDecay", value -> buildSetCBucDecayPayload(toDouble(value)));
        append(out, body, "cBdcDecay", value -> buildSetCBdcDecayPayload(toDouble(value)));
        append(out, body, "polConfig", value -> buildSetPolConfigPayload(toInt(value)));
        append(out, body, "rsrp", value -> buildSetRsrpPayload(toDouble(value)));
        append(out, body, "referenceSignalPower", value -> buildSetRsrpPayload(toDouble(value)));
        append(out, body, "txPol", value -> buildSetTxPolPayload(toInt(value)));
        append(out, body, "rxPol", value -> buildSetRxPolPayload(toInt(value)));
        append(out, body, "satNo", value -> buildSetSatNoPayload(toInt(value)));
        append(out, body, "cTxFreq", value -> buildSetCTxFreqPayload(toLong(value)));
        append(out, body, "cRxFreq", value -> buildSetCRxFreqPayload(toLong(value)));
        append(out, body, "beaconFreq10KHz", value -> buildSetBeaconFreqPayload(toLong(value)));
        append(out, body, "manualOperation", value -> buildManualOperationPayload(toInt(value)));
        append(out, body, "netStatus", value -> buildSetNetStatusPayload(toInt(value)));

        append(out, body, "antSwitch", value -> {
            Map<String, Object> map = toMap(value, "antSwitch");
            return buildAntSwitchPayload(toInt(map.get("tx")), toInt(map.get("rx")), toInt(map.get("follow")));
        });
        append(out, body, "cAntSwitch", value -> {
            Map<String, Object> map = toMap(value, "cAntSwitch");
            return buildCAntSwitchPayload(toInt(map.get("tx")), toInt(map.get("rx")), toInt(map.get("follow")));
        });
        append(out, body, "changeSat", value -> {
            Map<String, Object> map = toMap(value, "changeSat");
            return buildChangeSatPayload(toInt(map.get("satNo")), toInt(map.get("valid")),
                    toInt(map.get("startChange")), toLong(map.get("gpsWeek")),
                    toLong(map.get("gpsSecond")), toInt(map.get("gpsMillisecond")));
        });
        append(out, body, "attitude", value -> {
            Map<String, Object> map = toMap(value, "attitude");
            return buildAnglePayload(toDouble(map.get("azimuth")), toDouble(map.get("elevation")));
        });
        append(out, body, "manualPosition", value -> {
            Map<String, Object> map = toMap(value, "manualPosition");
            return buildManualPositionPayload(toDouble(map.get("longitude")),
                    toDouble(map.get("latitude")), toInt(map.get("altitudeMeter")));
        });
        append(out, body, "satelliteLongitude", value -> {
            Map<String, Object> map = toMap(value, "satelliteLongitude");
            return buildSetSatelliteLongitudePayload(toInt(map.get("eastWest")), toDouble(map.get("longitude")));
        });

        byte[] payload = out.toByteArray();
        if (payload.length == 0) {
            throw new IllegalArgumentException("参数设置命令至少需要包含一个可设置字段");
        }
        return payload;
    }

    private byte[] buildSetPayloadFromList(List<?> params) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Object item : params) {
            Map<String, Object> map = toMap(item, "params[]");
            String field = stringValue(firstPresent(map, "field", "name", "param"));
            if (field == null || field.isEmpty()) {
                throw new IllegalArgumentException("params[] 必须包含 field/name/param 字段");
            }
            Object value = map.containsKey("value") ? map.get("value") : map.get("params");
            appendSingle(out, field, value);
        }

        byte[] payload = out.toByteArray();
        if (payload.length == 0) {
            throw new IllegalArgumentException("参数设置命令至少需要包含一个可设置字段");
        }
        return payload;
    }

    public byte[] buildSetTxFreqPayload(long freqMHz) {
        return paramCodec.encodeU32(AntennaProtocolConstants.SetKey.SEND_FREQ, freqMHz);
    }

    public byte[] buildSetAntModePayload(int antMode) {
        return paramCodec.encodeU8(AntennaProtocolConstants.SetKey.ANT_MODE, antMode);
    }

    public byte[] buildSetRxFreqPayload(long freqMHz) {
        return paramCodec.encodeU32(AntennaProtocolConstants.SetKey.RECV_FREQ, freqMHz);
    }

    public byte[] buildSetTxBwpFreqPayload(long freqMHz) {
        return paramCodec.encodeU32(AntennaProtocolConstants.SetKey.SBWP_FREQ, freqMHz);
    }

    public byte[] buildSetRxBwpFreqPayload(long freqMHz) {
        return paramCodec.encodeU32(AntennaProtocolConstants.SetKey.RBWP_FREQ, freqMHz);
    }

    public byte[] buildSetBucDecayPayload(double decay) {
        return paramCodec.encodeU16(AntennaProtocolConstants.SetKey.BUC_DECAY, scaled(decay, 100));
    }

    public byte[] buildSetBdcDecayPayload(double decay) {
        return paramCodec.encodeU16(AntennaProtocolConstants.SetKey.BDC_DECAY, scaled(decay, 100));
    }

    public byte[] buildSetCBucDecayPayload(double decay) {
        return paramCodec.encodeU16(AntennaProtocolConstants.SetKey.CBUC_DECAY, scaled(decay, 100));
    }

    public byte[] buildSetCBdcDecayPayload(double decay) {
        return paramCodec.encodeU16(AntennaProtocolConstants.SetKey.CBDC_DECAY, scaled(decay, 100));
    }

    public byte[] buildSetPolConfigPayload(int polConfig) {
        return paramCodec.encodeU8(AntennaProtocolConstants.SetKey.POL_CONFIG, polConfig);
    }

    public byte[] buildSetRsrpPayload(double rsrp) {
        return paramCodec.encodeS16(AntennaProtocolConstants.SetKey.ANT_RSRP, scaled(rsrp, 10));
    }

    public byte[] buildSetTxPolPayload(int txPol) {
        return paramCodec.encodeU8(AntennaProtocolConstants.SetKey.ANT_TX_POL, txPol);
    }

    public byte[] buildSetRxPolPayload(int rxPol) {
        return paramCodec.encodeU8(AntennaProtocolConstants.SetKey.ANT_RX_POL, rxPol);
    }

    public byte[] buildSetSatNoPayload(int satNo) {
        return paramCodec.encodeU16(AntennaProtocolConstants.SetKey.SAT_NO, satNo);
    }

    public byte[] buildAntSwitchPayload(int swTx, int swRx, int swFollow) {
        int value = 0;
        value |= normalizeSwitch(swTx);
        value |= normalizeSwitch(swRx) << 2;
        value |= normalizeSwitch(swFollow) << 4;
        return paramCodec.encodeU8(AntennaProtocolConstants.SetKey.ANT_SWITCH, value);
    }

    public byte[] buildCAntSwitchPayload(int swTx, int swRx, int swFollow) {
        int value = 0;
        value |= normalizeSwitch(swTx);
        value |= normalizeSwitch(swRx) << 2;
        value |= normalizeSwitch(swFollow) << 4;
        return paramCodec.encodeU8(AntennaProtocolConstants.SetKey.CANT_SWITCH, value);
    }

    public byte[] buildSetCTxFreqPayload(long freqMHz) {
        return paramCodec.encodeU32(AntennaProtocolConstants.SetKey.CANT_SEND_FREQ, freqMHz);
    }

    public byte[] buildSetCRxFreqPayload(long freqMHz) {
        return paramCodec.encodeU32(AntennaProtocolConstants.SetKey.CANT_RECV_FREQ, freqMHz);
    }

    public byte[] buildSetBeaconFreqPayload(long freq10KHz) {
        byte[] value = new byte[8];
        System.arraycopy(ByteCodec.u32(freq10KHz), 0, value, 4, 4);
        return paramCodec.encodeParam(AntennaProtocolConstants.SetKey.BEACON_FREQ, value);
    }

    public byte[] buildManualOperationPayload(int operationCode) {
        return paramCodec.encodeU16(AntennaProtocolConstants.SetKey.MANUAL_OPERATION, operationCode);
    }

    public byte[] buildChangeSatPayload(int satNo, int valid, int startChange,
                                        long gpsWeek, long gpsSecond, int gpsMillisecond) {
        byte[] value = new byte[14];
        System.arraycopy(ByteCodec.u16(satNo), 0, value, 0, 2);
        value[2] = (byte) (valid & 0xFF);
        value[3] = (byte) (startChange & 0xFF);
        System.arraycopy(ByteCodec.u32(gpsWeek), 0, value, 4, 4);
        System.arraycopy(ByteCodec.u32(gpsSecond), 0, value, 8, 4);
        System.arraycopy(ByteCodec.u16(gpsMillisecond), 0, value, 12, 2);
        return paramCodec.encodeParam(AntennaProtocolConstants.SetKey.CHANGE_SAT, value);
    }

    public byte[] buildAnglePayload(double azimuth, double elevation) {
        int az = scaled(azimuth, 100);
        int el = scaled(elevation, 100);
        byte[] value = new byte[4];
        System.arraycopy(ByteCodec.u16(az), 0, value, 0, 2);
        System.arraycopy(ByteCodec.i16(el), 0, value, 2, 2);
        return paramCodec.encodeParam(AntennaProtocolConstants.SetKey.ANT_ANGLE, value);
    }

    public byte[] buildManualPositionPayload(double longitude, double latitude, int altitudeMeter) {
        byte[] value = new byte[6];
        System.arraycopy(ByteCodec.i16(signed16(scaled(longitude, 10), "longitude")), 0, value, 0, 2);
        System.arraycopy(ByteCodec.i16(signed16(scaled(latitude, 10), "latitude")), 0, value, 2, 2);
        System.arraycopy(ByteCodec.i16(signed16(altitudeMeter, "altitude")), 0, value, 4, 2);
        return paramCodec.encodeParam(AntennaProtocolConstants.SetKey.SET_LATLNB, value);
    }

    public byte[] buildSetSatelliteLongitudePayload(int eastWest, double longitude) {
        if (eastWest != 0 && eastWest != 1) {
            throw new IllegalArgumentException("eastWest 只能为 0(东经) 或 1(西经)");
        }
        byte[] value = new byte[3];
        value[0] = (byte) (eastWest & 0xFF);
        System.arraycopy(ByteCodec.u16(scaled(Math.abs(longitude), 10)), 0, value, 1, 2);
        return paramCodec.encodeParam(AntennaProtocolConstants.SetKey.SET_SAT_LNG, value);
    }

    public byte[] buildSetNetStatusPayload(int netStatus) {
        return paramCodec.encodeU16(AntennaProtocolConstants.SetKey.NET_STATUS, netStatus);
    }

    public byte[] buildQueryPayload() {
        return new byte[0];
    }

    public byte[] buildFactoryQueryPayload() {
        return new byte[0];
    }

    public byte[] buildBroadcastSearchPayload() {
        return new byte[0];
    }

    private int scaled(double value, int factor) {
        return (int) Math.round(value * factor);
    }

    private void append(ByteArrayOutputStream out, Map<String, Object> body, String field, PayloadBuilder builder) {
        Object value = body.get(field);
        if (value == null) {
            return;
        }
        byte[] payload = builder.build(value);
        out.write(payload, 0, payload.length);
    }

    private void appendSingle(ByteArrayOutputStream out, String field, Object value) {
        ByteArrayOutputStream single = new ByteArrayOutputStream();
        Map<String, Object> body = java.util.Collections.singletonMap(field, value);
        byte[] payload = buildSetPayloadFromMap(body);
        single.write(payload, 0, payload.length);
        out.write(single.toByteArray(), 0, single.size());
    }

    private Object firstPresent(Map<String, Object> map, String... fields) {
        for (String field : fields) {
            if (map.containsKey(field)) {
                return map.get(field);
            }
        }
        return null;
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toMap(Object value, String fieldName) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        throw new IllegalArgumentException(fieldName + " 必须是对象结构");
    }

    private int toInt(Object value) {
        if (value == null) {
            throw new IllegalArgumentException("参数值不能为空");
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }

    private long toLong(Object value) {
        if (value == null) {
            throw new IllegalArgumentException("参数值不能为空");
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    private double toDouble(Object value) {
        if (value == null) {
            throw new IllegalArgumentException("参数值不能为空");
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return Double.parseDouble(String.valueOf(value));
    }

    private int normalizeSwitch(int value) {
        if (value == 0) {
            return 0x02;
        }
        if (value == 1) {
            return 0x03;
        }
        return value & 0x03;
    }

    private int signed16(int value, String fieldName) {
        if (value < Short.MIN_VALUE || value > Short.MAX_VALUE) {
            throw new IllegalArgumentException(fieldName + " 超出 S16 范围：" + value);
        }
        return value;
    }

    private interface PayloadBuilder {
        byte[] build(Object value);
    }
}
