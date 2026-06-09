package com.ruoyi.xkd.service;

import java.util.List;
import com.ruoyi.xkd.domain.TDeviceStatus;

/**
 * 设备状态Service接口
 * 
 * @author ruoyi
 * @date 2026-05-06
 */
public interface ITDeviceStatusService 
{
    /**
     * 查询设备状态
     * 
     * @param statusId 设备状态主键
     * @return 设备状态
     */
    public TDeviceStatus selectTDeviceStatusByStatusId(Long statusId);

    /**
     * 查询设备最新状态，优先读Redis缓存，缓存缺失时回退到历史状态表最新一条
     *
     * @param deviceId 设备ID
     * @return 设备最新状态
     */
    public TDeviceStatus selectLatestTDeviceStatusByDeviceId(Long deviceId);

    /**
     * 查询设备状态列表
     * 
     * @param tDeviceStatus 设备状态
     * @return 设备状态集合
     */
    public List<TDeviceStatus> selectTDeviceStatusList(TDeviceStatus tDeviceStatus);

    /**
     * 新增设备状态
     * 
     * @param tDeviceStatus 设备状态
     * @return 结果
     */
    public int insertTDeviceStatus(TDeviceStatus tDeviceStatus);

    /**
     * 修改设备状态
     * 
     * @param tDeviceStatus 设备状态
     * @return 结果
     */
    public int updateTDeviceStatus(TDeviceStatus tDeviceStatus);

    /**
     * 批量删除设备状态
     * 
     * @param statusIds 需要删除的设备状态主键集合
     * @return 结果
     */
    public int deleteTDeviceStatusByStatusIds(Long[] statusIds);

    /**
     * 删除设备状态信息
     * 
     * @param statusId 设备状态主键
     * @return 结果
     */
    public int deleteTDeviceStatusByStatusId(Long statusId);
}
