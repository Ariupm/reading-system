package com.reading.system.controller;

import com.reading.system.common.Result;
import com.reading.system.entity.User;
import com.reading.system.service.UserService;
import com.reading.system.service.UserDeviceService;
import com.reading.system.service.SystemLogService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*", allowCredentials = "false")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserDeviceService userDeviceService;

    @Autowired
    private SystemLogService systemLogService;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result register(@RequestBody User user) {
        try {
            // 检查用户名是否已存在
            if (userService.findByUsername(user.getUsername()) != null) {
                return Result.error("用户名已存在");
            }

            // 注册用户
            boolean success = userService.save(user);
            if (success) {
                return Result.success("注册成功");
            } else {
                return Result.error("注册失败");
            }
        } catch (Exception e) {
            return Result.error("注册异常：" + e.getMessage());
        }
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result login(@RequestBody Map<String, String> loginRequest, HttpServletRequest request) {
        try {
            String username = loginRequest.get("username");
            String password = loginRequest.get("password");

            System.out.println("AuthController.login: username=" + username + ", password=" + password);

            User user = userService.findByUsername(username);
            if (user == null) {
                System.out.println("AuthController.login: user not found");
                return Result.error("用户不存在");
            }

            System.out.println("AuthController.login: stored password hash=" + user.getPassword());

            // 验证密码 - 支持 BCrypt 加密密码和明文密码（兼容旧数据）
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            boolean passwordMatches = false;

            // 先尝试 BCrypt 验证
            if (encoder.matches(password, user.getPassword())) {
                System.out.println("AuthController.login: BCrypt match");
                passwordMatches = true;
            }
            // 兼容明文密码（用于测试或旧数据）
            else if (user.getPassword().equals(password)) {
                System.out.println("AuthController.login: plain text match");
                passwordMatches = true;
            } else {
                System.out.println("AuthController.login: password no match");
            }

            if (!passwordMatches) {
                // 记录登录失败日志
                String ip = getIpAddress(request);
                systemLogService.log("warning", "用户登录", "用户 " + username + " 登录失败 - 密码错误", username, ip);
                return Result.error("密码错误");
            }

            // 生成 JWT token（包含角色信息）
            String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());

            // 记录登录设备信息
            String deviceName = parseDeviceName(request.getHeader("User-Agent"));
            String ipAddress = getIpAddress(request);
            String location = getLocationByIp(ipAddress);

            userDeviceService.recordLogin(user.getId(), deviceName, ipAddress, location);

            // 记录登录成功日志
            systemLogService.log("info", "用户登录", "用户 " + username + " 登录成功", username, ipAddress);

            Map<String, Object> result = new HashMap<>();
            result.put("token", token);
            result.put("user", user);
            result.put("role", user.getRole());

            return Result.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("登录异常：" + e.getMessage());
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public Result health() {
        Map<String, Object> data = new HashMap<>();
        data.put("status", "online");
        data.put("timestamp", System.currentTimeMillis());
        data.put("message", "阅读系统 API 服务正常运行");
        return Result.success(data);
    }

    /**
     * 解析 User-Agent 获取设备名称
     */
    private String parseDeviceName(String userAgent) {
        System.out.println("AuthController.parseDeviceName: userAgent=" + userAgent);

        if (userAgent == null || userAgent.isEmpty()) {
            return "未知设备";
        }

        String os = "未知系统";
        String browser = "未知浏览器";

        // 检测操作系统（注意：检测顺序很重要，因为某些 UA 包含多个系统标识）
        if (userAgent.contains("Windows NT 10.0") || userAgent.contains("Windows NT 11.0")) {
            os = "Windows";
        } else if (userAgent.contains("Windows NT 6.3")) {
            os = "Windows 8.1";
        } else if (userAgent.contains("Windows NT 6.2")) {
            os = "Windows 8";
        } else if (userAgent.contains("Windows NT 6.1")) {
            os = "Windows 7";
        } else if (userAgent.contains("Mac OS X")) {
            os = "macOS";
        } else if (userAgent.contains("Linux") || userAgent.contains("X11")) {
            os = "Linux";
        } else if (userAgent.contains("Android")) {
            os = "Android";
        } else if (userAgent.contains("iPhone") || userAgent.contains("iPod")) {
            os = "iOS (iPhone)";
        } else if (userAgent.contains("iPad")) {
            os = "iOS (iPad)";
        }

        // 检测浏览器（注意：检测顺序很重要，因为 Chrome UA 也包含 Safari）
        if (userAgent.contains("Edg/") || userAgent.contains("EdgA")) {
            browser = "Edge";
        } else if (userAgent.contains("OPR/") || userAgent.contains("Opera")) {
            browser = "Opera";
        } else if (userAgent.contains("Chrome") && !userAgent.contains("Edg")) {
            browser = "Chrome";
        } else if (userAgent.contains("Firefox")) {
            browser = "Firefox";
        } else if (userAgent.contains("Safari") && !userAgent.contains("Chrome") && !userAgent.contains("Edg")) {
            browser = "Safari";
        } else if (userAgent.contains("MSIE") || userAgent.contains("Trident")) {
            browser = "Internet Explorer";
        } else if (userAgent.contains("MicroMessenger")) {
            browser = "微信浏览器";
        } else if (userAgent.contains("QQ")) {
            browser = "QQ 浏览器";
        } else if (userAgent.contains("360 AEE") || userAgent.contains("360 SE")) {
            browser = "360 浏览器";
        }

        return os + " " + browser;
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

    /**
     * 根据 IP 地址获取地理位置（简化版本）
     */
    private String getLocationByIp(String ipAddress) {
        // 实际项目中可以调用 IP 地址库或第三方 API 获取地理位置
        // 这里简单返回本地
        if ("127.0.0.1".equals(ipAddress) || "localhost".equals(ipAddress)) {
            return "本地";
        }
        // 可以根据 IP 段返回简单的位置信息
        return "未知";
    }
}
