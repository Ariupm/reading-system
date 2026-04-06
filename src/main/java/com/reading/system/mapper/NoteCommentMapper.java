package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.NoteComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 心情笔记评论 Mapper 接口
 */
@Mapper
public interface NoteCommentMapper extends BaseMapper<NoteComment> {

    /**
     * 获取用户笔记评论收到的总点赞数
     */
    @Select("SELECT COALESCE(SUM(like_count), 0) FROM note_comment WHERE user_id = #{userId} AND status = 1")
    Integer sumReceivedLikes(@Param("userId") Long userId);
}
