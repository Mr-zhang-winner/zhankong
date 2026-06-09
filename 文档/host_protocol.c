#include "host_protocol.h"
#include "RW_Uart.h"
#include "HandDevice.h"
#include <string.h>
#include "lnb_buc.h"
#include "sms2924.h"
#include "delay.h"
#include "eph.h"
#include "Ins.h"
#include "Track_Clc.h"
#include "main.h"
#include "beacon.h"
#include "gps_utc.h"

extern unsigned int FLASH_If_Write(__IO uint32_t* FlashAddress, uint32_t* Data ,uint32_t DataLength);
extern uint32_t FLASH_If_Erase(uint32_t StartSector);
extern void FLASH_If_Init(void);
static const u8 key_cmd[10] = {0x01,0x02,0x03,0x04,0x05,0x06,0x07,0x11,0x12,0x08};
u8 modem_fifo[EPHFIFOSIZE]= {0};//{1,1};
u8 modem_data[EPHFIFOSIZE][EPHBUFFERSIZE]= {0};//{{0x7E,0x00, 0x01, 0x82, 0x82, 0x7E},{0x7E,0x00, 0x01, 0x86, 0x86, 0x7E}};
u8 RxModemData[EPHBUFFERSIZE] = {0};//{0x7E,0x00, 0x01, 0x82, 0x82, 0x7E,0x7E,0x00, 0x01, 0x86, 0x86, 0x7E};
u8 modem_tx_ok = 1;
GPSTOD_PARAM gpstod_param;
INS_PARAM ins_param;
EPHES_PARAM ephes_param={0};
FACTORY_PARAM factory_param;
u8 recv_eph_flag = 0;
uint32_t ephflashdestination_3 = SAT_03_EPHADDRESS; //sat 03 start address
uint32_t ephflashdestination_4 = SAT_04_EPHADDRESS; //sat 04 start address
uint32_t r_ephaddress = SAT_04_EPHADDRESS;
u16 recv_ephs = 0;
u8 failed = 0;
u32 eph_timeout = 0;
u8 is_erase_flash_3 = 1;
u8 is_erase_flash_4 = 1;
u16 eph_seq = 0;
u8 is_start_track = 0;
u32 recv_eph_num = 0;
u32 change_sat_num = 0;
extern u8 track_type;
QUERY_PARAM query_param ={
	.ant_mode_t = {
		.key = 0x0,
		.len = 0x1,
		.ant_mode = 0x00,
	},
	.ant_tx_freq_t = {
		.key = 0x02,
		.len = 0x04,
		.ant_tx_freq = 3800,
	},
	.ant_rx_freq_t = {
		
		.key = 0x04,
		.len = 0x04,
		.ant_rx_freq = 3200,
	},
	.ant_tx_pol_t ={
		.key = 0x11,
		.len = 0x01,
		.ant_tx_pol = 0x00,
	},
	.ant_rx_pol_t = {
		.key = 0x12,
		.len = 0x01,
		.ant_rx_pol = 0x01,
	},
	.ant_buc_decay_t = {
		.key = 0x06,
		.len = 0x02,
		.ant_buc_decay = 3000,
	},
	.ant_bdc_decay_t = {
		.key = 0x07,
		.len = 0x02,
		.ant_bdc_decay = 2000,
	},
	.ant_sat_id_t = {
		.key = 0x13,
		.len = 0x02,
		.sat_id = 0,
	},
	.ant_temp_t = {		
		.key = 0x14,
		.len = 0x02,
		.ant_temp = 3000,
	},
	.ant_alarm_t = {
		.key = 0x0A,
		.len = 0x02,
		.ant_alarm = 0x00,
	},
	.ant_attitude_t = {		
		.key = 0x0D,
		.len = 0x04,
		.ant_azimuth = 9000,
		.ant_pitch = 9000,
	},
	.ant_psrp_t = {
		.key = 0x0C,
		.len = 0x02,
		.ant_psrp = 10,	
	},
	.ant_cap_t = {
		.key=0x46,
		.len = 7,
		.eirp = 54,
		.min_eirp=54,
		.ant_gt = 156,
		.min_gt = 156,
		.ue_pitch = 20,
	},
	.ant_cap_send_gain_t = {
		.key = 0x47,
		.len =1,
		.gain = 113,
	},
	.buc_gain_range_t = {
		.key = 0x48,
		.len = 1,
		.gain = 62,
	},
	.ant_cap_recv_gain_t = {
		.key = 0x49,
		.len = 1,
		.gain = 103,
	},
	.bdc_gain_range_t = {
		.key = 0x4A,
		.len = 1,
		.gain = 62,
	},	
};

SET_PARAM set_param = {
	.change_sat_t={0},
	.ant_tx_freq_t = {
		.key = 0x02,
		.len = 0x04,
		.ant_tx_freq = 28000,
	},
	.ant_mftx_freq_t = {
		.key = 0x03,
		.len = 0x04,
		.ant_mftx_freq = 3800,
	},	
	.ant_rx_freq_t = {
		.key = 0x04,
		.len = 0x04,
		.ant_rx_freq = 18000,
	},	
	.ant_mfrx_freq_t = {
		.key = 0x05,
		.len = 0x04,
		.ant_mfrx_freq = 3200,
	},
	.ant_tx_pol_t ={
		.key = 0x11,
		.len = 0x01,
		.ant_tx_pol = 0x00,
	},
	.ant_rx_pol_t = {
		.key = 0x12,
		.len = 0x01,
		.ant_rx_pol = 0x01,
	},
	.ant_sw_state_t = {
		.key = 0x08,
		.len = 0x01,
		.sw_state = 0x00,
	}
};

