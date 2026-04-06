package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Book;
import com.reading.system.entity.Comment;
import com.reading.system.entity.Note;
import com.reading.system.entity.User;
import com.reading.system.mapper.BookMapper;
import com.reading.system.mapper.CommentMapper;
import com.reading.system.mapper.NoteMapper;
import com.reading.system.mapper.NoteCommentMapper;
import com.reading.system.mapper.UserMapper;
import com.reading.system.entity.NoteComment;
import com.reading.system.service.CommentService;
import com.reading.system.service.NoteCommentService;
import com.reading.system.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论服务实现类
 */
@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private NoteMapper noteMapper;

    @Autowired
    private NoteCommentService noteCommentService;

    @Autowired
    private NoteCommentMapper noteCommentMapper;

    @Autowired
    private NotificationService notificationService;

    @Override
    public Page<Comment> getUserComments(Long userId, Integer pageNum, Integer pageSize) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("deleted", 0)
                .orderByDesc("created_time");
        return this.page(page, wrapper);
    }

    @Override
    public Map<String, Object> getCommentDetailWithBook(Long commentId) {
        Map<String, Object> result = new HashMap<>();

        Comment comment = this.getById(commentId);
        if (comment == null) {
            return null;
        }

        result.put("comment", comment);

        // 获取图书信息
        Book book = bookMapper.selectById(comment.getBookId());
        result.put("book", book);

        return result;
    }

    @Override
    public boolean deleteUserComment(Long commentId, Long userId) {
        Comment comment = this.getById(commentId);
        if (comment == null) {
            return false;
        }

        // 验证所有权
        if (!comment.getUserId().equals(userId)) {
            return false;
        }

        // 使用 removeById 进行逻辑删除（@TableLogic 注解会自动处理）
        return this.removeById(commentId);
    }

    @Override
    public int getReceivedLikeCount(Long userId) {
        // 获取用户所有评论的点赞总数
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("deleted", 0)
                .select("SUM(like_count) as total");

        Comment result = this.getOne(wrapper, false);
        return result != null ? result.getLikeCount() : 0;
    }

    @Override
    public List<Comment> getCommentReplies(Long commentId) {
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("parent_id", commentId)
                .eq("deleted", 0)
                .eq("status", 1)
                .orderByAsc("created_time");
        return this.list(wrapper);
    }

    @Override
    public User getUserById(Long userId) {
        return userMapper.selectById(userId);
    }

    @Override
    public void updateBookRating(Long bookId) {
        // 计算该图书所有评论的平均评分
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("book_id", bookId)
                .eq("status", 1)
                .eq("deleted", 0);

        List<Comment> comments = this.list(wrapper);
        if (comments != null && !comments.isEmpty()) {
            // 计算平均评分
            int totalRating = 0;
            for (Comment comment : comments) {
                if (comment.getRating() != null) {
                    totalRating += comment.getRating();
                }
            }
            double averageRating = (double) totalRating / comments.size();

            // 更新图书评分
            Book book = bookMapper.selectById(bookId);
            if (book != null) {
                book.setRating(new java.math.BigDecimal(String.valueOf(averageRating)));
                book.setRatingCount(comments.size());
                bookMapper.updateById(book);
            }
        }
    }

    @Override
    public Map<String, Object> getRepliesByParentId(Long parentId, Integer pageNum, Integer pageSize) {
        Map<String, Object> result = new HashMap<>();

        // 查询直接回复主评论的回复（第一层回复）
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("parent_id", parentId)
                .eq("deleted", 0)
                .eq("status", 1)
                .orderByAsc("created_time");

        Page<Comment> page = new Page<>(pageNum, pageSize);
        Page<Comment> resultPage = this.page(page, wrapper);

        // 为每个回复填充用户信息
        List<Comment> replies = resultPage.getRecords();

        // 预先加载主评论信息
        Comment mainComment = this.getById(parentId);
        Long mainCommentUserId = mainComment != null ? mainComment.getUserId() : null;

        for (Comment reply : replies) {
            User user = userMapper.selectById(reply.getUserId());
            if (user != null) {
                reply.setUserNickname(user.getNickname());
                reply.setUserAvatar(user.getAvatar());
            }

            // 获取回复对象的用户名
            Long targetUserId;
            if (reply.getParentId() != null && reply.getParentId().equals(parentId)) {
                // 回复的是主评论
                targetUserId = mainCommentUserId;
            } else if (reply.getParentId() != null) {
                // 回复的是另一条回复
                Comment targetReply = this.getById(reply.getParentId());
                targetUserId = targetReply != null ? targetReply.getUserId() : null;
            } else {
                targetUserId = null;
            }

            if (targetUserId != null) {
                User targetUser = userMapper.selectById(targetUserId);
                if (targetUser != null) {
                    reply.setReplyToNickname(targetUser.getNickname());
                }
            }

            // 加载该回复的子回复（嵌套回复）
            List<Comment> childReplies = getChildReplies(reply.getId(), mainCommentUserId);
            reply.setChildReplies(childReplies);
        }

        result.put("list", replies);
        result.put("total", resultPage.getTotal());
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);

        return result;
    }

    /**
     * 递归获取子回复
     */
    private List<Comment> getChildReplies(Long parentId, Long mainCommentUserId) {
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("parent_id", parentId)
                .eq("deleted", 0)
                .eq("status", 1)
                .orderByAsc("created_time");

        List<Comment> childReplies = this.list(wrapper);

        for (Comment childReply : childReplies) {
            // 填充用户信息
            User user = userMapper.selectById(childReply.getUserId());
            if (user != null) {
                childReply.setUserNickname(user.getNickname());
                childReply.setUserAvatar(user.getAvatar());
            }

            // 获取回复对象的用户名
            Comment parentReply = this.getById(childReply.getParentId());
            if (parentReply != null) {
                User targetUser = userMapper.selectById(parentReply.getUserId());
                if (targetUser != null) {
                    childReply.setReplyToNickname(targetUser.getNickname());
                }
            }

            // 递归加载更深层的子回复
            List<Comment> grandchildReplies = getChildReplies(childReply.getId(), mainCommentUserId);
            childReply.setChildReplies(grandchildReplies);
        }

        return childReplies;
    }

    @Override
    public Map<String, Object> getUserCommentStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 总评论数（书籍评论 + 笔记评论）
        QueryWrapper<Comment> totalWrapper = new QueryWrapper<>();
        totalWrapper.eq("user_id", userId)
                .eq("deleted", 0);
        long bookCommentsCount = this.count(totalWrapper);

        // 书籍评论数
        QueryWrapper<Comment> bookWrapper = new QueryWrapper<>();
        bookWrapper.eq("user_id", userId)
                .eq("deleted", 0)
                .isNotNull("book_id");
        long bookComments = this.count(bookWrapper);

        // 笔记评论数（从 NoteComment 表获取，排除已删除的 status!=2）
        QueryWrapper<NoteComment> noteWrapper = new QueryWrapper<>();
        noteWrapper.eq("user_id", userId)
                .ne("status", 2);
        long noteComments = noteCommentService.count(noteWrapper);

        // 总评论数 = 书籍评论 + 笔记评论
        long totalComments = bookCommentsCount + noteComments;

        // 收到的点赞总数（书籍评论的 like_count 总和 + 笔记评论的 like_count 总和）
        long receivedLikes = 0;

        // 书籍评论收到的点赞（只统计已审核的）
        Integer bookLikes = commentMapper.sumReceivedLikes(userId);
        if (bookLikes != null) {
            receivedLikes += bookLikes;
        }

        // 笔记评论收到的点赞（只统计正常的 status=1）
        Integer noteLikes = noteCommentMapper.sumReceivedLikes(userId);
        if (noteLikes != null) {
            receivedLikes += noteLikes;
        }

        stats.put("totalComments", totalComments);
        stats.put("bookComments", bookComments);
        stats.put("noteComments", noteComments);
        stats.put("receivedLikes", receivedLikes);

        return stats;
    }

    @Override
    public Page<Comment> getUserCommentList(Long userId, Integer pageNum, Integer pageSize, String type, String sortBy) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("deleted", 0);

        // 根据类型过滤
        if ("book".equals(type)) {
            wrapper.isNotNull("book_id");
        } else if ("note".equals(type)) {
            wrapper.isNotNull("note_id");
        }

        // 根据排序方式排序
        if ("likes".equals(sortBy)) {
            wrapper.orderByDesc("like_count");
        } else if ("replies".equals(sortBy)) {
            wrapper.orderByDesc("reply_count");
        } else {
            wrapper.orderByDesc("created_time");
        }

        Page<Comment> commentPage = this.page(page, wrapper);

        // 为每条评论添加图书标题或笔记标题
        List<Comment> comments = commentPage.getRecords();
        for (Comment comment : comments) {
            if (comment.getBookId() != null) {
                Book book = bookMapper.selectById(comment.getBookId());
                if (book != null) {
                    comment.setBookTitle(book.getTitle());
                }
            } else if (comment.getNoteId() != null) {
                Note note = noteMapper.selectById(comment.getNoteId());
                if (note != null) {
                    comment.setNoteTitle(note.getTitle());
                }
            }
        }

        return commentPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendCommentReplyNotification(Long commentId, Long replyUserId) {
        try {
            // 获取原评论
            Comment comment = this.getById(commentId);
            if (comment == null) {
                return;
            }

            // 获取回复用户的昵称
            User replyUser = userMapper.selectById(replyUserId);
            String replyUserNickname = replyUser != null ? replyUser.getNickname() : "某用户";

            // 构建通知内容
            String title = "新回复提醒";
            String message = "用户\"" + replyUserNickname + "\"回复了您的评论";

            // 发送通知
            notificationService.createNotification(comment.getUserId(), "comment", title, message);
        } catch (Exception e) {
            // 记录日志但不影响主流程
            e.printStackTrace();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendCommentLikeNotification(Long commentId, Long likeUserId) {
        try {
            // 获取原评论
            Comment comment = this.getById(commentId);
            if (comment == null) {
                return;
            }

            // 获取点赞用户的昵称
            User likeUser = userMapper.selectById(likeUserId);
            String likeUserNickname = likeUser != null ? likeUser.getNickname() : "某用户";

            // 构建通知内容
            String title = "点赞提醒";
            String message = "用户\"" + likeUserNickname + "\"赞了您的评论";

            // 发送通知
            notificationService.createNotification(comment.getUserId(), "like", title, message);
        } catch (Exception e) {
            // 记录日志但不影响主流程
            e.printStackTrace();
        }
    }
}