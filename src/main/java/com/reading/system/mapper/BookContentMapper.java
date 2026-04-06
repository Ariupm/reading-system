package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.BookContent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 图书内容 Mapper
 */
@Mapper
public interface BookContentMapper extends BaseMapper<BookContent> {

    /**
     * 根据图书 ID 获取已审核通过的章节标题
     */
    @Select("SELECT id, chapter_index, chapter_title, word_count, status FROM book_content WHERE book_id = #{bookId} AND deleted = 0 AND status = 1 ORDER BY chapter_index ASC")
    List<BookContent> listChapterTitles(@Param("bookId") Long bookId);

    /**
     * 获取图书总字数
     */
    @Select("SELECT COALESCE(SUM(word_count), 0) as total FROM book_content WHERE book_id = #{bookId} AND deleted = 0")
    Integer getTotalWordCount(@Param("bookId") Long bookId);
}
