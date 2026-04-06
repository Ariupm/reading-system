package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.UserDevice;

import java.util.List;

/**
 * 用户设备服务接口
 */
public interface UserDeviceService extends IService<UserDevice> {

    /**
     * 记录用户登录设备
     */
    void recordLogin(Long userId, String deviceName, String ipAddress, String location);

    /**
     * 获取用户的登录设备列表
     */
    List<UserDevice> getUserDevices(Long userId);

    /**
     * 获取最近 5 分钟内登录的用户 ID 列表（用于统计在线用户）
     */
    List<Long> getRecentlyActiveUserIds(int minutes);

    /**
     * 删除用户设备
     */
    boolean deleteDevice(Long deviceId, Long userId);
}
