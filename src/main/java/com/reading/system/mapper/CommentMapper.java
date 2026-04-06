package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 评论 Mapper 接口
 */
@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    /**
     * 获取用户评论收到的总点赞数
     */
    @Select("SELECT COALESCE(SUM(like_count), 0) FROM comment WHERE user_id = #{userId} AND deleted = 0 AND status = 1")
    Integer sumReceivedLikes(@Param("userId") Long userId);
}
