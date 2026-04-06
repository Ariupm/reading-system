package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.UserDevice;
import com.reading.system.mapper.UserDeviceMapper;
import com.reading.system.service.UserDeviceService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户设备服务实现类
 */
@Service
public class UserDeviceServiceImpl extends ServiceImpl<UserDeviceMapper, UserDevice> implements UserDeviceService {

    @Override
    public void recordLogin(Long userId, String deviceName, String ipAddress, String location) {
        // 查询是否已存在该设备记录
        QueryWrapper<UserDevice> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("device_name", deviceName)
                .eq("ip_address", ipAddress);

        UserDevice existingDevice = getOne(wrapper);

        if (existingDevice != null) {
            // 更新现有设备的最后登录时间
            existingDevice.setLastLoginTime(LocalDateTime.now());
            if (location != null && !location.isEmpty()) {
                existingDevice.setLocation(location);
            }
            updateById(existingDevice);
        } else {
            // 创建新设备记录
            UserDevice userDevice = new UserDevice();
            userDevice.setUserId(userId);
            userDevice.setDeviceName(deviceName);
            userDevice.setIpAddress(ipAddress);
            userDevice.setLocation(location);
            userDevice.setLastLoginTime(LocalDateTime.now());
            save(userDevice);
        }
    }

    @Override
    public List<UserDevice> getUserDevices(Long userId) {
        QueryWrapper<UserDevice> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .orderByDesc("last_login_time");
        return list(wrapper);
    }

    @Override
    public List<Long> getRecentlyActiveUserIds(int minutes) {
        LocalDateTime minutesAgo = LocalDateTime.now().minusMinutes(minutes);
        QueryWrapper<UserDevice> wrapper = new QueryWrapper<>();
        wrapper.ge("last_login_time", minutesAgo);

        // 获取最近有登录的用户 ID（去重）
        List<UserDevice> devices = list(wrapper);
        return devices.stream()
                .map(UserDevice::getUserId)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public boolean deleteDevice(Long deviceId, Long userId) {
        QueryWrapper<UserDevice> wrapper = new QueryWrapper<>();
        wrapper.eq("id", deviceId)
                .eq("user_id", userId);
        return remove(wrapper);
    }
}