u8 host_recv_buf[200] = {0};

void send_to_host_ack(u8* buf,u16 length)
{
	u16  i,j = 0;	
	Acu_Send[0] = 0x7e;	
	j= 1;
	for(i = 1;i<length;i++)
	{
		if(buf[i] == 0x7d)
		{
			Acu_Send[j] = 0x7d;
			Acu_Send[j+1] = 0x5d;
			j += 2;
		}
		else if (buf[i] == 0x7e)
		{
			Acu_Send[j] = 0x7d;
			Acu_Send[j+1] = 0x5e;
			j += 2;
		}
		else
		{
			Acu_Send[j++] = buf[i];
		}
	}
	Acu_Send[j++] = 0x7e;	
	Acu_SendOut(j);	
}

void send_to_host_tod(u8* buf,u16 length)
{
	u16  i,j = 0;	
	Tod_Send[0] = 0x7e;	
	j= 1;
	for(i = 1;i<length;i++)
	{
		if(buf[i] == 0x7d)
		{
			Tod_Send[j] = 0x7d;
			Tod_Send[j+1] = 0x5d;
			j += 2;
		}
		else if (buf[i] == 0x7e)
		{
			Tod_Send[j] = 0x7d;
			Tod_Send[j+1] = 0x5e;
			j += 2;
		}
		else
		{
			Tod_Send[j++] = buf[i];
		}
	}
	Tod_Send[j++] = 0x7e;	
	acu_send_tod(j);	
}

void ant_report_reach(void)
{
	int i;
	u8 cmd[100]={0};
	u8 check = 0;
	u16 len = 4;
	cmd[0] = 0x7E;
	cmd[1] = len>>8;
	cmd[2] = len&0xff;
	cmd[3] = CMD_REPORT;
	cmd[4] = CMD_QUERY_ACK;
	cmd[5] = 1;
	cmd[6] = 1;
	for(i = 3;i<7;i++)
	{
		check += cmd[i];
	}
	cmd[7] = check;
	send_to_host_ack(cmd,8);
}

void attitude_query_ack(void)
{
	int i;
	u8 cmd[100]={0};
	u8 check = 0;
	u16 len = 35;
	cmd[0] = 0x7E;
	cmd[1] = len>>8;
	cmd[2] = len&0xff;
	cmd[3] = CMD_REPORT;
	cmd[4] = CMD_QUERY;
	cmd[5] = 32;
	gpstod_param.longitude.a = (u32)(InsData.fLongitude*10000000);
	gpstod_param.latitude.a =  (u32)(InsData.fLatitude*10000000);
	gpstod_param.altitude.a =  (u32)(InsData.fGpsHigh*1000);
	
	gpstod_param.year.a = utc_time.year;
	gpstod_param.month = utc_time.month;
	gpstod_param.day = utc_time.day;
	gpstod_param.utc_second.a = utc_time.hour*3600 + utc_time.minute*60 + (int)(utc_time.second);
	
	cmd[6] = gpstod_param.year.b[1];
	cmd[7] = gpstod_param.year.b[0];
	cmd[8] = gpstod_param.month;
	cmd[9] = gpstod_param.day;
	
	cmd[10] = gpstod_param.utc_second.b[3];
	cmd[11] = gpstod_param.utc_second.b[2];
	cmd[12] = gpstod_param.utc_second.b[1];
	cmd[13] = gpstod_param.utc_second.b[0];
	
	cmd[14] = gpstod_param.longitude.b[3];
	cmd[15] = gpstod_param.longitude.b[2];
	cmd[16] = gpstod_param.longitude.b[1];
	cmd[17] = gpstod_param.longitude.b[0];
	
	cmd[18] = gpstod_param.latitude.b[3];
	cmd[19] = gpstod_param.latitude.b[2];
	cmd[20] = gpstod_param.latitude.b[1];
	cmd[21] = gpstod_param.latitude.b[0];
	
	cmd[22] = gpstod_param.altitude.b[3];
	cmd[23] = gpstod_param.altitude.b[2];
	cmd[24] = gpstod_param.altitude.b[1];
	cmd[25] = gpstod_param.altitude.b[0];
	
	cmd[26] = gpstod_param.ve.b[3];
	cmd[27] = gpstod_param.ve.b[2];
	cmd[28] = gpstod_param.ve.b[1];
	cmd[29] = gpstod_param.ve.b[0];
	
	cmd[30] = gpstod_param.vn.b[3];
	cmd[31] = gpstod_param.vn.b[2];
	cmd[32] = gpstod_param.vn.b[1];
	cmd[33] = gpstod_param.vn.b[0];
	
	cmd[34] = gpstod_param.vu.b[3];
	cmd[35] = gpstod_param.vu.b[2];
	cmd[36] = gpstod_param.vu.b[1];
	cmd[37] = gpstod_param.vu.b[0];
	
	
	for(i = 3;i<38;i++)
	{
		check += cmd[i];
	}
	cmd[38] = check;
	send_to_host_tod(cmd,39);
}

