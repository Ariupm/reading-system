package com.reading.system.controller;

import com.reading.system.common.Result;
import com.reading.system.entity.Comment;
import com.reading.system.service.CommentLikeService;
import com.reading.system.service.CommentReportService;
import com.reading.system.service.CommentService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 评论互动控制器
 */
@RestController
@RequestMapping("/comment")
@CrossOrigin
public class CommentInteractionController {

    @Autowired
    private CommentLikeService commentLikeService;

    @Autowired
    private CommentReportService commentReportService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 回复评论
     */
    @PostMapping("/{commentId}/reply")
    public Result<String> replyComment(@PathVariable Long commentId,
                                       @RequestBody ReplyRequest request,
                                       HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("请先登录");
            }

            // commentId 是主评论 ID
            Comment parentComment = commentService.getById(commentId);
            if (parentComment == null) {
                return Result.error("评论不存在");
            }

            // 如果指定了 parentId（回复的是某条回复），验证该回复属于主评论
            Long replyParentId = commentId;  // 默认 parentId 为主评论 ID
            if (request.getParentId() != null) {
                Comment targetReply = commentService.getById(request.getParentId());
                if (targetReply == null || !targetReply.getParentId().equals(commentId)) {
                    return Result.error("目标回复不存在或不属于该评论");
                }
                replyParentId = request.getParentId();
            }

            // 创建回复评论
            Comment reply = new Comment();
            reply.setBookId(parentComment.getBookId());
            reply.setNoteId(parentComment.getNoteId());
            reply.setUserId(userId);
            reply.setParentId(replyParentId);  // 使用正确的 parentId
            reply.setContent(request.getContent());
            reply.setRating(0); // 回复不需要评分
            reply.setStatus(1); // 默认状态为已审核
            reply.setLikeCount(0);

            if (commentService.save(reply)) {
                // 更新主评论的回复数（只有当回复的是主评论时才增加）
                if (replyParentId.equals(commentId)) {
                    parentComment.setReplyCount((parentComment.getReplyCount() != null ? parentComment.getReplyCount() : 0) + 1);
                    commentService.updateById(parentComment);

                    // 发送回复通知
                    commentService.sendCommentReplyNotification(commentId, userId);
                }
                return Result.success("回复成功");
            }
            return Result.error("回复失败");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("回复失败：" + e.getMessage());
        }
    }

    /**
     * 获取评论的回复列表
     */
    @GetMapping("/{commentId}/replies")
    public Result<Map<String, Object>> getReplies(@PathVariable Long commentId,
                                                   @RequestParam(defaultValue = "1") Integer pageNum,
                                                   @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            Map<String, Object> result = commentService.getRepliesByParentId(commentId, pageNum, pageSize);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error("获取回复失败：" + e.getMessage());
        }
    }

    /**
     * 点赞评论
     */
    @PostMapping("/{commentId}/like")
    public Result<String> likeComment(@PathVariable Long commentId, HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            boolean success = commentLikeService.likeComment(userId, commentId);
            if (success) {
                return Result.success("点赞成功");
            }
            return Result.error("您已点赞过");
        } catch (Exception e) {
            return Result.error("点赞失败：" + e.getMessage());
        }
    }

    /**
     * 取消点赞
     */
    @DeleteMapping("/{commentId}/like")
    public Result<String> unlikeComment(@PathVariable Long commentId, HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            boolean success = commentLikeService.unlikeComment(userId, commentId);
            if (success) {
                return Result.success("已取消点赞");
            }
            return Result.error("取消失败");
        } catch (Exception e) {
            return Result.error("取消失败：" + e.getMessage());
        }
    }

    /**
     * 检查是否已点赞
     */
    @GetMapping("/{commentId}/like/check")
    public Result<Map<String, Object>> checkLikeStatus(@PathVariable Long commentId, HttpServletRequest httpRequest) {
        Map<String, Object> result = new HashMap<>();

        Long userId = getUserIdFromRequest(httpRequest);
        if (userId != null) {
            boolean hasLiked = commentLikeService.hasLiked(userId, commentId);
            result.put("hasLiked", hasLiked);
        } else {
            result.put("hasLiked", false);
        }

        result.put("likeCount", commentLikeService.getLikeCount(commentId));

        return Result.success(result);
    }

    /**
     * 举报评论
     */
    @PostMapping("/{commentId}/report")
    public Result<String> reportComment(@PathVariable Long commentId,
                                        @RequestBody ReportRequest request,
                                        HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            String reason = request.getReason() != null ? request.getReason() : "恶意评论";
            boolean success = commentReportService.reportComment(userId, commentId, reason);

            if (success) {
                return Result.success("举报已提交，感谢你的反馈");
            }
            return Result.error("您已举报过该评论");
        } catch (Exception e) {
            return Result.error("举报失败：" + e.getMessage());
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

    /**
     * 回复请求实体
     */
    public static class ReplyRequest {
        private String content;
        private Long parentId;  // 可选，用于指定回复的是哪条回复

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public Long getParentId() { return parentId; }
        public void setParentId(Long parentId) { this.parentId = parentId; }
    }

    /**
     * 举报请求实体
     */
    public static class ReportRequest {
        private String reason;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
