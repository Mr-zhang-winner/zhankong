package com.ruoyi.xkd.protocol.constants;

/**
 * 主机与天线接口协议常量。
 *
 * <p>来源综合：试验试用宽带终端主机与天线接口规范 v2.0(1)、
 * host_protocol.h、host_protocol.c。</p>
 */
public class AntennaProtocolConstants {
    private AntennaProtocolConstants() {
    }

    public static final int FRAME_FLAG = 0x7E;
    public static final int ESCAPE = 0x7D;
    public static final int ESCAPE_7E = 0x5E;
    public static final int ESCAPE_7D = 0x5D;

    public static final int CMD_SET = 0x80;
    public static final int CMD_SET_ACK = 0x81;
    public static final int CMD_QUERY = 0x82;
    public static final int CMD_QUERY_ACK = 0x83;
    public static final int CMD_REPORT = 0x84;
    public static final int CMD_REPORT_ACK = 0x85;
    public static final int CMD_FAC_QUERY = 0x86;
    public static final int CMD_FAC_QUERY_ACK = 0x87;
    public static final int CMD_BRD_SEARCH = 0x88;
    public static final int CMD_BRD_SEARCH_ACK = 0x89;
    public static final int CMD_EPHES_SET = 0x8A;
    public static final int CMD_EPHES_SET_ACK = 0x8B;

    public static final int KEY_ANT_MODE = 0x00;
    public static final int KEY_CHANGE_SAT = 0x01;
    public static final int KEY_SEND_FREQ = 0x02;
    public static final int KEY_SBWP_FREQ = 0x03;
    public static final int KEY_RECV_FREQ = 0x04;
    public static final int KEY_RBWP_FREQ = 0x05;
    public static final int KEY_BUC_DECAY = 0x06;
    public static final int KEY_BDC_DECAY = 0x07;
    public static final int KEY_ANT_SWITCH = 0x08;
    public static final int KEY_POL_CONFIG = 0x09;
    public static final int KEY_ANT_STATUS = 0x0A;
    public static final int KEY_ANT_TYPE = 0x0B;
    public static final int KEY_ANT_RSRP = 0x0C;
    public static final int KEY_ANT_ANGLE = 0x0D;
    public static final int KEY_ANT_PAR_STATUS = 0x0E;
    public static final int KEY_ANT_TX_POL = 0x11;
    public static final int KEY_ANT_RX_POL = 0x12;
    public static final int KEY_SAT_NO = 0x13;
    public static final int KEY_ANT_TEMP = 0x14;
    public static final int KEY_MANUAL_OPERATION = 0x17;
    public static final int KEY_BEACON_FREQ = 0x1C;
    public static final int KEY_POL_MODE = 0x1D;
    public static final int KEY_ACU_STATUS = 0x20;
    public static final int KEY_RF_STATUS = 0x21;
    public static final int KEY_BEACON_STATUS = 0x22;
    public static final int KEY_KABUC_POWER = 0x23;
    public static final int KEY_KABUC_TEMP = 0x24;
    public static final int KEY_KABUC_UP_LOCAL = 0x25;
    public static final int KEY_KABUC_DOWN_LOCAL = 0x26;
    public static final int KEY_CBUC_DECAY_QUERY = 0x27;
    public static final int KEY_CBDC_DECAY_QUERY = 0x28;
    public static final int KEY_CANT_SWITCH_QUERY = 0x29;
    public static final int KEY_CBUC_DECAY = 0x2A;
    public static final int KEY_CBDC_DECAY = 0x2B;
    public static final int KEY_CBUC_POWER = 0x2A;
    public static final int KEY_CBUC_TEMP = 0x2B;
    public static final int KEY_CANT_SWITCH = 0x2C;
    public static final int KEY_CANT_POWER_SWITCH = 0x2C;
    public static final int KEY_CANT_FAULT = 0x2D;
    public static final int KEY_CANT_SEND_FREQ = 0x2E;
    public static final int KEY_CANT_RECV_FREQ = 0x2F;
    public static final int KEY_SET_LATLNB = 0x30;
    public static final int KEY_CPOWER_VERSION = 0x30;
    public static final int KEY_SET_SAT_LNG = 0x31;
    public static final int KEY_BEACON_RSRP = 0x31;
    public static final int KEY_BEACON_FREQ_QUERY = 0x32;
    public static final int KEY_BEACON_SNR = 0x33;
    public static final int KEY_ANT_WORK_STATUS = 0x34;
    public static final int KEY_LOCK_STATUS = 0x35;
    public static final int KEY_TOD = 0x36;
    public static final int KEY_ANT_CAP = 0x46;
    public static final int KEY_SEND_GAIN = 0x47;
    public static final int KEY_BUC_RANGE = 0x48;
    public static final int KEY_RECV_GAIN = 0x49;
    public static final int KEY_BDC_RANGE = 0x4A;
    public static final int KEY_NET_STATUS = 0x71;