#if 0
//ant status report
void attitude_query_ack(void)
{
	int i;
	u8 cmd[100]={0};
	u8 check = 0;
	u16 len = 55;
	cmd[0] = 0x7E;
	cmd[1] = len&0xff;
	cmd[2] = len>>8;
	cmd[3] = CMD_REPORT;
	cmd[4] = 0x81;		//self check ok
	cmd[5] = 0x00;
	cmd[6] = 0x82;     //TOD
	
	cmd[7] = gpstod_param.year.b[1];
	cmd[8] = gpstod_param.year.b[0];
	cmd[9] = gpstod_param.month;
	cmd[10] = gpstod_param.day;
	
	cmd[11] = gpstod_param.utc_second.b[3];
	cmd[12] = gpstod_param.utc_second.b[2];
	cmd[13] = gpstod_param.utc_second.b[1];
	cmd[14] = gpstod_param.utc_second.b[0];
	
	cmd[15] = gpstod_param.longitude.b[3];
	cmd[16] = gpstod_param.longitude.b[2];
	cmd[17] = gpstod_param.longitude.b[1];
	cmd[18] = gpstod_param.longitude.b[0];
	
	cmd[19] = gpstod_param.latitude.b[3];
	cmd[20] = gpstod_param.latitude.b[2];
	cmd[21] = gpstod_param.latitude.b[1];
	cmd[22] = gpstod_param.latitude.b[0];
	
	cmd[23] = gpstod_param.altitude.b[3];
	cmd[24] = gpstod_param.altitude.b[2];
	cmd[25] = gpstod_param.altitude.b[1];
	cmd[26] = gpstod_param.altitude.b[0];
	
	cmd[27] = gpstod_param.ve.b[3];
	cmd[28] = gpstod_param.ve.b[2];
	cmd[29] = gpstod_param.ve.b[1];
	cmd[30] = gpstod_param.ve.b[0];
	
	cmd[31] = gpstod_param.vn.b[3];
	cmd[32] = gpstod_param.vn.b[2];
	cmd[33] = gpstod_param.vn.b[1];
	cmd[34] = gpstod_param.vn.b[0];
	
	cmd[35] = gpstod_param.vu.b[3];
	cmd[36] = gpstod_param.vu.b[2];
	cmd[37] = gpstod_param.vu.b[1];
	cmd[38] = gpstod_param.vu.b[0];
	
	cmd[39] = 0x83;

	cmd[40] = ins_param.heading&0xff;
	cmd[41] = ins_param.heading>>8;
	
	cmd[42] = ins_param.pitch&0xff;
	cmd[43] = ins_param.pitch>>8;
	
	cmd[44] = ins_param.roll&0xff;
	cmd[45] = ins_param.roll>>8;
	
	cmd[46] = ins_param.wx&0xff;
	cmd[47] = ins_param.wx>>8;
	cmd[48] = ins_param.wx>>16;
	cmd[49] = ins_param.wx>>24;
	
	cmd[50] = ins_param.wy&0xff;
	cmd[51] = ins_param.wy>>8;
	cmd[52] = ins_param.wy>>16;
	cmd[53] = ins_param.wy>>24;
	
	cmd[54] = ins_param.wz&0xff;
	cmd[55] = ins_param.wz>>8;
	cmd[56] = ins_param.wz>>16;
	cmd[57] = ins_param.wz>>24;	
	for(i = 1;i<58;i++)
	{
		check += cmd[i];
	}
	cmd[58] = check;
	send_to_host_tod(cmd,59);
}
#endif

