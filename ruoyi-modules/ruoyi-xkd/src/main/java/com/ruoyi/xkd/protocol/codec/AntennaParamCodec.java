package com.ruoyi.xkd.protocol.codec;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.ruoyi.xkd.protocol.constants.AntennaProtocolConstants;
import com.ruoyi.xkd.protocol.model.AntennaDecodedParam;
import com.ruoyi.xkd.protocol.model.AntennaParam;
import com.ruoyi.xkd.protocol.model.EphesParam;
import com.ruoyi.xkd.protocol.model.FactoryParam;

@Component
public class AntennaParamCodec {
    private static final BigDecimal TEN = BigDecimal.valueOf(10);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public byte[] encodeParams(List<AntennaParam> params) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (AntennaParam param : params) {
            if (param.getValue() == null) {
                throw new IllegalArgumentException("参数 value 不能为空，key=" + toKeyHex(param.getKey()));
            }
            if (param.getLen() != param.getValue().length) {
                throw new IllegalArgumentException("参数 len 与 value.length 不一致，key=" + toKeyHex(param.getKey()));
            }
            out.write(param.getKey() & 0xFF);
            out.write(param.getLen() & 0xFF);
            out.write(param.getValue(), 0, param.getValue().length);
        }
        return out.toByteArray();
    }

    public byte[] encodeParam(int key, byte[] value) {
        if (value == null) {
            throw new IllegalArgumentException("参数 value 不能为空，key=" + toKeyHex(key));
        }
        return encodeParams(Arrays.asList(new AntennaParam(key, value.length, value)));
    }

    public byte[] encodeU8(int key, int value) {
        return encodeParam(key, new byte[] {(byte) (value & 0xFF)});
    }

    public byte[] encodeU16(int key, int value) {
        return encodeParam(key, ByteCodec.u16(value));
    }

    public byte[] encodeS16(int key, int value) {
        return encodeParam(key, ByteCodec.i16(value));
    }

    public byte[] encodeU32(int key, long value) {
        return encodeParam(key, ByteCodec.u32(value));
    }

    public List<AntennaParam> decodeParams(byte[] payload) {
        List<AntennaParam> params = new ArrayList<>();
        if (payload == null || payload.length == 0) {
            return params;
        }

        int index = 0;
        while (index + 2 <= payload.length) {
            int key = payload[index] & 0xFF;
            int len = payload[index + 1] & 0xFF;
            if (index + 2 + len > payload.length) {
                throw new IllegalArgumentException("参数长度越界，key=" + toKeyHex(key) + ", len=" + len);
            }
            byte[] value = Arrays.copyOfRange(payload, index + 2, index + 2 + len);
            params.add(new AntennaParam(key, len, value));
            index += 2 + len;
        }

        if (index != payload.length) {
            throw new IllegalArgumentException("TLV 参数体存在尾部残留字节，offset=" + index);
        }
        return params;
    }

    /**
     * 83H 查询响应参数解析。此上下文中 00H 是“天线模式”。
     */
    public Map<Integer, AntennaDecodedParam> decodeQueryParam(byte[] payload) {
        Map<Integer, AntennaDecodedParam> result = new LinkedHashMap<>();
        for (AntennaParam param : decodeParams(payload)) {
            result.put(param.getKey(), decodeQueryParam(param.getKey(), param.getLen(), param.getValue()));
        }
        return result;
    }

    public Map<String, Object> toWorkParams(Map<Integer, AntennaDecodedParam> params) {
        Map<String, Object> workParams = new LinkedHashMap<>();
        for (AntennaDecodedParam param : params.values()) {
            String field = fieldName(param.getKey());
            if (field == null) {
                field = "param_" + toKeyHex(param.getKey());
            }
            workParams.put(field, param.getValue());
            workParams.put(field + "Text", param.getDisplayValue());
            workParams.put(field + "RawHex", param.getRawHex());
        }
        return workParams;
    }

    private AntennaDecodedParam decodeQueryParam(int key, int len, byte[] value) {
        switch (key) {
            case AntennaProtocolConstants.KEY_ANT_MODE:
                return enumU8Param(key, len, value, "天线模式", mapOf(0x00, "关闭", 0x01, "展开"));
            case AntennaProtocolConstants.KEY_SEND_FREQ:
                return u32Param(key, len, value, "KA发射频率", "MHz");
            case AntennaProtocolConstants.KEY_SBWP_FREQ:
                return u32Param(key, len, value, "发射BWP中心频率", "MHz");
            case AntennaProtocolConstants.KEY_RECV_FREQ:
                return u32Param(key, len, value, "KA接收频率", "MHz");
            case AntennaProtocolConstants.KEY_RBWP_FREQ:
                return u32Param(key, len, value, "接收BWP中心频率", "MHz");
            case AntennaProtocolConstants.KEY_BUC_DECAY:
                return scaledU16Param(key, len, value, "KA-BUC衰减", HUNDRED, "dB");
            case AntennaProtocolConstants.KEY_BDC_DECAY:
                return scaledU16Param(key, len, value, "KA-BDC衰减", HUNDRED, "dB");
            case AntennaProtocolConstants.KEY_ANT_SWITCH:
                return switchParam(key, len, value, "KA天线开关");
            case AntennaProtocolConstants.KEY_POL_CONFIG:
                return polarityParam(key, len, value, "接收极化信息配置");
            case AntennaProtocolConstants.KEY_ANT_STATUS:
                return bitStatusParam(key, len, value, "相控阵状态", phaseArrayStatusNames());
            case AntennaProtocolConstants.KEY_ANT_TYPE:
                return antennaTypeParam(key, len, value);
            case AntennaProtocolConstants.KEY_ANT_RSRP:
                return scaledS16Param(key, len, value, "参考信号功率", TEN, "dBm");
            case AntennaProtocolConstants.KEY_ANT_ANGLE:
                return attitudeParam(key, len, value);
            case AntennaProtocolConstants.KEY_ANT_PAR_STATUS:
                return bitStatusParam(key, len, value, "抛物面状态", parabolaStatusNames());
            case AntennaProtocolConstants.KEY_ANT_TX_POL:
                return polarityParam(key, len, value, "发射极化信息配置");
            case AntennaProtocolConstants.KEY_ANT_RX_POL:
                return polarityParam(key, len, value, "接收极化设置");
            case AntennaProtocolConstants.KEY_SAT_NO:
                return u16Param(key, len, value, "卫星号", "");
            case AntennaProtocolConstants.KEY_ANT_TEMP:
                return scaledS16Param(key, len, value, "天线温度", HUNDRED, "℃");
            case AntennaProtocolConstants.QueryKey.BEACON_FREQ:
                return u32Param(key, len, value, "信标频率设置值", "10KHz");
            case AntennaProtocolConstants.KEY_POL_MODE:
                return enumU8Param(key, len, value, "极化配置方式", mapOf(0x00, "手动配置", 0x01, "自动配置"));
            case AntennaProtocolConstants.KEY_ACU_STATUS:
                return bitStatusParam(key, len, value, "抛物面ACU状态", acuStatusNames());
            case AntennaProtocolConstants.KEY_RF_STATUS:
                return bitStatusParam(key, len, value, "抛物面射频单元状态", rfStatusNames());
            case AntennaProtocolConstants.KEY_BEACON_STATUS:
                return bitStatusParam(key, len, value, "抛物面信标接收机状态", beaconStatusNames());
            case AntennaProtocolConstants.KEY_KABUC_POWER:
                return scaledS16Param(key, len, value, "KA功放发射输出功率", TEN, "dBm");
            case AntennaProtocolConstants.KEY_KABUC_TEMP:
                return scaledS16Param(key, len, value, "KA功放温度", TEN, "℃");
            case AntennaProtocolConstants.KEY_KABUC_UP_LOCAL:
                return u32Param(key, len, value, "KA上行本振频率", "MHz");
            case AntennaProtocolConstants.KEY_KABUC_DOWN_LOCAL:
                return u32Param(key, len, value, "KA下行本振频率", "MHz");
            case AntennaProtocolConstants.KEY_CBUC_DECAY_QUERY:
                return scaledU16Param(key, len, value, "C-BUC衰减", HUNDRED, "dB");
            case AntennaProtocolConstants.KEY_CBDC_DECAY_QUERY:
                return scaledU16Param(key, len, value, "C-BDC衰减", HUNDRED, "dB");
            case AntennaProtocolConstants.KEY_CANT_SWITCH_QUERY:
                return switchParam(key, len, value, "C天线开关");
            case AntennaProtocolConstants.KEY_CBUC_POWER:
                return scaledS16Param(key, len, value, "C功放发射输出功率", TEN, "dBm");
            case AntennaProtocolConstants.KEY_CBUC_TEMP:
                return scaledS16Param(key, len, value, "C功放温度", TEN, "℃");
            case AntennaProtocolConstants.KEY_CANT_POWER_SWITCH:
                return enumU8Param(key, len, value, "C功放开关状态", mapOf(0x00, "功放开", 0x01, "功放关"));
            case AntennaProtocolConstants.KEY_CANT_FAULT:
                return faultU32Param(key, len, value, "C功放故障状态");
            case AntennaProtocolConstants.KEY_CANT_SEND_FREQ:
                return u32Param(key, len, value, "C发射频率", "MHz");
            case AntennaProtocolConstants.KEY_CANT_RECV_FREQ:
                return u32Param(key, len, value, "C接收频率", "MHz");
            case AntennaProtocolConstants.KEY_CPOWER_VERSION:
                return stringParam(key, len, value, "C功放版本号");
            case AntennaProtocolConstants.KEY_BEACON_RSRP:
                return scaledS32Param(key, len, value, "信标接收信号强度", HUNDRED, "dBm");
            case AntennaProtocolConstants.KEY_BEACON_FREQ_QUERY:
                return u32Param(key, len, value, "信标频率", "10KHz");
            case AntennaProtocolConstants.KEY_BEACON_SNR:
                return scaledS32Param(key, len, value, "信标信噪比", HUNDRED, "dBc/Hz");
            case AntennaProtocolConstants.KEY_ANT_WORK_STATUS:
                return workStatusParam(key, len, value);
            case AntennaProtocolConstants.KEY_LOCK_STATUS:
                return lockStatusParam(key, len, value);
            case AntennaProtocolConstants.KEY_TOD:
                return stringParam(key, len, value, "TOD");
            case AntennaProtocolConstants.KEY_ANT_CAP:
                return capabilityParam(key, len, value);
            case AntennaProtocolConstants.KEY_SEND_GAIN:
                return u8Param(key, len, value, "发送通道增益", "dB");
            case AntennaProtocolConstants.KEY_BUC_RANGE:
                return scaledU8Param(key, len, value, "BUC衰减动态范围", BigDecimal.valueOf(2), "dB");
            case AntennaProtocolConstants.KEY_RECV_GAIN:
                return u8Param(key, len, value, "接收通道增益", "dB");
            case AntennaProtocolConstants.KEY_BDC_RANGE:
                return scaledU8Param(key, len, value, "BDC衰减动态范围", BigDecimal.valueOf(2), "dB");
            case AntennaProtocolConstants.QueryKey.NET_STATUS:
                return rawParam(key, len, value, "网络状态");
            default:
                if (isQueryFactoryTextKey(key)) {
                    return stringParam(key, len, value, factoryTextName(key));
                }
                return rawParam(key, len, value, "未知参数");
        }
    }

    /**
     * 84H 主动上报解析。
     *
     * <p>v2.0 文档和 host_protocol.c 中的主动上报不完全是 TLV：
     * 既可能是 83 01 01 这类固定短报文，也可能是 82 20 + 32 字节 TOD/位置结构。
     * 因此这里先解析已知固定结构，最后再兼容 TLV 形式。</p>
     */
    public Map<String, Object> decodeReportParam(byte[] payload) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (payload == null || payload.length == 0) {
            return result;
        }

        int first = payload[0] & 0xFF;
        result.put("reportType", toKeyHex(first));

        if (first == AntennaProtocolConstants.CMD_QUERY_ACK && payload.length >= 3) {
            result.put("reportTypeText", "查询响应类主动上报");
            result.put("payloadLength", payload[1] & 0xFF);
            result.put("reachStartTrack", (payload[2] & 0xFF) != 0);
            result.put("reachStartTrackText", (payload[2] & 0xFF) != 0 ? "到达起跟位置" : "未到达起跟位置");
            return result;
        }

        if (first == AntennaProtocolConstants.CMD_QUERY && payload.length >= 34 && (payload[1] & 0xFF) == 32) {
            result.put("reportTypeText", "TOD/位置主动上报");
            result.put("payloadLength", payload[1] & 0xFF);
            result.put("tod", decodeGpsTod(payload, 2));
            return result;
        }

        if (first == AntennaProtocolConstants.ReportKey.SELF_CHECK_READY && payload.length >= 2) {
            int selfCheck = payload[1] & 0xFF;
            result.put("reportTypeText", "自检/TOD主动上报");
            result.put("selfCheckReady", selfCheck);
            result.put("selfCheckReadyText", selfCheck == 0 ? "自检成功" : "自检异常(" + selfCheck + ")");
            if (payload.length >= 35 && (payload[2] & 0xFF) == AntennaProtocolConstants.ReportKey.TOD) {
                result.put("tod", decodeGpsTod(payload, 3));
            }
            return result;
        }

        try {
            Map<String, Object> tlv = new LinkedHashMap<>();
            for (AntennaParam param : decodeParams(payload)) {
                int key = param.getKey();
                byte[] value = param.getValue();
                switch (key) {
                    case AntennaProtocolConstants.ReportKey.SELF_CHECK_READY:
                        int selfCheck = value.length > 0 ? value[0] & 0xFF : -1;
                        tlv.put("selfCheckReady", selfCheck);
                        tlv.put("selfCheckReadyText", selfCheck == 0 ? "自检成功" : "自检异常(" + selfCheck + ")");
                        break;
                    case AntennaProtocolConstants.ReportKey.TOD:
                        tlv.put("todRawHex", ByteCodec.toHex(value));
                        if (value.length >= 32) {
                            tlv.put("tod", decodeGpsTod(value, 0));
                        }
                        break;
                    case AntennaProtocolConstants.ReportKey.PARABOLA_REACH:
                        tlv.put("reachStartTrack", true);
                        tlv.put("reachStartTrackText", "到达起跟位置");
                        break;
                    default:
                        tlv.put("report_" + toKeyHex(key), ByteCodec.toHex(value));
                        break;
                }
            }
            result.put("reportTypeText", "TLV主动上报");
            result.putAll(tlv);
            return result;
        } catch (IllegalArgumentException ex) {
            result.put("reportTypeText", "未知主动上报");
            result.put("rawHex", ByteCodec.toHex(payload));
            result.put("parseError", ex.getMessage());
            return result;
        }
    }

    /**
     * 87H 出厂查询响应解析。此上下文中 00H 是厂家代码。
     */
    public FactoryParam decodeFactoryParam(byte[] payload) {
        FactoryParam factory = new FactoryParam();
        if (payload == null || payload.length == 0) {
            return factory;
        }

        for (AntennaParam param : decodeParams(payload)) {
            String value = new String(param.getValue(), StandardCharsets.US_ASCII).trim();
            switch (param.getKey()) {
                case AntennaProtocolConstants.FactoryKey.MANUFACTURER_CODE:
                    factory.setManufacturerCode(ByteCodec.toHex(param.getValue()));
                    break;
                case AntennaProtocolConstants.FactoryKey.DEVICE_NAME:
                    factory.setStrDeviceName(value);
                    break;
                case AntennaProtocolConstants.FactoryKey.DEVICE_OEM:
                    factory.setStrDeviceOem(value);
                    break;
                case AntennaProtocolConstants.FactoryKey.DEVICE_SN:
                    factory.setStrDeviceSn(value);
                    break;
                case AntennaProtocolConstants.FactoryKey.DEVICE_DATE:
                    factory.setStrDeviceDate(value);
                    break;
                case AntennaProtocolConstants.FactoryKey.SOFT_VERSION:
                    factory.setStrSoftVersion(value);
                    break;
                default:
                    break;
            }
        }
        factory.setDeviceInfoValid(1);
        return factory;
    }

    public EphesParam decodeEphesParam(byte[] payload) {
        EphesParam ephes = new EphesParam();
        if (payload == null || payload.length < 5) {
            return ephes;
        }

        int offset = 0;
        ephes.getSatId().setBytes(Arrays.copyOfRange(payload, offset, offset + 2));
        offset += 2;
        ephes.getDataNum().setBytes(Arrays.copyOfRange(payload, offset, offset + 2));
        offset += 2;
        ephes.getCurTotalNum().setBytes(Arrays.copyOfRange(payload, offset, offset + 1));
        offset += 1;

        int points = Math.min(ephes.getCurTotalNum().getA(), 20);
        for (int i = 0; i < points && offset + 58 <= payload.length; i++) {
            ephes.getGpsWeek()[i].setBytes(Arrays.copyOfRange(payload, offset, offset + 4));
            offset += 4;
            ephes.getGpsSecond()[i].setBytes(Arrays.copyOfRange(payload, offset, offset + 4));
            offset += 4;
            ephes.getWgs84X()[i].setBytes(Arrays.copyOfRange(payload, offset, offset + 8));
            offset += 8;
            ephes.getWgs84Y()[i].setBytes(Arrays.copyOfRange(payload, offset, offset + 8));
            offset += 8;
            ephes.getWgs84Z()[i].setBytes(Arrays.copyOfRange(payload, offset, offset + 8));
            offset += 8;
            ephes.getWgs84Vx().setBytes(Arrays.copyOfRange(payload, offset, offset + 8));
            offset += 8;
            ephes.getWgs84Vy().setBytes(Arrays.copyOfRange(payload, offset, offset + 8));
            offset += 8;
            ephes.getWgs84Vz().setBytes(Arrays.copyOfRange(payload, offset, offset + 8));
            offset += 8;
            ephes.getDataSeq().setBytes(new byte[] {0, 0, payload[offset], payload[offset + 1]});
            offset += 2;
        }
        return ephes;
    }

    private AntennaDecodedParam rawParam(int key, int len, byte[] raw, String name) {
        String rawHex = ByteCodec.toHex(raw);
        return new AntennaDecodedParam(key, len, name, raw, rawHex, rawHex, rawHex, null);
    }

    private AntennaDecodedParam u8Param(int key, int len, byte[] raw, String name, String unit) {
        requireLen(key, len, raw, 1);
        int value = raw[0] & 0xFF;
        return decoded(key, len, raw, name, value, withUnit(value, unit), null);
    }

    private AntennaDecodedParam u16Param(int key, int len, byte[] raw, String name, String unit) {
        requireLen(key, len, raw, 2);
        int value = ByteCodec.readU16(raw, 0);
        return decoded(key, len, raw, name, value, withUnit(value, unit), null);
    }

    private AntennaDecodedParam u32Param(int key, int len, byte[] raw, String name, String unit) {
        requireLen(key, len, raw, 4);
        long value = ByteCodec.readU32(raw, 0);
        return decoded(key, len, raw, name, value, withUnit(value, unit), null);
    }

    private AntennaDecodedParam scaledU8Param(int key, int len, byte[] raw, String name, BigDecimal divisor, String unit) {
        requireLen(key, len, raw, 1);
        int rawValue = raw[0] & 0xFF;
        BigDecimal value = BigDecimal.valueOf(rawValue).divide(divisor);
        return decoded(key, len, raw, name, value, value.toPlainString() + unit, null);
    }

    private AntennaDecodedParam scaledU16Param(int key, int len, byte[] raw, String name, BigDecimal divisor, String unit) {
        requireLen(key, len, raw, 2);
        int rawValue = ByteCodec.readU16(raw, 0);
        BigDecimal value = BigDecimal.valueOf(rawValue).divide(divisor);
        return decoded(key, len, raw, name, value, value.toPlainString() + unit, null);
    }

    private AntennaDecodedParam scaledS16Param(int key, int len, byte[] raw, String name, BigDecimal divisor, String unit) {
        requireLen(key, len, raw, 2);
        int rawValue = (short) ByteCodec.readU16(raw, 0);
        BigDecimal value = BigDecimal.valueOf(rawValue).divide(divisor);
        return decoded(key, len, raw, name, value, value.toPlainString() + unit, null);
    }

    private AntennaDecodedParam scaledS32Param(int key, int len, byte[] raw, String name, BigDecimal divisor, String unit) {
        requireLen(key, len, raw, 4);
        int rawValue = (int) ByteCodec.readU32(raw, 0);
        BigDecimal value = BigDecimal.valueOf(rawValue).divide(divisor);
        return decoded(key, len, raw, name, value, value.toPlainString() + unit, null);
    }

    private AntennaDecodedParam polarityParam(int key, int len, byte[] raw, String name) {
        return enumU8Param(key, len, raw, name, mapOf(
                0x00, "左旋圆极化",
                0x01, "右旋圆极化",
                0x02, "水平线极化",
                0x03, "垂直线极化"));
    }

    private AntennaDecodedParam enumU8Param(int key, int len, byte[] raw, String name, Map<Integer, String> dict) {
        requireLen(key, len, raw, 1);
        int value = raw[0] & 0xFF;
        String display = dict.get(value);
        if (display == null) {
            display = "未知(" + toKeyHex(value) + ")";
        }
        return decoded(key, len, raw, name, value, display, null);
    }

    private AntennaDecodedParam switchParam(int key, int len, byte[] raw, String name) {
        requireLen(key, len, raw, 1);
        int value = raw[0] & 0xFF;
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("tx", switchState(value & 0x03));
        map.put("rx", switchState((value >> 2) & 0x03));
        map.put("follow", switchState((value >> 4) & 0x03));
        map.put("reserve", (value >> 6) & 0x03);
        String display = "发射:" + map.get("tx") + ", 接收:" + map.get("rx") + ", 跟踪:" + map.get("follow");
        return decoded(key, len, raw, name, map, display, null);
    }

    private AntennaDecodedParam attitudeParam(int key, int len, byte[] raw) {
        requireLen(key, len, raw, 4);
        int azimuthRaw = ByteCodec.readU16(raw, 0);
        int elevationRaw = (short) ByteCodec.readU16(raw, 2);
        BigDecimal azimuth = BigDecimal.valueOf(azimuthRaw).divide(HUNDRED);
        BigDecimal elevation = BigDecimal.valueOf(elevationRaw).divide(HUNDRED);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("azimuthRaw", azimuthRaw);
        map.put("elevationRaw", elevationRaw);
        map.put("azimuth", azimuth);
        map.put("elevation", elevation);
        return decoded(key, len, raw, "天线波束指向角", map,
                "方位角:" + azimuth.toPlainString() + "°, 俯仰角:" + elevation.toPlainString() + "°", null);
    }

    private AntennaDecodedParam antennaTypeParam(int key, int len, byte[] raw) {
        requireLen(key, len, raw, 1);
        int value = raw[0] & 0xFF;
        int typeCode = (value >> 4) & 0x0F;
        int sizeCode = value & 0x0F;
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("raw", value);
        map.put("typeCode", typeCode);
        map.put("type", antennaType(typeCode));
        map.put("sizeCode", sizeCode);
        map.put("size", antennaSize(sizeCode));
        return decoded(key, len, raw, "天线类型", map, map.get("type") + "/" + map.get("size"), null);
    }

    private AntennaDecodedParam bitStatusParam(int key, int len, byte[] raw, String name, Map<Integer, String> bitNames) {
        requireAtLeast(key, len, raw, 2);
        int value = ByteCodec.readU16(raw, 0);
        Map<String, Object> map = new LinkedHashMap<>();
        List<String> alarms = new ArrayList<>();
        for (Map.Entry<Integer, String> entry : bitNames.entrySet()) {
            boolean alarm = ((value >> entry.getKey()) & 0x01) == 1;
            map.put(entry.getValue(), alarm ? "告警" : "正常");
            if (alarm) {
                alarms.add(entry.getValue());
            }
        }
        boolean normal = alarms.isEmpty();
        String display = normal ? "正常" : "告警:" + String.join(",", alarms);
        map.put("raw", value);
        map.put("alarms", alarms);
        return decoded(key, len, raw, name, map, display, normal);
    }

    private AntennaDecodedParam faultU32Param(int key, int len, byte[] raw, String name) {
        requireLen(key, len, raw, 4);
        long value = ByteCodec.readU32(raw, 0);
        boolean normal = value == 0;
        String display = normal ? "正常" : "故障(" + String.format("0x%08X", value) + ")";
        return decoded(key, len, raw, name, value, display, normal);
    }

    private AntennaDecodedParam lockStatusParam(int key, int len, byte[] raw) {
        requireLen(key, len, raw, 1);
        int value = raw[0] & 0xFF;
        String display = value == 0x00 ? "锁定" : value == 0x01 ? "未锁定" : "未知(" + toKeyHex(value) + ")";
        return decoded(key, len, raw, "锁定状态", value, display, value == 0x00);
    }

    private AntennaDecodedParam workStatusParam(int key, int len, byte[] raw) {
        requireLen(key, len, raw, 7);
        int mode = raw[0] & 0xFF;
        BigDecimal azimuth = BigDecimal.valueOf(ByteCodec.readU16(raw, 1)).divide(HUNDRED);
        BigDecimal elevation = BigDecimal.valueOf(ByteCodec.readU16(raw, 3)).divide(HUNDRED);
        BigDecimal polAngle = BigDecimal.valueOf(ByteCodec.readU16(raw, 5)).divide(HUNDRED);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("mode", mode);
        map.put("modeText", workMode(mode));
        map.put("azimuth", azimuth);
        map.put("elevation", elevation);
        map.put("polarizationAngle", polAngle);
        String display = map.get("modeText") + ", 方位角:" + azimuth.toPlainString()
                + "°, 俯仰角:" + elevation.toPlainString() + "°, 极化角:" + polAngle.toPlainString() + "°";
        return decoded(key, len, raw, "天线工作状态", map, display, null);
    }

    private AntennaDecodedParam capabilityParam(int key, int len, byte[] raw) {
        if (len == 5) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("eirp", raw[0] & 0xFF);
            map.put("minEirp", raw[1] & 0xFF);
            map.put("gt", (int) raw[2]);
            map.put("minGt", (int) raw[3]);
            map.put("ueMinElevation", raw[4] & 0xFF);
            return decoded(key, len, raw, "天线能力", map,
                    "EIRP:" + map.get("eirp") + "dBW, G/T:" + map.get("gt") + "(0.1dB/K)", null);
        }

        if (len >= 7) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("eirp", raw[0] & 0xFF);
            map.put("minEirp", raw[1] & 0xFF);
            map.put("gtRaw", ByteCodec.readU16(raw, 2));
            map.put("minGtRaw", ByteCodec.readU16(raw, 4));
            map.put("uePitch", raw[6] & 0xFF);
            return decoded(key, len, raw, "天线能力(host_protocol兼容)", map,
                    "EIRP:" + map.get("eirp") + "dBW, G/T(raw):" + map.get("gtRaw"), null);
        }

        return rawParam(key, len, raw, "天线能力(长度异常)");
    }

    private AntennaDecodedParam stringParam(int key, int len, byte[] raw, String name) {
        String value = new String(raw, StandardCharsets.US_ASCII).trim();
        return decoded(key, len, raw, name, value, value, null);
    }

    private Map<String, Object> decodeGpsTod(byte[] raw, int offset) {
        requireAvailable(raw, offset, 32, "TOD/位置主动上报");
        Map<String, Object> map = new LinkedHashMap<>();
        int year = ByteCodec.readU16(raw, offset);
        int month = raw[offset + 2] & 0xFF;
        int day = raw[offset + 3] & 0xFF;
        long utcSecond = ByteCodec.readU32(raw, offset + 4);
        int longitudeRaw = readS32(raw, offset + 8);
        int latitudeRaw = readS32(raw, offset + 12);
        int altitudeRaw = readS32(raw, offset + 16);
        int veRaw = readS32(raw, offset + 20);
        int vnRaw = readS32(raw, offset + 24);
        int vuRaw = readS32(raw, offset + 28);

        map.put("year", year);
        map.put("month", month);
        map.put("day", day);
        map.put("utcSecond", utcSecond);
        map.put("longitudeRaw", longitudeRaw);
        map.put("latitudeRaw", latitudeRaw);
        map.put("altitudeRaw", altitudeRaw);
        map.put("longitude", BigDecimal.valueOf(longitudeRaw).divide(BigDecimal.valueOf(10000000)));
        map.put("latitude", BigDecimal.valueOf(latitudeRaw).divide(BigDecimal.valueOf(10000000)));
        map.put("altitude", BigDecimal.valueOf(altitudeRaw).divide(BigDecimal.valueOf(1000)));
        map.put("veRaw", veRaw);
        map.put("vnRaw", vnRaw);
        map.put("vuRaw", vuRaw);
        return map;
    }

    private int readS32(byte[] raw, int offset) {
        return (int) ByteCodec.readU32(raw, offset);
    }

    private void requireAvailable(byte[] raw, int offset, int expected, String name) {
        if (raw == null || offset < 0 || raw.length - offset < expected) {
            throw new IllegalArgumentException(name + "长度至少需要" + expected + "字节");
        }
    }

    private AntennaDecodedParam decoded(int key, int len, byte[] raw, String name, Object value,
                                        String display, Boolean normal) {
        return new AntennaDecodedParam(key, len, name, raw, ByteCodec.toHex(raw), value, display, normal);
    }

    private void requireLen(int key, int len, byte[] raw, int expected) {
        if (len != expected || raw.length != expected) {
            throw new IllegalArgumentException(nameWithKey(key) + "长度应为" + expected + "字节，实际为" + len);
        }
    }

    private void requireAtLeast(int key, int len, byte[] raw, int expected) {
        if (len < expected || raw.length < expected) {
            throw new IllegalArgumentException(nameWithKey(key) + "长度至少为" + expected + "字节，实际为" + len);
        }
    }

    private String nameWithKey(int key) {
        return toKeyHex(key) + "(" + fieldName(key) + ")";
    }

    private String withUnit(long value, String unit) {
        return unit == null || unit.isEmpty() ? String.valueOf(value) : value + unit;
    }

    private String switchState(int value) {
        if (value == 0x02) {
            return "关闭";
        }
        if (value == 0x03) {
            return "打开";
        }
        return "无效(" + value + ")";
    }

    private String workMode(int value) {
        switch (value) {
            case 0x00:
                return "待机模式";
            case 0x01:
                return "收藏模式";
            case 0x02:
                return "跟踪模式";
            default:
                return "未知模式(" + toKeyHex(value) + ")";
        }
    }

    private String antennaType(int value) {
        switch (value) {
            case 0x00:
                return "相控阵";
            case 0x03:
                return "单抛物面";
            case 0x0F:
                return "双抛物面";
            default:
                return "未知类型(" + value + ")";
        }
    }

    private String antennaSize(int value) {
        switch (value) {
            case 0x00:
                return "0.3m";
            case 0x01:
                return "0.45m";
            case 0x02:
                return "0.6m";
            case 0x03:
                return "0.9m";
            case 0x04:
                return "1.2m";
            case 0x05:
                return "2.4m";
            case 0x06:
                return "3.7mKa";
            case 0x07:
                return "3.7mC";
            case 0x08:
                return "4.5m";
            case 0x09:
                return "1.05m";
            default:
                return "未知口径(" + value + ")";
        }
    }

    private Map<Integer, String> phaseArrayStatusNames() {
        return mapOfBits(
                0, "发射阵面1状态", 1, "发射阵面2状态", 2, "发射阵面3状态", 3, "发射阵面4状态",
                4, "接收阵面1状态", 5, "接收阵面2状态", 6, "接收阵面3状态", 7, "接收阵面4状态",
                8, "BUC状态", 9, "BDC状态", 10, "过温告警", 11, "惯导告警");
    }

    private Map<Integer, String> parabolaStatusNames() {
        return mapOfBits(
                0, "方位电机状态", 1, "俯仰电机状态", 2, "极化电机状态", 3, "方位编码状态",
                4, "俯仰编码状态", 5, "极化编码器", 6, "GPS状态", 7, "功放状态",
                8, "LNA状态", 9, "上变频器状态", 10, "下变频器状态", 11, "信标接收机", 12, "惯导状态");
    }

    private Map<Integer, String> acuStatusNames() {
        return mapOfBits(
                0, "方位电机状态", 1, "俯仰电机状态", 2, "极化电机状态", 3, "方位编码状态",
                4, "俯仰编码状态", 5, "极化编码器", 6, "惯导状态", 7, "LNA状态");
    }

    private Map<Integer, String> rfStatusNames() {
        return mapOfBits(0, "BUC状态", 1, "BDC状态", 2, "功放过温状态", 3, "功放过反射告警");
    }

    private Map<Integer, String> beaconStatusNames() {
        return mapOfBits(0, "信标接收机状态");
    }

    private Map<Integer, String> mapOfBits(Object... values) {
        Map<Integer, String> map = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            map.put((Integer) values[i], (String) values[i + 1]);
        }
        return map;
    }

    private Map<Integer, String> mapOf(Object... values) {
        Map<Integer, String> map = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            map.put((Integer) values[i], (String) values[i + 1]);
        }
        return map;
    }

    private boolean isFactoryTextKey(int key) {
        return (key >= 0x37 && key <= 0x45) || (key >= 0x6E && key <= 0x72);
    }

    private boolean isQueryFactoryTextKey(int key) {
        return key >= 0x37 && key <= 0x45;
    }

    private String factoryTextName(int key) {
        switch (key) {
            case 0x37:
            case 0x6E:
                return "设备名称";
            case 0x38:
            case 0x6F:
                return "生产厂家";
            case 0x39:
            case 0x70:
                return "序列号";
            case 0x3A:
            case 0x71:
                return "出厂日期";
            case 0x3B:
            case 0x72:
                return "软件版本";
            case 0x3C:
                return "射频单元设备名称";
            case 0x3D:
                return "射频单元生产厂家";
            case 0x3E:
                return "射频单元序列号";
            case 0x3F:
                return "射频单元出厂日期";
            case 0x40:
                return "射频单元软件版本";
            case 0x41:
                return "信标接收机设备名称";
            case 0x42:
                return "信标接收机生产厂家";
            case 0x43:
                return "信标接收机序列号";
            case 0x44:
                return "信标接收机出厂日期";
            case 0x45:
                return "信标接收机软件版本";
            default:
                return "出厂信息";
        }
    }

    private String fieldName(int key) {
        switch (key) {
            case AntennaProtocolConstants.KEY_ANT_MODE:
                return "antMode";
            case AntennaProtocolConstants.KEY_SEND_FREQ:
                return "txFreq";
            case AntennaProtocolConstants.KEY_SBWP_FREQ:
                return "txBwpFreq";
            case AntennaProtocolConstants.KEY_RECV_FREQ:
                return "rxFreq";
            case AntennaProtocolConstants.KEY_RBWP_FREQ:
                return "rxBwpFreq";
            case AntennaProtocolConstants.KEY_BUC_DECAY:
                return "bucDecay";
            case AntennaProtocolConstants.KEY_BDC_DECAY:
                return "bdcDecay";
            case AntennaProtocolConstants.KEY_ANT_SWITCH:
                return "antSwitch";
            case AntennaProtocolConstants.KEY_POL_CONFIG:
                return "polConfig";
            case AntennaProtocolConstants.KEY_ANT_STATUS:
                return "phaseArrayStatus";
            case AntennaProtocolConstants.KEY_ANT_TYPE:
                return "antType";
            case AntennaProtocolConstants.KEY_ANT_RSRP:
                return "rsrp";
            case AntennaProtocolConstants.KEY_ANT_ANGLE:
                return "attitude";
            case AntennaProtocolConstants.KEY_ANT_PAR_STATUS:
                return "parabolaStatus";
            case AntennaProtocolConstants.KEY_ANT_TX_POL:
                return "txPol";
            case AntennaProtocolConstants.KEY_ANT_RX_POL:
                return "rxPol";
            case AntennaProtocolConstants.KEY_SAT_NO:
                return "satNo";
            case AntennaProtocolConstants.KEY_ANT_TEMP:
                return "temperature";
            case AntennaProtocolConstants.KEY_BEACON_FREQ:
                return "beaconFreq";
            case AntennaProtocolConstants.KEY_POL_MODE:
                return "polMode";
            case AntennaProtocolConstants.KEY_ACU_STATUS:
                return "acuStatus";
            case AntennaProtocolConstants.KEY_RF_STATUS:
                return "rfStatus";
            case AntennaProtocolConstants.KEY_BEACON_STATUS:
                return "beaconStatus";
            case AntennaProtocolConstants.KEY_KABUC_POWER:
                return "kaBucPower";
            case AntennaProtocolConstants.KEY_KABUC_TEMP:
                return "kaBucTemp";
            case AntennaProtocolConstants.KEY_KABUC_UP_LOCAL:
                return "kaBucUpLocal";
            case AntennaProtocolConstants.KEY_KABUC_DOWN_LOCAL:
                return "kaBucDownLocal";
            case AntennaProtocolConstants.KEY_CBUC_DECAY_QUERY:
                return "cBucDecay";
            case AntennaProtocolConstants.KEY_CBDC_DECAY_QUERY:
                return "cBdcDecay";
            case AntennaProtocolConstants.KEY_CANT_SWITCH_QUERY:
                return "cAntSwitch";
            case AntennaProtocolConstants.KEY_CBUC_POWER:
                return "cBucPower";
            case AntennaProtocolConstants.KEY_CBUC_TEMP:
                return "cBucTemp";
            case AntennaProtocolConstants.KEY_CANT_POWER_SWITCH:
                return "cPowerSwitch";
            case AntennaProtocolConstants.KEY_CANT_FAULT:
                return "cPowerFault";
            case AntennaProtocolConstants.KEY_CANT_SEND_FREQ:
                return "cTxLocalFreq";
            case AntennaProtocolConstants.KEY_CANT_RECV_FREQ:
                return "cRxLocalFreq";
            case AntennaProtocolConstants.KEY_CPOWER_VERSION:
                return "cPowerVersion";
            case AntennaProtocolConstants.KEY_BEACON_RSRP:
                return "beaconRsrp";
            case AntennaProtocolConstants.KEY_BEACON_FREQ_QUERY:
                return "beaconFreqQuery";
            case AntennaProtocolConstants.KEY_BEACON_SNR:
                return "beaconSnr";
            case AntennaProtocolConstants.KEY_ANT_WORK_STATUS:
                return "workStatus";
            case AntennaProtocolConstants.KEY_LOCK_STATUS:
                return "lockStatus";
            case AntennaProtocolConstants.KEY_ANT_CAP:
                return "capability";
            case AntennaProtocolConstants.KEY_TOD:
                return "tod";
            case AntennaProtocolConstants.KEY_SEND_GAIN:
                return "txGain";
            case AntennaProtocolConstants.KEY_BUC_RANGE:
                return "bucRange";
            case AntennaProtocolConstants.KEY_RECV_GAIN:
                return "rxGain";
            case AntennaProtocolConstants.KEY_BDC_RANGE:
                return "bdcRange";
            case AntennaProtocolConstants.KEY_NET_STATUS:
                return "netStatus";
            default:
                return null;
        }
    }

    private String toKeyHex(int value) {
        return String.format("0x%02X", value & 0xFF);
    }
}
