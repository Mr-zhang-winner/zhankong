import request from '@/utils/request'

// 查询设备状态列表
export function listDeviceStatus(query) {
  return request({
    url: '/xkd/deviceStatus/list',
    method: 'get',
    params: query
  })
}

// 查询设备状态详细
export function getDeviceStatus(statusId) {
  return request({
    url: '/xkd/deviceStatus/' + statusId,
    method: 'get'
  })
}

// 查询设备最新状态，后端优先读取Redis缓存
export function getLatestDeviceStatus(deviceId) {
  return request({
    url: '/xkd/deviceStatus/latest/' + deviceId,
    method: 'get'
  })
}

// 新增设备状态
export function addDeviceStatus(data) {
  return request({
    url: '/xkd/deviceStatus',
    method: 'post',
    data: data
  })
}

// 修改设备状态
export function updateDeviceStatus(data) {
  return request({
    url: '/xkd/deviceStatus',
    method: 'put',
    data: data
  })
}

// 删除设备状态
export function delDeviceStatus(statusId) {
  return request({
    url: '/xkd/deviceStatus/' + statusId,
    method: 'delete'
  })
}
