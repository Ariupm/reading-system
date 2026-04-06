package com.reading.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.NoteLike;
import com.reading.system.mapper.NoteLikeMapper;
import com.reading.system.service.NoteLikeService;
import org.springframework.stereotype.Service;

/**
 * 心情笔记点赞服务实现类
 */
@Service
public class NoteLikeServiceImpl extends ServiceImpl<NoteLikeMapper, NoteLike> implements NoteLikeService {
}
