package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.SystemLog;

import java.util.List;

/**
 * 系统日志服务接口
 */
public interface SystemLogService extends IService<SystemLog> {

    /**
     * 获取最近的系统日志
     */
    List<SystemLog> getRecentLogs(int limit);

    /**
     * 记录系统日志
     */
    void log(String level, String module, String message, String operator, String ip);
}
