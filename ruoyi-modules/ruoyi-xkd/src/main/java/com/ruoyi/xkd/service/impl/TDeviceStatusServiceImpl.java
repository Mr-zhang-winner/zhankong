package com.ruoyi.xkd.service.impl;

import java.util.List;
import com.ruoyi.common.core.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.xkd.mapper.TDeviceStatusMapper;
import com.ruoyi.xkd.domain.TDeviceStatus;
import com.ruoyi.xkd.service.DeviceStatusCacheService;
import com.ruoyi.xkd.service.ITDeviceStatusService;

/**
 * 设备状态Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-06
 */
@Service
public class TDeviceStatusServiceImpl implements ITDeviceStatusService 
{
    @Autowired
    private TDeviceStatusMapper tDeviceStatusMapper;

    @Autowired
    private DeviceStatusCacheService deviceStatusCacheService;

    /**
     * 查询设备状态
     * 
     * @param statusId 设备状态主键
     * @return 设备状态
     */
    @Override
    public TDeviceStatus selectTDeviceStatusByStatusId(Long statusId)
    {
        return tDeviceStatusMapper.selectTDeviceStatusByStatusId(statusId);
    }

    /**
     * 查询设备最新状态
     *
     * @param deviceId 设备ID
     * @return 设备状态
     */
    @Override
    public TDeviceStatus selectLatestTDeviceStatusByDeviceId(Long deviceId)
    {
        return deviceStatusCacheService.getLatestStatus(deviceId);
    }

    /**
     * 查询设备状态列表
     * 
     * @param tDeviceStatus 设备状态
     * @return 设备状态
     */
    @Override
    public List<TDeviceStatus> selectTDeviceStatusList(TDeviceStatus tDeviceStatus)
    {
        return tDeviceStatusMapper.selectTDeviceStatusList(tDeviceStatus);
    }

    /**
     * 新增设备状态
     * 
     * @param tDeviceStatus 设备状态
     * @return 结果
     */
    @Override
    public int insertTDeviceStatus(TDeviceStatus tDeviceStatus)
    {
        tDeviceStatus.setCreateTime(DateUtils.getNowDate());
        int rows = tDeviceStatusMapper.insertTDeviceStatus(tDeviceStatus);
        if (rows > 0) {
            deviceStatusCacheService.cacheLatestStatus(tDeviceStatus);
        }
        return rows;
    }

    /**
     * 修改设备状态
     * 
     * @param tDeviceStatus 设备状态
     * @return 结果
     */
    @Override
    public int updateTDeviceStatus(TDeviceStatus tDeviceStatus)
    {
        int rows = tDeviceStatusMapper.updateTDeviceStatus(tDeviceStatus);
        if (rows > 0) {
            deviceStatusCacheService.evictLatestStatus(tDeviceStatus.getDeviceId());
        }
        return rows;
    }

    /**
     * 批量删除设备状态
     * 
     * @param statusIds 需要删除的设备状态主键
     * @return 结果
     */
    @Override
    public int deleteTDeviceStatusByStatusIds(Long[] statusIds)
    {
        if (statusIds != null) {
            for (Long statusId : statusIds) {
                TDeviceStatus status = tDeviceStatusMapper.selectTDeviceStatusByStatusId(statusId);
                if (status != null) {
                    deviceStatusCacheService.evictLatestStatus(status.getDeviceId());
                }
            }
        }
        return tDeviceStatusMapper.deleteTDeviceStatusByStatusIds(statusIds);
    }

    /**
     * 删除设备状态信息
     * 
     * @param statusId 设备状态主键
     * @return 结果
     */
    @Override
    public int deleteTDeviceStatusByStatusId(Long statusId)
    {
        TDeviceStatus status = tDeviceStatusMapper.selectTDeviceStatusByStatusId(statusId);
        if (status != null) {
            deviceStatusCacheService.evictLatestStatus(status.getDeviceId());
        }
        return tDeviceStatusMapper.deleteTDeviceStatusByStatusId(statusId);
    }
}
