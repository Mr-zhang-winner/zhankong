#ifndef __HOST_PROTOCOL_H__
#define __HOST_PROTOCOL_H__
#include "stm32f4xx.h"
#include "Track_Clc.h"
#define  EPHBUFFERSIZE		1500
#define  EPHFIFOSIZE		4

#define CMD_SET				0x80
#define CMD_SET_ACK			0x81
#define CMD_QUERY			0x82
#define CMD_QUERY_ACK		0x83

#define CMD_REPORT			0x84
#define	CMD_REPORT_ACK		0x85
#define CMD_FAC_QUERY 		0x86
#define CMD_FAC_QUERY_ACK	0x87
#define CMD_BRD_SEARCH		0x88
#define CMD_BRD_SEARCH_ACK	0x89
#define CMD_EPHES_SET		0x8A
#define CMD_EPHES_SET_ACK	0x8B

#define KEY_CHANGE_SAT		0x01
#define KEY_SEND_FREQ		0x02
#define KEY_SBWP_FREQ		0x03
#define KEY_RECV_FREQ		0x04
#define KEY_RBWP_FREQ		0x05
#define KEY_BUC_DECAY		0x06
#define KEY_BDC_DECAY		0x07
#define KEY_ANT_SWITCH		0x08
#define KEY_POL_CONFIG		0x09
#define KEY_ANT_STATUS		0x0A
#define KEY_ANT_TYPE		0x0B
#define KEY_ANT_RSRP		0x0C
#define KEY_ANT_ANGLE		0x0D
#define KEY_ANT_PAR_STATUS	0x0E
#define KEY_ANT_TX_POL		0x11
#define KEY_ANT_RX_POL		0x12
#define KEY_SAT_NO			0x13
#define KEY_MANUAL_SET		0x14
#define KEY_BEACON_FREQ		0x1C
#define KEY_ACU_STATUS		0x20
#define KEY_RF_STATUS		0x21
#define KEY_BEACON_STATUS	0x22
#define KEY_KABUC_POWER		0x23
#define KEY_KABUC_TEMP		0x24
#define KEY_KABUC_UP_LOCAL	0x25
#define KEY_KABUC_DOWN_LOCAL 0x26
#define KEY_CBUC_DECAY		0x2A
#define KEY_CBDC_DECAY		0x2B
#define KEY_CANT_SWITCH		0x2C
#define KEY_CANT_SEND_FREQ	0x2E
#define KEY_CANT_RECV_FREQ	0x2F
#define KEY_SET_LATLNB		0x30
#define KEY_SET_SAT_LNG		0x31
#define KEY_NET_STATUS		0x71



#define PARAM_SET_OK			0x20
#define PARAM_SET_FAILED		0x21
#define PARAM_SET_TIMEOUT		0x22
#define PARAM_SET_UNKNOW		0x23
#define PARAM_SET_RECOK			0x24
#define PARAM_SET_INVALID		0x25
#define PARAM_SET_ERROR 		0x26
#define PARAM_SET_NOTPROCESS 	0x27
#define PARAM_SET_DEVREFUSE		0x28
#define PARAM_FRAME_ERROR		0x29


#define STR_DEVICE_NAME_90		"XW-0.90m-Ka"
#define STR_DEVICE_NAME_45		"XW-0.45m-Ka"
#define STR_DEVICE_OEM		"HANGTIAN HENGXING"//"SHAANXI RIGHT  "
#define STR_DEVICE_SN		"C202301003-2"
#define STR_DEVICE_DATE		"20230320"
#define STR_SOFT_VERSION	"V4.00.00.00"

#define SAT_03_EPHADDRESS		0x08040000

#define SAT_04_EPHADDRESS		0x08060000

typedef struct 
{
	char str_device_name[16];
	char str_device_oem[24];
	char str_device_sn[16];
	char str_device_date[16];
	char str_soft_version[16];
	int  device_info_valid ;
}FACTORY_PARAM;


typedef struct __attribute__ ((__packed__))
{
	u8 sw_tx:2;
	u8 sw_rx:2;
	u8 sw_follow:2;
	u8 reserve:2;	
}BIT_SW;
	

typedef union __attribute__ ((__packed__))
{
	u8 a;
	BIT_SW sw;
}U8_UNION;

typedef union __attribute__ ((__packed__))
{
	u16 a;
	u8  b[2];
}U16_UNION;

typedef union __attribute__ ((__packed__))
{
	s16 a;
	u8  b[2];
}S16_UNION;

typedef union __attribute__ ((__packed__))
{
	u32 a;
	u8  b[4];
}U32_UNION;

typedef union __attribute__ ((__packed__))
{
	s32 a;
	u8  b[4];
}S32_UNION;

typedef union __attribute__ ((__packed__))
{
	double a;
	u8 b[8];
}DOUBLE_UNION;




typedef struct __attribute__ ((__packed__))
{
	u16	 sat_ID;
	u8 	 valid;
	u32	 gps_week;
	u32  gps_second;
	u16	 gps_micsecond;
	u32  send_freq;
	u32  send_bwp_freq;
	u32  recv_freq;
	u32  recv_bwp_freq;
	u16	 buc_decay;
	u16  bdc_decay;
	u8	 ant_switch;
	u8   ant_pol_config;
	u16  ant_status;
	u8	 ant_type;
	s16  ant_rsrp;
	s32  ant_angle;
}CONTROLLER_PARAM;

typedef struct __attribute__ ((__packed__))
{
	U16_UNION year;
	u8 month;
	u8 day;
	U32_UNION utc_second;
	S32_UNION longitude;
	S32_UNION latitude;
	S32_UNION altitude;
	S32_UNION ve;
	S32_UNION vn;
	S32_UNION vu;	
}GPSTOD_PARAM;