    public static final int KEY_MANUFACTURER_CODE = 0x00;
    public static final int KEY_DEVICE_NAME = 0x6E;
    public static final int KEY_DEVICE_OEM = 0x6F;
    public static final int KEY_DEVICE_SN = 0x70;
    public static final int KEY_DEVICE_DATE = 0x71;
    public static final int KEY_SOFT_VERSION = 0x72;

    public static final int KEY_SELF_CHECK_READY = 0x81;
    public static final int KEY_REPORT_TOD = 0x82;
    public static final int KEY_PARABOLA_REACH = 0x83;

    public static final int PARAM_SET_OK = 0x20;
    public static final int PARAM_SET_FAILED = 0x21;
    public static final int PARAM_SET_TIMEOUT = 0x22;
    public static final int PARAM_SET_UNKNOWN = 0x23;
    public static final int PARAM_SET_RECEIVED = 0x24;
    public static final int PARAM_SET_INVALID = 0x25;
    public static final int PARAM_SET_ERROR = 0x26;
    public static final int PARAM_SET_NOT_READY = 0x27;
    public static final int PARAM_SET_REFUSED = 0x28;
    public static final int PARAM_FRAME_ERROR = 0x29;

    public static final String BROADCAST_IP = "255.255.255.255";
    public static final int BROADCAST_PORT = 54000;

    public static final int MAX_EPHES_POINTS_PER_PACKET = 20;

    public static final class SetKey {
        private SetKey() {
        }

        public static final int ANT_MODE = KEY_ANT_MODE;
        public static final int CHANGE_SAT = KEY_CHANGE_SAT;
        public static final int SEND_FREQ = KEY_SEND_FREQ;
        public static final int SBWP_FREQ = KEY_SBWP_FREQ;
        public static final int RECV_FREQ = KEY_RECV_FREQ;
        public static final int RBWP_FREQ = KEY_RBWP_FREQ;
        public static final int BUC_DECAY = KEY_BUC_DECAY;
        public static final int BDC_DECAY = KEY_BDC_DECAY;
        public static final int ANT_SWITCH = KEY_ANT_SWITCH;
        public static final int POL_CONFIG = KEY_POL_CONFIG;
        public static final int ANT_RSRP = KEY_ANT_RSRP;
        public static final int ANT_TX_POL = KEY_ANT_TX_POL;
        public static final int ANT_RX_POL = KEY_ANT_RX_POL;
        public static final int SAT_NO = KEY_SAT_NO;
        public static final int ANT_ANGLE = KEY_ANT_ANGLE;
        public static final int MANUAL_SET_HOST_LEGACY = 0x14;
        public static final int MANUAL_OPERATION = KEY_MANUAL_OPERATION;
        public static final int BEACON_FREQ = KEY_BEACON_FREQ;
        public static final int CBUC_DECAY = KEY_CBUC_DECAY;
        public static final int CBDC_DECAY = KEY_CBDC_DECAY;
        public static final int CANT_SWITCH = KEY_CANT_SWITCH;
        public static final int CANT_SEND_FREQ = KEY_CANT_SEND_FREQ;
        public static final int CANT_RECV_FREQ = KEY_CANT_RECV_FREQ;
        public static final int SET_LATLNB = KEY_SET_LATLNB;
        public static final int SET_SAT_LNG = KEY_SET_SAT_LNG;
        public static final int NET_STATUS = KEY_NET_STATUS;
    }

    public static final class QueryKey {
        private QueryKey() {
        }

