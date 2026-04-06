package com.reading.system.controller;

import com.reading.system.common.Result;
import com.reading.system.entity.User;
import com.reading.system.entity.UserDevice;
import com.reading.system.service.UserService;
import com.reading.system.service.UserDeviceService;
import com.reading.system.utils.JwtUtil;
import com.reading.system.utils.FileUploadUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/user")
@CrossOrigin(origins = "*")
public class UserController {
    
    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private FileUploadUtil fileUploadUtil;

    @Autowired
    private UserDeviceService userDeviceService;
    
    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<String> register(@RequestBody User user) {
        if (userService.register(user)) {
            return Result.success("注册成功");
        }
        return Result.error("用户名已存在");
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/info")
    public Result<User> getCurrentUser(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            String username = jwtUtil.getUsernameFromToken(token);
            User user = userService.findByUsername(username);
            if (user != null) {
                user.setPassword(null); // 不返回密码
                return Result.success(user);
            }
        }
        return Result.error("未登录");
    }
    
    /**
     * 更新用户信息
     */
    @PutMapping("/info")
    public Result<String> updateUserInfo(@RequestBody User user, HttpServletRequest request) {
        // 从token中获取用户ID
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            Long userId = jwtUtil.getUserIdFromToken(token);
            user.setId(userId);
            if (userService.updateUserInfo(user)) {
                return Result.success("更新成功");
            }
        }
        return Result.error("更新失败");
    }
    
    /**
     * 修改密码
     */
    @PutMapping("/password")
    public Result<String> changePassword(@RequestBody PasswordChangeRequest request, HttpServletRequest httpRequest) {
        String token = httpRequest.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            Long userId = jwtUtil.getUserIdFromToken(token);
            if (userService.changePassword(userId, request.getOldPassword(), request.getNewPassword())) {
                return Result.success("密码修改成功");
            }
        }
        return Result.error("密码修改失败");
    }
    
    /**
     * 上传用户头像
     */
    @PostMapping("/avatar/upload")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file, 
                                     HttpServletRequest request) {
        try {
            // 验证文件
            if (file.isEmpty()) {
                return Result.error("请选择文件");
            }
            
            // 获取用户ID
            String token = request.getHeader("Authorization");
            if (token == null || !token.startsWith("Bearer ")) {
                return Result.error("未登录");
            }
            
            token = token.substring(7);
            Long userId = jwtUtil.getUserIdFromToken(token);
            
            // 上传文件
            String fileName = fileUploadUtil.uploadFile(file);
            String avatarUrl = "/api/uploads/" + fileName;
            
            // 更新用户头像信息
            User user = userService.getById(userId);
            if (user != null) {
                user.setAvatar(avatarUrl);
                userService.updateById(user);
                return Result.success("头像上传成功", avatarUrl);
            }
            
            return Result.error("用户不存在");
        } catch (IOException e) {
            return Result.error("文件上传失败: " + e.getMessage());
        } catch (Exception e) {
            return Result.error("上传异常: " + e.getMessage());
        }
    }
    
    /**
     * 密码修改请求类
     */
    public static class PasswordChangeRequest {
        private String oldPassword;
        private String newPassword;

        public String getOldPassword() {
            return oldPassword;
        }

        public void setOldPassword(String oldPassword) {
            this.oldPassword = oldPassword;
        }

        public String getNewPassword() {
            return newPassword;
        }

        public void setNewPassword(String newPassword) {
            this.newPassword = newPassword;
        }
    }

    /**
     * 获取登录设备列表
     */
    @GetMapping("/login-devices")
    public Result<List<Map<String, Object>>> getLoginDevices(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            Long userId = jwtUtil.getUserIdFromToken(token);

            // 从数据库获取真实的登录设备列表
            List<UserDevice> devices = userDeviceService.getUserDevices(userId);

            List<Map<String, Object>> result = new ArrayList<>();
            String currentIp = getIpAddress(request);

            for (UserDevice device : devices) {
                Map<String, Object> deviceMap = new HashMap<>();
                deviceMap.put("id", device.getId());
                deviceMap.put("deviceName", device.getDeviceName());
                deviceMap.put("ipAddress", device.getIpAddress());
                deviceMap.put("location", device.getLocation());
                deviceMap.put("lastLoginTime", device.getLastLoginTime()
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

                // 计算相对时间
                LocalDateTime lastLogin = device.getLastLoginTime();
                long minutesAgo = ChronoUnit.MINUTES.between(lastLogin, LocalDateTime.now());
                String relativeTime;
                if (minutesAgo < 1) {
                    relativeTime = "刚刚";
                } else if (minutesAgo < 60) {
                    relativeTime = minutesAgo + "分钟前";
                } else if (minutesAgo < 24 * 60) {
                    long hoursAgo = minutesAgo / 60;
                    relativeTime = hoursAgo + "小时前";
                } else {
                    long daysAgo = minutesAgo / (24 * 60);
                    relativeTime = daysAgo + "天前";
                }
                deviceMap.put("relativeTime", relativeTime);

                // 判断是否是当前设备（通过 IP 地址和设备名称匹配）
                boolean isCurrent = device.getIpAddress().equals(currentIp) && minutesAgo < 2;
                deviceMap.put("isCurrent", isCurrent);

                result.add(deviceMap);
            }

            return Result.success(result);
        }
        return Result.error("未登录");
    }

    /**
     * 退出设备登录
     */
    @PostMapping("/login-devices/{deviceId}/logout")
    public Result<String> logoutDevice(@PathVariable Long deviceId, HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            Long userId = jwtUtil.getUserIdFromToken(token);

            // 从数据库中删除该设备记录
            boolean success = userDeviceService.deleteDevice(deviceId, userId);
            if (success) {
                return Result.success("设备已退出登录");
            } else {
                return Result.error("设备不存在或无权限删除");
            }
        }
        return Result.error("未登录");
    }

    /**
     * 获取请求 IP 地址
     */
    private String getIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("x-forwarded-for");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 如果是 IPv6 本地地址，转换为 IPv4
        if ("0:0:0:0:0:0:0:1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip)) {
            ip = "127.0.0.1";
        }
        return ip;
    }
}