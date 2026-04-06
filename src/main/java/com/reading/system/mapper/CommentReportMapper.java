package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.CommentReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 评论举报 Mapper 接口
 */
@Mapper
public interface CommentReportMapper extends BaseMapper<CommentReport> {

    /**
     * 查询待处理的举报列表（关联用户和评论）
     */
    @Select("SELECT cr.*, u.username, c.content AS commentContent " +
            "FROM comment_report cr " +
            "LEFT JOIN user u ON cr.user_id = u.id " +
            "LEFT JOIN comment c ON cr.comment_id = c.id " +
            "WHERE cr.status = 0 " +
            "ORDER BY cr.created_time DESC")
    List<CommentReport> selectPendingReports();
}