void query_all_info_ack(void)
{
	int i;
	u8 cmd[100]={0};
	u8 check = 0;
	u16 len;	
	cmd[0] = 0x7E;	
	cmd[3] = CMD_QUERY_ACK;
	cmd[4] = query_param.ant_mode_t.key;
	cmd[5] = query_param.ant_mode_t.len;
	cmd[6] = query_param.ant_mode_t.ant_mode;
	
	cmd[7] = query_param.ant_tx_freq_t.key;
	cmd[8] = query_param.ant_tx_freq_t.len;
	cmd[9] = query_param.ant_tx_freq_t.ant_tx_freq.b[3];
	cmd[10] = query_param.ant_tx_freq_t.ant_tx_freq.b[2];
	cmd[11] = query_param.ant_tx_freq_t.ant_tx_freq.b[1];
	cmd[12] = query_param.ant_tx_freq_t.ant_tx_freq.b[0];
	
	cmd[13] = query_param.ant_rx_freq_t.key;
	cmd[14] = query_param.ant_rx_freq_t.len;
	cmd[15] = query_param.ant_rx_freq_t.ant_rx_freq.b[3];
	cmd[16] = query_param.ant_rx_freq_t.ant_rx_freq.b[2];
	cmd[17] = query_param.ant_rx_freq_t.ant_rx_freq.b[1];
	cmd[18] = query_param.ant_rx_freq_t.ant_rx_freq.b[0];
	
	cmd[19] = query_param.ant_tx_pol_t.key;
	cmd[20] = query_param.ant_tx_pol_t.len;
	cmd[21] = query_param.ant_tx_pol_t.ant_tx_pol;
	
	cmd[22] = query_param.ant_rx_pol_t.key;
	cmd[23] = query_param.ant_rx_pol_t.len;
	cmd[24] = query_param.ant_rx_pol_t.ant_rx_pol;
	
	cmd[25] = query_param.ant_buc_decay_t.key;
	cmd[26] = query_param.ant_buc_decay_t.len;
	cmd[27] = query_param.ant_buc_decay_t.ant_buc_decay.b[1];
	cmd[28] = query_param.ant_buc_decay_t.ant_buc_decay.b[0];
	
	cmd[29] = query_param.ant_bdc_decay_t.key;
	cmd[30] = query_param.ant_bdc_decay_t.len;
	cmd[31] = query_param.ant_bdc_decay_t.ant_bdc_decay.b[1];
	cmd[32] = query_param.ant_bdc_decay_t.ant_bdc_decay.b[0];
	
	cmd[33] = query_param.ant_sat_id_t.key;
	cmd[34] = query_param.ant_sat_id_t.len;
	cmd[35] = query_param.ant_sat_id_t.sat_id.b[1];
	cmd[36] = query_param.ant_sat_id_t.sat_id.b[0];
	
	cmd[37] = query_param.ant_temp_t.key;
	cmd[38] = query_param.ant_temp_t.len;
	cmd[39] = query_param.ant_temp_t.ant_temp.b[1];
	cmd[40] = query_param.ant_temp_t.ant_temp.b[0];
	
	cmd[41] = query_param.ant_alarm_t.key;
	cmd[42] = query_param.ant_alarm_t.len;
	cmd[43] = query_param.ant_alarm_t.ant_alarm.b[1];
	cmd[44] = query_param.ant_alarm_t.ant_alarm.b[0];
	
	cmd[45] = query_param.ant_attitude_t.key;
	cmd[46] = query_param.ant_attitude_t.len;
	cmd[47] = query_param.ant_attitude_t.ant_azimuth.b[1];
	cmd[48] = query_param.ant_attitude_t.ant_azimuth.b[0];
	cmd[49] = query_param.ant_attitude_t.ant_pitch.b[1];
	cmd[50] = query_param.ant_attitude_t.ant_pitch.b[0];	
	
	cmd[51] = query_param.ant_psrp_t.key;
	cmd[52] = query_param.ant_psrp_t.len;
	cmd[53] = query_param.ant_psrp_t.ant_psrp.b[1];
	cmd[54] = query_param.ant_psrp_t.ant_psrp.b[0];
	
	cmd[55] = query_param.ant_cap_t.key;
	cmd[56] = query_param.ant_cap_t.len;
	cmd[57] = query_param.ant_cap_t.eirp;
	cmd[58] = query_param.ant_cap_t.min_eirp;
	cmd[59] = query_param.ant_cap_t.ant_gt.b[1];
	cmd[60] = query_param.ant_cap_t.ant_gt.b[0];
	cmd[61] = query_param.ant_cap_t.min_gt.b[1];
	cmd[62] = query_param.ant_cap_t.min_gt.b[0];
	cmd[63] = query_param.ant_cap_t.ue_pitch;
	
	cmd[64] = query_param.ant_cap_send_gain_t.key;
	cmd[65] = query_param.ant_cap_send_gain_t.len;
	cmd[66] = query_param.ant_cap_send_gain_t.gain;
	
	cmd[67] = query_param.buc_gain_range_t.key;
	cmd[68] = query_param.buc_gain_range_t.len;
	cmd[69] = query_param.buc_gain_range_t.gain;
	
	cmd[70] = query_param.ant_cap_recv_gain_t.key;
	cmd[71] = query_param.ant_cap_recv_gain_t.len;
	cmd[72] = query_param.ant_cap_recv_gain_t.gain;
	
	cmd[73] = query_param.bdc_gain_range_t.key;
	cmd[74] = query_param.bdc_gain_range_t.len;
	cmd[75] = query_param.bdc_gain_range_t.gain;
	
	cmd[76] =0;
	len = sizeof(QUERY_PARAM)+1;
	for(i = 3;i<(3+len);i++)
	{
		check += cmd[i];
	}
	cmd[3+len] = check;	
	cmd[1] = len>>8;
	cmd[2] = len&0xff;
	send_to_host_ack(cmd,len+4);
}

