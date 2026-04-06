package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.CommentReport;
import com.reading.system.mapper.CommentReportMapper;
import com.reading.system.service.CommentReportService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论举报服务实现类
 */
@Service
public class CommentReportServiceImpl extends ServiceImpl<CommentReportMapper, CommentReport> implements CommentReportService {

    @Override
    public boolean reportComment(Long userId, Long commentId, String reason) {
        // 检查是否已举报过
        QueryWrapper<CommentReport> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("comment_id", commentId);
        if (count(wrapper) > 0) {
            return false;
        }

        // 创建举报记录
        CommentReport report = new CommentReport();
        report.setCommentId(commentId);
        report.setUserId(userId);
        report.setReason(reason);
        report.setStatus(0); // 待处理
        report.setCreatedTime(LocalDateTime.now());
        report.setUpdatedTime(LocalDateTime.now());

        return save(report);
    }

    @Override
    public List<CommentReport> getPendingReports() {
        // 使用自定义 SQL 查询，关联用户表和评论表
        return baseMapper.selectPendingReports();
    }

    @Override
    public boolean handleReport(Long reportId, Integer status, String handleResult) {
        CommentReport report = getById(reportId);
        if (report == null) {
            return false;
        }

        report.setStatus(status);
        report.setHandleResult(handleResult);
        report.setUpdatedTime(LocalDateTime.now());

        return updateById(report);
    }

    @Override
    public int getPendingReportCount() {
        QueryWrapper<CommentReport> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 0);
        return Math.toIntExact(count(wrapper));
    }
}