typedef struct __attribute__ ((__packed__))
{
	u16	heading;
	s16 pitch;
	s16 roll;
	s32 wx;
	s32 wy;
	s32 wz;
}INS_PARAM;



typedef struct __attribute__ ((__packed__))
{
	U16_UNION sat_ID;
	U16_UNION data_num;
	U8_UNION cur_total_num;
	U32_UNION gps_week[20];
	U32_UNION gps_second[20];
	DOUBLE_UNION wgs84_x[20];
	DOUBLE_UNION wgs84_y[20];
	DOUBLE_UNION wgs84_z[20];
	DOUBLE_UNION wgs84_vx;
	DOUBLE_UNION wgs84_vy;
	DOUBLE_UNION wgs84_vz;
	U32_UNION data_seq;
	u8 get_week_offset_ok;
	u16 week_offset_t;
}EPHES_PARAM;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	u8 ant_mode;
}ANT_MODE_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U32_UNION ant_tx_freq;
}ANT_TX_FREQ_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U32_UNION ant_rx_freq;
}ANT_RX_FREQ_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U32_UNION ant_mftx_freq;
}ANT_MFTX_FREQ_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U32_UNION ant_mfrx_freq;
}ANT_MFRX_FREQ_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U8_UNION sw_state;
}ANT_SW_STATE_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	u8 ant_tx_pol;
}ANT_TX_POL_T;

typedef struct __attribute__ ((__packed__)) 
{		
	u8 key;
	u8 len;
	u8 ant_rx_pol;
}ANT_RX_POL_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U16_UNION ant_buc_decay;
}ANT_BUC_DECAY_T;

typedef struct  __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U16_UNION ant_bdc_decay;
}ANT_BDC_DECAY_T;

typedef struct  __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U16_UNION sat_id;
}ANT_SAT_ID_T;

typedef struct  __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	S16_UNION ant_temp;
}ANT_TEMP_T;

typedef struct  __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U16_UNION ant_alarm;
}ANT_ALARM_T;

typedef struct  __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U16_UNION ant_azimuth;
	S16_UNION ant_pitch;
}ANT_ATTITUDE_T;

typedef struct  __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	S16_UNION ant_psrp;
}ANT_PSRP_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	u8 eirp;
	u8 min_eirp;
	U16_UNION ant_gt;
	U16_UNION min_gt;
	u8 ue_pitch;	
 }ANT_CAP_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	u8 gain;
}ANT_CAP_GAIN_T;

typedef struct __attribute__ ((__packed__)) 
{
	u8 key;
	u8 len;
	U16_UNION sat_id;
	u8 is_valid ;
	u8 start_change;
	U32_UNION gps_week;
	U32_UNION gps_second;
	U16_UNION gps_msecond;
}CHANGE_SAT_T;

typedef struct  __attribute__ ((__packed__)) 
{
	ANT_MODE_T ant_mode_t;
	ANT_TX_FREQ_T ant_tx_freq_t;
	ANT_RX_FREQ_T ant_rx_freq_t;
	ANT_TX_POL_T ant_tx_pol_t;
	ANT_RX_POL_T ant_rx_pol_t;
	ANT_BUC_DECAY_T ant_buc_decay_t;
	ANT_BDC_DECAY_T ant_bdc_decay_t;
	ANT_SAT_ID_T ant_sat_id_t;
	ANT_TEMP_T ant_temp_t;
	ANT_ALARM_T ant_alarm_t;
	ANT_ATTITUDE_T ant_attitude_t;
	ANT_PSRP_T ant_psrp_t;
	ANT_CAP_T  ant_cap_t;
	ANT_CAP_GAIN_T ant_cap_send_gain_t;
	ANT_CAP_GAIN_T buc_gain_range_t;
	ANT_CAP_GAIN_T ant_cap_recv_gain_t;
	ANT_CAP_GAIN_T bdc_gain_range_t;
	
}QUERY_PARAM;

typedef struct  __attribute__ ((__packed__)) 
{
	CHANGE_SAT_T change_sat_t;
	ANT_TX_FREQ_T ant_tx_freq_t;
	ANT_MFTX_FREQ_T ant_mftx_freq_t;
	ANT_RX_FREQ_T ant_rx_freq_t;
	ANT_MFRX_FREQ_T ant_mfrx_freq_t;
	ANT_BUC_DECAY_T ant_buc_decay_t;
	ANT_BDC_DECAY_T ant_bdc_decay_t;
	ANT_TX_POL_T ant_tx_pol_t;
	ANT_RX_POL_T ant_rx_pol_t;
	ANT_SW_STATE_T ant_sw_state_t;
	
}SET_PARAM;
extern u32 week_offset_t ;
extern u8 is_start_track;
extern u16 eph_seq;
extern u8 is_erase_flash_3 ;
extern u8 is_erase_flash_4 ;
extern u32 eph_timeout;
extern uint32_t r_ephaddress;
extern QUERY_PARAM query_param ;
extern EPHES_PARAM ephes_param;
extern SET_PARAM set_param;
extern FACTORY_PARAM factory_param;
extern u8 modem_tx_ok;
extern u8 modem_fifo[EPHFIFOSIZE];
extern u8 modem_data[EPHFIFOSIZE][EPHBUFFERSIZE];
extern u8 RxModemData[EPHBUFFERSIZE];
void parse_cmd(u8* buf);
void attitude_query_ack(void);
void ant_report_reach(void);
void read_ephs(SATELLITE_TLE_T* eph,uint32_t address);

#endif