//manufacture information ack
void factory_info_query_ack(void)
{
	int i;
	u8 cmd[100]={0};
	u8 check = 0;
	u16 len;
	u8 slen1 = 0,slen2 = 0,slen3 = 0,slen4 = 0,slen5 = 0;
	cmd[0] = 0x7E;	
	cmd[3] = CMD_FAC_QUERY_ACK;
	cmd[4] = 0x00;
	cmd[5] = 0x02;
	cmd[6] = 0x05;
	cmd[7] = 0x03;
	cmd[8] = 0x0B;
	cmd[9] = 0x01;
	#if ANTENNA_TYPE == 90
	cmd[10] = 0xF3;
	//slen1 = strlen(STR_DEVICE_NAME_90);
	slen1 = strlen(factory_param.str_device_name);
	cmd[12] = slen1;
	//strcpy((char*)&cmd[13],STR_DEVICE_NAME_90);
	strcpy((char*)&cmd[13],factory_param.str_device_name);
	#else
	cmd[10] = 0xF1;
	//slen1 = strlen(STR_DEVICE_NAME_45);
	slen1 = strlen(factory_param.str_device_name);	
	cmd[12] = slen1;
	//strcpy((char*)&cmd[13],STR_DEVICE_NAME_45);
	strcpy((char*)&cmd[13],factory_param.str_device_name);
	#endif	
	cmd[11] = 0x6E;  //device name	
	//slen2 = strlen(STR_DEVICE_OEM);
	//slen3 = strlen(STR_DEVICE_SN);
	//slen4 = strlen(STR_DEVICE_DATE);
	//slen5 = strlen(STR_SOFT_VERSION);
	slen2 = strlen(factory_param.str_device_oem);
	slen3 = strlen(factory_param.str_device_sn);
	slen4 = strlen(factory_param.str_device_date);
	slen5 = strlen(factory_param.str_soft_version);
	cmd[13+slen1] = 0x6F;
	cmd[13+slen1+1] = slen2;
	//strcpy((char*)&cmd[13+slen1+2],STR_DEVICE_OEM);
	strcpy((char*)&cmd[13+slen1+2],factory_param.str_device_oem);
	cmd[13+slen1+2+slen2] = 0x70;
	cmd[13+slen1+2+slen2+1] = slen3;
	//strcpy((char*)&cmd[13+slen1+2+slen2+2],STR_DEVICE_SN);
	strcpy((char*)&cmd[13+slen1+2+slen2+2],factory_param.str_device_sn);
	cmd[13+slen1+2+slen2+2+slen3] = 0x71;
	cmd[13+slen1+2+slen2+2+slen3+1] = slen4;
	//strcpy((char*)&cmd[13+slen1+2+slen2+2+slen3+2],STR_DEVICE_DATE);
	strcpy((char*)&cmd[13+slen1+2+slen2+2+slen3+2],factory_param.str_device_date);
	cmd[13+slen1+2+slen2+2+slen3+2+slen4] = 0x72;
	cmd[13+slen1+2+slen2+2+slen3+2+slen4+1] = slen5;
	//strcpy((char*)&cmd[13+slen1+2+slen2+2+slen3+2+slen4+2],STR_SOFT_VERSION);
	strcpy((char*)&cmd[13+slen1+2+slen2+2+slen3+2+slen4+2],factory_param.str_soft_version);
	cmd[13+slen1+2+slen2+2+slen3+2+slen4+2+slen5] = 0;
	len = 10+1+7+slen1+slen2+slen3+slen4+slen5;
	for(i = 3;i<(3+len);i++)
	{
		check += cmd[i];
	}
	cmd[3+len] = check;	
	cmd[1] = len>>8;
	cmd[2] = len&0xff;
	send_to_host_ack(cmd,len+4);
}

//EPHES set ack
void ephes_ack(void)
{
	int i;
	u8 cmd[100]={0};
	u8 check = 0;
	u16 len = 2;
	cmd[0] = 0x7E;
	cmd[1] = len>>8;
	cmd[2] = len&0xff;
	cmd[3] = CMD_EPHES_SET_ACK;
	cmd[4] = 0x20;
	for(i = 3;i<5;i++)
	{
		check += cmd[i];
	}
	cmd[5] = check;
	send_to_host_ack(cmd,6);
}