        public static final int ANT_MODE = KEY_ANT_MODE;
        public static final int SEND_FREQ = KEY_SEND_FREQ;
        public static final int SBWP_FREQ = KEY_SBWP_FREQ;
        public static final int RECV_FREQ = KEY_RECV_FREQ;
        public static final int RBWP_FREQ = KEY_RBWP_FREQ;
        public static final int BUC_DECAY = KEY_BUC_DECAY;
        public static final int BDC_DECAY = KEY_BDC_DECAY;
        public static final int ANT_SWITCH = KEY_ANT_SWITCH;
        public static final int POL_CONFIG = KEY_POL_CONFIG;
        public static final int ANT_STATUS = KEY_ANT_STATUS;
        public static final int ANT_TYPE = KEY_ANT_TYPE;
        public static final int ANT_RSRP = KEY_ANT_RSRP;
        public static final int ANT_ANGLE = KEY_ANT_ANGLE;
        public static final int ANT_PAR_STATUS = KEY_ANT_PAR_STATUS;
        public static final int ANT_TX_POL = KEY_ANT_TX_POL;
        public static final int ANT_RX_POL = KEY_ANT_RX_POL;
        public static final int SAT_NO = KEY_SAT_NO;
        public static final int ANT_TEMP = KEY_ANT_TEMP;
        public static final int BEACON_FREQ = KEY_BEACON_FREQ;
        public static final int POL_MODE = KEY_POL_MODE;
        public static final int ACU_STATUS = KEY_ACU_STATUS;
        public static final int RF_STATUS = KEY_RF_STATUS;
        public static final int BEACON_STATUS = KEY_BEACON_STATUS;
        public static final int KABUC_POWER = KEY_KABUC_POWER;
        public static final int KABUC_TEMP = KEY_KABUC_TEMP;
        public static final int KABUC_UP_LOCAL = KEY_KABUC_UP_LOCAL;
        public static final int KABUC_DOWN_LOCAL = KEY_KABUC_DOWN_LOCAL;
        public static final int CBUC_DECAY = KEY_CBUC_DECAY_QUERY;
        public static final int CBDC_DECAY = KEY_CBDC_DECAY_QUERY;
        public static final int CANT_SWITCH = KEY_CANT_SWITCH_QUERY;
        public static final int CBUC_POWER = KEY_CBUC_POWER;
        public static final int CBUC_TEMP = KEY_CBUC_TEMP;
        public static final int CANT_POWER_SWITCH = KEY_CANT_POWER_SWITCH;
        public static final int CANT_FAULT = KEY_CANT_FAULT;
        public static final int CANT_SEND_FREQ = KEY_CANT_SEND_FREQ;
        public static final int CANT_RECV_FREQ = KEY_CANT_RECV_FREQ;
        public static final int CPOWER_VERSION = KEY_CPOWER_VERSION;
        public static final int BEACON_RSRP = KEY_BEACON_RSRP;
        public static final int BEACON_FREQ_QUERY = KEY_BEACON_FREQ_QUERY;
        public static final int BEACON_SNR = KEY_BEACON_SNR;
        public static final int ANT_WORK_STATUS = KEY_ANT_WORK_STATUS;
        public static final int LOCK_STATUS = KEY_LOCK_STATUS;
        public static final int TOD = KEY_TOD;
        public static final int ANT_CAP = KEY_ANT_CAP;
        public static final int SEND_GAIN = KEY_SEND_GAIN;
        public static final int BUC_RANGE = KEY_BUC_RANGE;
        public static final int RECV_GAIN = KEY_RECV_GAIN;
        public static final int BDC_RANGE = KEY_BDC_RANGE;
        public static final int NET_STATUS = KEY_NET_STATUS;
    }

    public static final class FactoryKey {
        private FactoryKey() {
        }

        public static final int MANUFACTURER_CODE = KEY_MANUFACTURER_CODE;
        public static final int DEVICE_NAME = KEY_DEVICE_NAME;
        public static final int DEVICE_OEM = KEY_DEVICE_OEM;
        public static final int DEVICE_SN = KEY_DEVICE_SN;
        public static final int DEVICE_DATE = KEY_DEVICE_DATE;
        public static final int SOFT_VERSION = KEY_SOFT_VERSION;
    }

    public static final class ReportKey {
        private ReportKey() {
        }

        public static final int SELF_CHECK_READY = KEY_SELF_CHECK_READY;
        public static final int TOD = KEY_REPORT_TOD;
        public static final int PARABOLA_REACH = KEY_PARABOLA_REACH;
    }
}
