package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.SystemLog;
import com.reading.system.mapper.SystemLogMapper;
import com.reading.system.service.SystemLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统日志服务实现类
 */
@Service
public class SystemLogServiceImpl extends ServiceImpl<SystemLogMapper, SystemLog> implements SystemLogService {

    @Override
    public List<SystemLog> getRecentLogs(int limit) {
        QueryWrapper<SystemLog> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("created_time");
        wrapper.last("LIMIT " + limit);
        return list(wrapper);
    }

    @Override
    public void log(String level, String module, String message, String operator, String ip) {
        SystemLog log = new SystemLog();
        log.setLevel(level);
        log.setModule(module);
        log.setMessage(message);
        log.setOperator(operator);
        log.setIp(ip);
        log.setCreatedTime(LocalDateTime.now());
        save(log);
    }
}