void ant_set_query_parser(u8 *buf)
{
	u16 len,i,j = 0;
	u8 ack_cmd[32] = {0};
	u8 key,slen,cmd,check = 0;
	int param;
	u16 set_flag = 0;
	len = (u16)((buf[1]<<8) | buf[2]);
	cmd = buf[3];
	i = 4;
	while(i<(len+3))
	{
		switch(buf[i])
		{
			case KEY_CHANGE_SAT: 
				eph_seq = 0;  //eph seq clear to 0
				change_sat_num ++;
				//recv_ephs = 0;
				set_param.change_sat_t.start_change = 1;
				set_param.change_sat_t.key = KEY_CHANGE_SAT;
				set_param.change_sat_t.len = 12;
				i=i+2;
				set_param.change_sat_t.sat_id.b[1] = buf[i++];
				set_param.change_sat_t.sat_id.b[0] = buf[i++];
				set_param.change_sat_t.is_valid = buf[i++];
			
				query_param.ant_sat_id_t.sat_id.a = set_param.change_sat_t.sat_id.a;
				
				set_param.change_sat_t.gps_week.b[2] = buf[i++];
				set_param.change_sat_t.gps_week.b[1] = buf[i++];
				set_param.change_sat_t.gps_week.b[0] = buf[i++];
			
				set_param.change_sat_t.gps_second.b[3] = buf[i++];
				set_param.change_sat_t.gps_second.b[2] = buf[i++];
				set_param.change_sat_t.gps_second.b[1] = buf[i++];
				set_param.change_sat_t.gps_second.b[0] = buf[i++];
			
				set_param.change_sat_t.gps_msecond.b[1] = buf[i++];
				set_param.change_sat_t.gps_msecond.b[1] = buf[i++];	
				RunMode = ModeFirstStart;
				
				set_flag = set_flag | 0x1;
				if(set_param.change_sat_t.sat_id.a == 30000) //tong bu weixing
				{
					is_start_track = 0;
					track_type = 1;
					Beacon_Set(3199.745,0,0);
					buc_lnb_control(CTL_SET_LNB_CENT_FREQ,0,0,0,18508800);
				}
				else //di gui wei xing
				{
					is_start_track = 1;
					track_type  = 0;
					Beacon_Set(3200,15000,0);
				}
				break;
			case KEY_SEND_FREQ:  
				set_param.ant_tx_freq_t.key = KEY_SEND_FREQ;
				set_param.ant_tx_freq_t.len = 4;
				i=i+2;
				set_param.ant_tx_freq_t.ant_tx_freq.b[3] = buf[i++];
				set_param.ant_tx_freq_t.ant_tx_freq.b[2] = buf[i++];
				set_param.ant_tx_freq_t.ant_tx_freq.b[1] = buf[i++];
				set_param.ant_tx_freq_t.ant_tx_freq.b[0] = buf[i++];	
				set_flag = set_flag | 0x2;
				buc_lnb_control(CTL_SET_BUC_CENT_FREQ,0,0,0,set_param.ant_tx_freq_t.ant_tx_freq.a*1000);
				query_param.ant_tx_freq_t.ant_tx_freq.a = set_param.ant_tx_freq_t.ant_tx_freq.a;
				mDelaymS(10);	
				break;
			case KEY_SBWP_FREQ:
				set_param.ant_mftx_freq_t.key = KEY_SBWP_FREQ;
				set_param.ant_mftx_freq_t.len = 4;
				i=i+2;
				set_param.ant_mftx_freq_t.ant_mftx_freq.b[3] = buf[i++];
				set_param.ant_mftx_freq_t.ant_mftx_freq.b[2] = buf[i++];
				set_param.ant_mftx_freq_t.ant_mftx_freq.b[1] = buf[i++];
				set_param.ant_mftx_freq_t.ant_mftx_freq.b[0] = buf[i++];
				set_flag = set_flag | 0x4;
				break;
			case KEY_RECV_FREQ:
				set_param.ant_rx_freq_t.key = KEY_RECV_FREQ;
				set_param.ant_rx_freq_t.len = 4;
				i=i+2;
				set_param.ant_rx_freq_t.ant_rx_freq.b[3] = buf[i++];
				set_param.ant_rx_freq_t.ant_rx_freq.b[2] = buf[i++];
				set_param.ant_rx_freq_t.ant_rx_freq.b[1] = buf[i++];
				set_param.ant_rx_freq_t.ant_rx_freq.b[0] = buf[i++];
				set_flag = set_flag | 0x8;
				buc_lnb_control(CTL_SET_LNB_CENT_FREQ,0,0,0,set_param.ant_rx_freq_t.ant_rx_freq.a*1000);
				query_param.ant_rx_freq_t.ant_rx_freq.a = set_param.ant_rx_freq_t.ant_rx_freq.a;
				
				mDelaymS(10);
				break;
			case KEY_RBWP_FREQ:
				set_param.ant_mfrx_freq_t.key = KEY_RECV_FREQ;
				set_param.ant_mfrx_freq_t.len = 4;
				i=i+2;
				set_param.ant_mfrx_freq_t.ant_mfrx_freq.b[3] = buf[i++];
				set_param.ant_mfrx_freq_t.ant_mfrx_freq.b[2] = buf[i++];
				set_param.ant_mfrx_freq_t.ant_mfrx_freq.b[1] = buf[i++];
				set_param.ant_mfrx_freq_t.ant_mfrx_freq.b[0] = buf[i++];
				set_flag = set_flag | 0x10;
				break;
			case KEY_BUC_DECAY:	
				set_param.ant_buc_decay_t.key = KEY_BUC_DECAY;
				set_param.ant_buc_decay_t.len = 2;
				i = i+2;
				set_param.ant_buc_decay_t.ant_buc_decay.b[1] = buf[i++];
				set_param.ant_buc_decay_t.ant_buc_decay.b[0] = buf[i++];
				set_flag = set_flag | 0x20;
				buc_lnb_control(CTL_SET_BUC_GAIN_VALUE,0,0,(700 - set_param.ant_buc_decay_t.ant_buc_decay.a/10),0);
				query_param.ant_buc_decay_t.ant_buc_decay.a = set_param.ant_buc_decay_t.ant_buc_decay.a;
				break;
			case KEY_BDC_DECAY:
				set_param.ant_bdc_decay_t.key = KEY_BDC_DECAY;
				set_param.ant_bdc_decay_t.len = 2;
				i = i+2;
				set_param.ant_bdc_decay_t.ant_bdc_decay.b[1] = buf[i++];
				set_param.ant_bdc_decay_t.ant_bdc_decay.b[0] = buf[i++];
				set_flag = set_flag | 0x40;
				buc_lnb_control(CTL_SET_LNB_GAIN_VALUE,0,0,(600 - set_param.ant_bdc_decay_t.ant_bdc_decay.a/10),0);
				query_param.ant_bdc_decay_t.ant_bdc_decay.a = set_param.ant_bdc_decay_t.ant_bdc_decay.a;
				break;
			case KEY_ANT_TX_POL:
				set_param.ant_tx_pol_t.key = KEY_ANT_TX_POL;
				set_param.ant_tx_pol_t.len = 1;
				i = i+2;
				set_param.ant_tx_pol_t.ant_tx_pol = buf[i++];
				query_param.ant_tx_pol_t.ant_tx_pol = set_param.ant_tx_pol_t.ant_tx_pol;
				set_flag = set_flag | 0x80;			
				break;
			case KEY_ANT_RX_POL:
				set_param.ant_rx_pol_t.key = KEY_ANT_TX_POL;
				set_param.ant_rx_pol_t.len = 1;
				i = i+2;
				set_param.ant_rx_pol_t.ant_rx_pol = buf[i++];					
				query_param.ant_rx_pol_t.ant_rx_pol = set_param.ant_rx_pol_t.ant_rx_pol;
				set_flag = set_flag | 0x100;
				if(set_param.ant_rx_pol_t.ant_rx_pol)
				{
					set_rx_pol('R');
				}
				else
				{
					set_rx_pol('L');
				}
				break;
			case KEY_ANT_SWITCH:
				set_param.ant_sw_state_t.key = KEY_ANT_SWITCH;
				set_param.ant_sw_state_t.len = 1;
				i = i+2;
				set_param.ant_sw_state_t.sw_state.a = buf[i++];
				
				set_flag = set_flag | 0x200;
				if(set_param.ant_sw_state_t.sw_state.sw.sw_tx == 0x03)
				{
					buc_lnb_control(CTL_SET_BUC_ONOFF,0,1,0,0);
					query_param.ant_mode_t.ant_mode = 1;
				}
				else
				{
					buc_lnb_control(CTL_SET_BUC_ONOFF,0,0,0,0);
					query_param.ant_mode_t.ant_mode = 0;
				}
				mDelaymS(10);
				break;
			default:
				break;
				
		}
	}
	ack_cmd[0] = 0x7E;
	len = 1;
	ack_cmd[3] = CMD_SET_ACK;
	check = CMD_SET_ACK;
	for(i = 0;i<10;i++)
	{
		if((set_flag&(1<<i)))
		{			
			ack_cmd[4+j*2] = key_cmd[i];
			//ack_cmd[5+j*3] = 1;
			ack_cmd[5+j*2] = PARAM_SET_OK;
			len = len + 2;
			check = check + ack_cmd[4+j*2] + ack_cmd[5+j*2] /*+ ack_cmd[6+j*3]*/; 
			j++;
		}
	}
	set_flag = 0;
	ack_cmd[1] = len>>8;
	ack_cmd[2] = len&0xff;
	ack_cmd[len+3] = check;	
	send_to_host_ack(ack_cmd,len + 4);	
}

