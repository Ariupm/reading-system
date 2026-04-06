package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.CommentReport;

import java.util.List;

/**
 * 评论举报服务接口
 */
public interface CommentReportService extends IService<CommentReport> {

    /**
     * 举报评论
     */
    boolean reportComment(Long userId, Long commentId, String reason);

    /**
     * 获取待处理的举报列表
     */
    List<CommentReport> getPendingReports();

    /**
     * 处理举报
     */
    boolean handleReport(Long reportId, Integer status, String handleResult);

    /**
     * 获取举报数量
     */
    int getPendingReportCount();
}
