package com.reading.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Comment;
import com.reading.system.service.CommentService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人评论管理控制器
 */
@RestController
@RequestMapping("/comment")
@CrossOrigin
public class MyCommentController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 获取我的评论列表（分页，带筛选和排序）
     */
    @GetMapping("/my")
    public Result<Page<Comment>> getMyComments(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String sortBy,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }

            Page<Comment> comments = commentService.getUserCommentList(userId, pageNum, pageSize, type, sortBy);
            return Result.success(comments);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取我的评论详情（包含图书信息）
     */
    @GetMapping("/my/{commentId}")
    public Result<Map<String, Object>> getMyCommentDetail(
            @PathVariable Long commentId,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }

            Map<String, Object> data = commentService.getCommentDetailWithBook(commentId);
            if (data == null) {
                return Result.error("评论不存在");
            }

            Comment comment = (Comment) data.get("comment");
            if (!comment.getUserId().equals(userId)) {
                return Result.error("无权查看他人评论");
            }

            return Result.success(data);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 删除我的评论
     */
    @DeleteMapping("/my/{commentId}")
    public Result<String> deleteMyComment(
            @PathVariable Long commentId,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }

            boolean success = commentService.deleteUserComment(commentId, userId);
            if (success) {
                return Result.success("评论删除成功");
            }
            return Result.error("评论不存在或无权删除");
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    /**
     * 获取我收到的点赞总数
     */
    @GetMapping("/my/likes")
    public Result<Map<String, Integer>> getMyReceivedLikes(HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }

            int totalLikes = commentService.getReceivedLikeCount(userId);

            Map<String, Integer> data = new HashMap<>();
            data.put("totalLikes", totalLikes);

            return Result.success(data);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取我的评论回复（回复我的评论）
     */
    @GetMapping("/my/replies")
    public Result<List<Comment>> getMyCommentReplies(
            @RequestParam Long commentId,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }

            // 验证评论所有权
            Comment comment = commentService.getById(commentId);
            if (comment == null || !comment.getUserId().equals(userId)) {
                return Result.error("评论不存在或无权查看");
            }

            List<Comment> replies = commentService.getCommentReplies(commentId);
            return Result.success(replies);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取我的评论统计
     */
    @GetMapping("/my/stats")
    public Result<Map<String, Object>> getMyCommentStats(HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }

            Map<String, Object> stats = commentService.getUserCommentStats(userId);
            return Result.success(stats);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 更新我的评论
     */
    @PutMapping("/my/{commentId}")
    public Result<String> updateMyComment(
            @PathVariable Long commentId,
            @RequestBody Map<String, String> data,
            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }

            Comment comment = commentService.getById(commentId);
            if (comment == null) {
                return Result.error("评论不存在");
            }

            // 验证所有权
            if (!comment.getUserId().equals(userId)) {
                return Result.error("无权修改他人评论");
            }

            String content = data.get("content");
            if (content == null || content.trim().isEmpty()) {
                return Result.error("评论内容不能为空");
            }

            comment.setContent(content.trim());
            commentService.updateById(comment);

            return Result.success("评论修改成功");
        } catch (Exception e) {
            return Result.error("修改失败：" + e.getMessage());
        }
    }

    /**
     * 从请求中获取用户 ID
     */
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return jwtUtil.getUserIdFromToken(token);
        }
        return null;
    }
}
