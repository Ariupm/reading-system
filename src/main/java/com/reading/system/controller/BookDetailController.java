package com.reading.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.reading.system.common.Result;
import com.reading.system.entity.Book;
import com.reading.system.entity.Comment;
import com.reading.system.entity.User;
import com.reading.system.service.BookService;
import com.reading.system.service.CommentService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 图书详情控制器
 */
@RestController
@RequestMapping("/book/detail")
@CrossOrigin
public class BookDetailController {

    @Autowired
    private BookService bookService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 获取图书详情
     */
    @GetMapping("/{id}")
    public Result<Book> getBookDetail(@PathVariable Long id, HttpServletRequest request) {
        Book book = bookService.getById(id);
        if (book == null) {
            return Result.error("图书不存在");
        }

        // 已发布的图书：任何人都可以查看
        if (book.getStatus().equals(1)) {
            // 增加浏览次数
            bookService.increaseViewCount(id);
            return Result.success(book);
        }

        // 未发布的图书：只有作者本人可以查看
        Long userId = getUserIdFromToken(request);
        if (userId != null && userId.equals(book.getUploaderId())) {
            return Result.success(book);
        }

        // 其他情况返回图书不存在（避免泄露未审核图书信息）
        return Result.error("图书不存在或未发布");
    }

    /**
     * 从 token 中获取用户 ID
     */
    private Long getUserIdFromToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return jwtUtil.getUserIdFromToken(token);
        }
        return null;
    }

    /**
     * 获取图书评论
     */
    @GetMapping("/{id}/comments")
    public Result<List<Comment>> getBookComments(@PathVariable Long id,
                                               @RequestParam(defaultValue = "1") Integer pageNum,
                                               @RequestParam(defaultValue = "10") Integer pageSize) {
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("book_id", id);
        wrapper.eq("parent_id", 0); // 只获取一级评论
        wrapper.eq("status", 1); // 只显示已发布的评论
        wrapper.orderByDesc("created_time");

        // 获取评论列表
        List<Comment> comments = commentService.list(wrapper);

        // 关联查询用户信息和回复列表
        if (comments != null && !comments.isEmpty()) {
            for (Comment comment : comments) {
                if (comment.getUserId() != null) {
                    User user = commentService.getUserById(comment.getUserId());
                    if (user != null) {
                        comment.setUserNickname(user.getNickname());
                        comment.setUserAvatar(user.getAvatar());
                    }
                }
                // 获取该评论的回复列表
                List<Comment> replies = commentService.getCommentReplies(comment.getId());
                if (replies != null && !replies.isEmpty()) {
                    for (Comment reply : replies) {
                        if (reply.getUserId() != null) {
                            User user = commentService.getUserById(reply.getUserId());
                            if (user != null) {
                                reply.setUserNickname(user.getNickname());
                                reply.setUserAvatar(user.getAvatar());
                            }
                        }
                        // 获取回复对象的昵称
                        Comment parentComment = commentService.getById(comment.getId());
                        if (parentComment != null) {
                            User parentUser = commentService.getUserById(parentComment.getUserId());
                            if (parentUser != null) {
                                reply.setReplyToNickname(parentUser.getNickname());
                            }
                        }
                    }
                }
                comment.setReplies(replies);
            }
        }

        return Result.success(comments);
    }

    /**
     * 发表评论
     */
    @PostMapping("/{id}/comment")
    public Result<String> addComment(@PathVariable Long id,
                                   @RequestBody Comment comment,
                                   HttpServletRequest request) {
        // 从 token 中获取用户 ID
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            Long userId = jwtUtil.getUserIdFromToken(token);
            comment.setUserId(userId);
        }

        comment.setBookId(id);
        comment.setStatus(1); // 默认已发布状态
        comment.setLikeCount(0);

        if (commentService.save(comment)) {
            // 评论保存成功后，更新图书评分
            commentService.updateBookRating(id);
            return Result.success("评论发表成功");
        }
        return Result.error("评论发表失败");
    }
}