void ephes_param_set(u8* buf)
{
	int i ;
	u8 *p = buf;
	ephes_param.sat_ID.b[1] = *p++;
	ephes_param.sat_ID.b[0] = *p++;

	ephes_param.data_num.b[1] = *p++;
	ephes_param.data_num.b[0] = *p++;
	
	ephes_param.cur_total_num.a = *p++;
	for(i = 0;i<ephes_param.cur_total_num.a;i++)
	{
		
		ephes_param.gps_week[i].b[3] = *p++;
		ephes_param.gps_week[i].b[2] = *p++;
		ephes_param.gps_week[i].b[1] = *p++;
		ephes_param.gps_week[i].b[0] = *p++;

		ephes_param.gps_second[i].b[3] = *p++;
		ephes_param.gps_second[i].b[2] = *p++;
		ephes_param.gps_second[i].b[1] = *p++;
		ephes_param.gps_second[i].b[0] = *p++;

		ephes_param.wgs84_x[i].b[7] = *p++;
		ephes_param.wgs84_x[i].b[6] = *p++;
		ephes_param.wgs84_x[i].b[5] = *p++;
		ephes_param.wgs84_x[i].b[4] = *p++;
		ephes_param.wgs84_x[i].b[3] = *p++;
		ephes_param.wgs84_x[i].b[2] = *p++;
		ephes_param.wgs84_x[i].b[1] = *p++;
		ephes_param.wgs84_x[i].b[0] = *p++;
		
		ephes_param.wgs84_y[i].b[7] = *p++;
		ephes_param.wgs84_y[i].b[6] = *p++;
		ephes_param.wgs84_y[i].b[5] = *p++;
		ephes_param.wgs84_y[i].b[4] = *p++;
		ephes_param.wgs84_y[i].b[3] = *p++;
		ephes_param.wgs84_y[i].b[2] = *p++;
		ephes_param.wgs84_y[i].b[1] = *p++;
		ephes_param.wgs84_y[i].b[0] = *p++;
		
		ephes_param.wgs84_z[i].b[7] = *p++;
		ephes_param.wgs84_z[i].b[6] = *p++;
		ephes_param.wgs84_z[i].b[5] = *p++;
		ephes_param.wgs84_z[i].b[4] = *p++;
		ephes_param.wgs84_z[i].b[3] = *p++;
		ephes_param.wgs84_z[i].b[2] = *p++;
		ephes_param.wgs84_z[i].b[1] = *p++;
		ephes_param.wgs84_z[i].b[0] = *p++;
		
		ephes_param.wgs84_vx.b[7] = *p++;
		ephes_param.wgs84_vx.b[6] = *p++;
		ephes_param.wgs84_vx.b[5] = *p++;
		ephes_param.wgs84_vx.b[4] = *p++;
		ephes_param.wgs84_vx.b[3] = *p++;
		ephes_param.wgs84_vx.b[2] = *p++;
		ephes_param.wgs84_vx.b[1] = *p++;
		ephes_param.wgs84_vx.b[0] = *p++;
		
		ephes_param.wgs84_vy.b[7] = *p++;
		ephes_param.wgs84_vy.b[6] = *p++;
		ephes_param.wgs84_vy.b[5] = *p++;
		ephes_param.wgs84_vy.b[4] = *p++;
		ephes_param.wgs84_vy.b[3] = *p++;
		ephes_param.wgs84_vy.b[2] = *p++;
		ephes_param.wgs84_vy.b[1] = *p++;
		ephes_param.wgs84_vy.b[0] = *p++;
		
		ephes_param.wgs84_vz.b[7] = *p++;
		ephes_param.wgs84_vz.b[6] = *p++;
		ephes_param.wgs84_vz.b[5] = *p++;
		ephes_param.wgs84_vz.b[4] = *p++;
		ephes_param.wgs84_vz.b[3] = *p++;
		ephes_param.wgs84_vz.b[2] = *p++;
		ephes_param.wgs84_vz.b[1] = *p++;
		ephes_param.wgs84_vz.b[0] = *p++;
		
		ephes_param.data_seq.b[3] = 0;
		ephes_param.data_seq.b[2] = 0;
		ephes_param.data_seq.b[1] = *p++;
		ephes_param.data_seq.b[0] = *p++;
		if(!ephes_param.get_week_offset_ok)
		{
			ephes_param.get_week_offset_ok = 1;
			ephes_param.week_offset_t = ephes_param.gps_week[0].a;
		}
	}
}

