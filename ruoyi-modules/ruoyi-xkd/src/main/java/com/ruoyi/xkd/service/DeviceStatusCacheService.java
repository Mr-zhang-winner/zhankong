package com.ruoyi.xkd.service;

import org.springframework.stereotype.Service;

import com.ruoyi.common.redis.service.RedisService;
import com.ruoyi.xkd.domain.TDeviceStatus;
import com.ruoyi.xkd.mapper.TDeviceStatusMapper;

/**
 * 设备最新状态缓存。
 */
@Service
public class DeviceStatusCacheService {
    private static final String DEVICE_STATUS_KEY_PREFIX = "xkd:device:status:";

    private final RedisService redisService;
    private final TDeviceStatusMapper tDeviceStatusMapper;

    public DeviceStatusCacheService(RedisService redisService, TDeviceStatusMapper tDeviceStatusMapper) {
        this.redisService = redisService;
        this.tDeviceStatusMapper = tDeviceStatusMapper;
    }

    public void cacheLatestStatus(TDeviceStatus status) {
        if (status == null || status.getDeviceId() == null) {
            return;
        }
        redisService.setCacheObject(buildKey(status.getDeviceId()), status);
    }

    public TDeviceStatus getLatestStatus(Long deviceId) {
        if (deviceId == null) {
            return null;
        }

        TDeviceStatus cached = redisService.getCacheObject(buildKey(deviceId));
        if (cached != null) {
            return cached;
        }

        TDeviceStatus latest = tDeviceStatusMapper.selectLatestTDeviceStatusByDeviceId(deviceId);
        cacheLatestStatus(latest);
        return latest;
    }

    public void evictLatestStatus(Long deviceId) {
        if (deviceId == null) {
            return;
        }
        redisService.deleteObject(buildKey(deviceId));
    }

    private String buildKey(Long deviceId) {
        return DEVICE_STATUS_KEY_PREFIX + deviceId;
    }
}
