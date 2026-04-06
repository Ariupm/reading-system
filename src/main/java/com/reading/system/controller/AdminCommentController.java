package com.reading.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Comment;
import com.reading.system.entity.CommentReport;
import com.reading.system.service.CommentReportService;
import com.reading.system.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论审核管理控制器
 */
@RestController
@RequestMapping("/admin/comments")
@CrossOrigin
public class AdminCommentController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private CommentReportService commentReportService;

    /**
     * 评论列表（分页 + 多条件查询）
     */
    @GetMapping
    public Result<Page<Comment>> getCommentList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long bookId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();

        if (bookId != null) {
            wrapper.eq("book_id", bookId);
        }

        if (userId != null) {
            wrapper.eq("user_id", userId);
        }

        if (status != null) {
            wrapper.eq("status", status);
        }

        if (startDate != null && !startDate.isEmpty()) {
            wrapper.ge("created_time", LocalDateTime.parse(startDate + "T00:00:00"));
        }

        if (endDate != null && !endDate.isEmpty()) {
            wrapper.le("created_time", LocalDateTime.parse(endDate + "T23:59:59"));
        }

        wrapper.orderByDesc("created_time");

        Page<Comment> result = commentService.page(page, wrapper);
        return Result.success(result);
    }

    /**
     * 获取评论详情
     */
    @GetMapping("/{id}")
    public Result<Comment> getCommentDetail(@PathVariable Long id) {
        Comment comment = commentService.getById(id);
        if (comment == null) {
            return Result.error("评论不存在");
        }
        return Result.success(comment);
    }

    /**
     * 审核评论（通过/驳回）
     */
    @PutMapping("/{id}/audit")
    public Result<String> auditComment(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        Comment comment = commentService.getById(id);
        if (comment == null) {
            return Result.error("评论不存在");
        }

        Integer status = (Integer) request.get("status");
        comment.setStatus(status);

        if (commentService.updateById(comment)) {
            return Result.success("审核成功");
        }
        return Result.error("审核失败");
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/{id}")
    public Result<String> deleteComment(@PathVariable Long id) {
        Comment comment = commentService.getById(id);
        if (comment == null) {
            return Result.error("评论不存在");
        }

        if (commentService.removeById(id)) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }

    /**
     * 批量删除评论
     */
    @DeleteMapping("/batch")
    public Result<String> batchDeleteComments(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的评论");
        }

        if (commentService.removeBatchByIds(ids)) {
            return Result.success("批量删除成功");
        }
        return Result.error("批量删除失败");
    }

    /**
     * 获取举报列表
     */
    @GetMapping("/reports")
    public Result<List<CommentReport>> getReportList() {
        List<CommentReport> reports = commentReportService.getPendingReports();
        return Result.success(reports);
    }

    /**
     * 处理举报
     */
    @PutMapping("/reports/{id}/handle")
    public Result<String> handleReport(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        Integer status = (Integer) request.get("status");
        String handleResult = (String) request.get("handleResult");

        if (commentReportService.handleReport(id, status, handleResult)) {
            // 如果驳回举报，status=2；如果处理通过，删除评论并 status=1
            if (status == 1) {
                // 删除评论
                QueryWrapper<CommentReport> wrapper = new QueryWrapper<>();
                wrapper.eq("id", id);
                CommentReport report = commentReportService.getById(id);
                if (report != null) {
                    commentService.removeById(report.getCommentId());
                }
            }
            return Result.success("处理成功");
        }
        return Result.error("处理失败");
    }

    /**
     * 评论统计
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getCommentStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalComments = commentService.count();

        QueryWrapper<Comment> status1Wrapper = new QueryWrapper<>();
        status1Wrapper.eq("status", 1);
        long approvedComments = commentService.count(status1Wrapper);

        QueryWrapper<Comment> status0Wrapper = new QueryWrapper<>();
        status0Wrapper.eq("status", 0);
        long pendingComments = commentService.count(status0Wrapper);

        int pendingReports = commentReportService.getPendingReportCount();

        stats.put("totalComments", totalComments);
        stats.put("approvedComments", approvedComments);
        stats.put("pendingComments", pendingComments);
        stats.put("pendingReports", pendingReports);

        return Result.success(stats);
    }
}