void save_ephes(void)
{
	u32 len ;
	len = sizeof(SATELLITE_TLE_T);
	if(is_erase_flash_3 && (ephes_param.sat_ID.a == 0x03))
	{
		recv_eph_flag = 1;		
		FLASH_If_Init();
		FLASH_If_Erase(SAT_03_EPHADDRESS);		
		ephflashdestination_3 = SAT_03_EPHADDRESS;
		is_erase_flash_3 = 0;		
	}
	else if(is_erase_flash_4 && ephes_param.sat_ID.a == 0x04)
	{
		recv_eph_flag = 1;
		FLASH_If_Init();
		FLASH_If_Erase(SAT_04_EPHADDRESS);			
		ephflashdestination_4 = SAT_04_EPHADDRESS;
		is_erase_flash_4 = 0;
	}
	if(ephes_param.sat_ID.a == 0x03)
	{
		if (FLASH_If_Write(&ephflashdestination_3, (uint32_t*)(&SatelliteTLE),len/4)  == 0)							
		{		
			//recv_ephs ++;								
		}		
	}
	else if(ephes_param.sat_ID.a == 0x04)
	{
		if (FLASH_If_Write(&ephflashdestination_4, (uint32_t*)(&SatelliteTLE),len/4)  == 0)							
		{		
			//recv_ephs ++;								
		}		
	}
}


void read_ephs(SATELLITE_TLE_T* eph,uint32_t address)
{
//	u8 ebuff[100] = {0};
//	memcpy(eph,(uint32_t*)address,64);
	memcpy(eph,(uint32_t*)address,sizeof(SATELLITE_TLE_T));
}

void parse_cmd(u8* buf)
{
	int i; 
	u8 cmd,key_word;
	cmd = buf[3];
	u8* p = (buf+4);
	switch(cmd)
	{
		case CMD_SET:
			ant_set_query_parser(buf);		
			break;
		case CMD_QUERY:	
			//if(recv_eph_flag == 0)
			{
				query_all_info_ack();	
			}				
			break;
		case CMD_FAC_QUERY:			
			factory_info_query_ack();
			break;
		case CMD_BRD_SEARCH:
			break;
		case CMD_EPHES_SET: //ÐÇÀúÉèÖÃ			
			ephes_param_set(p);	
			for(i = 0;i<ephes_param.cur_total_num.a;i++)
		    {
			    SatelliteTLE.sat_ID = ephes_param.sat_ID.a;
				SatelliteTLE.Ssize = ephes_param.data_num.a;  
//				SatelliteTLE.weekTime = ephes_param.gps_week[i].a;
//				SatelliteTLE.Stimetick[eph_seq] = ephes_param.gps_second[i].a;
				SatelliteTLE.weekTime = ephes_param.gps_week[i].a - ephes_param.gps_week[0].a;//week_offset_t;
				if(SatelliteTLE.weekTime < 0)
				{
					SatelliteTLE.weekTime = 0;
				}
				SatelliteTLE.Stimetick[eph_seq] = SatelliteTLE.weekTime*SECOND_WEEK + ephes_param.gps_second[i].a;

				XYZ_GPS_Target(ephes_param.wgs84_x[i].a,ephes_param.wgs84_y[i].a,ephes_param.wgs84_z[i].a,InsData.fLongitude,InsData.fLatitude,InsData.fGpsHigh,&SatelliteTLE.Saz[eph_seq],&SatelliteTLE.Sel[eph_seq]);
				eph_seq ++;
				if(eph_seq >= ephes_param.data_num.a)
				{
					eph_seq = 0;					
				}
		    }
		    ephes_ack();				
			mDelaymS(40);
//			if(eph_seq >=SatelliteTLE.Ssize)
//			{
//				__set_FAULTMASK(1);
//				save_ephes();
//				__set_FAULTMASK(0);
//			}
			recv_ephs += ephes_param.cur_total_num.a;
			if(recv_ephs >= ephes_param.data_num.a)
			{
				recv_ephs = 0;
				recv_eph_num ++;
				ephes_param.get_week_offset_ok = 0;
			}
			eph_timeout = 0;
			break;		
	}
}
