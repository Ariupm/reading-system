package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.BookContent;

import java.util.List;

/**
 * 图书内容服务接口
 */
public interface BookContentService extends IService<BookContent> {

    /**
     * 获取图书章节列表（仅标题）
     */
    List<BookContent> listChapterTitles(Long bookId);

    /**
     * 获取章节内容
     */
    BookContent getChapterContent(Long bookId, Integer chapterIndex);

    /**
     * 获取上一章节
     */
    BookContent getPreviousChapter(Long bookId, Integer currentChapterIndex);

    /**
     * 获取下一章节
     */
    BookContent getNextChapter(Long bookId, Integer currentChapterIndex);

    /**
     * 解析并保存图书内容（TXT/DOCX 文件按章节分割），返回总字数
     */
    int parseAndSaveContent(Long bookId, String filePath, String fileType);

    /**
     * 获取书籍总字数
     */
    Integer getTotalWordCount(Long bookId);

    /**
     * 更新书籍的总字数（从 book_content 表重新计算）
     */
    void updateWordCount(Long bookId);

    /**
     * 获取待审核章节列表（管理员用）
     */
    List<BookContent> listChaptersForAudit(Integer pageNum, Integer pageSize);
}
