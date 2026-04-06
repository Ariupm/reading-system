package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Book;
import com.reading.system.entity.BookContent;
import com.reading.system.mapper.BookContentMapper;
import com.reading.system.mapper.BookMapper;
import com.reading.system.service.BookContentService;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 图书内容服务实现类
 */
@Service
public class BookContentServiceImpl extends ServiceImpl<BookContentMapper, BookContent> implements BookContentService {

    @Autowired
    private BookMapper bookMapper;

    // 章节匹配正则：匹配"第 X 章"格式
    // 使用完整的 UTF-8 字节数组定义，避免任何编码问题
    // 正则表达式：^第 [零一二三四五六七八九十百千万 0-9]+ 章
    private static final Pattern CHAPTER_PATTERN = Pattern.compile(
        new String(new byte[] {
            // ^第 (U+7B2C UTF-8: E7 AC AC)
            0x5e, (byte)0xe7, (byte)0xac, (byte)0xac,
            // [ (左括号)
            0x5b,
            // 零 (U+96F6 UTF-8: E9 9B B6)
            (byte)0xe9, (byte)0x9b, (byte)0xb6,
            // 一 (U+4E00 UTF-8: E4 B8 80)
            (byte)0xe4, (byte)0xb8, (byte)0x80,
            // 二 (U+4E8C UTF-8: E4 BA 8C)
            (byte)0xe4, (byte)0xba, (byte)0x8c,
            // 三 (U+4E09 UTF-8: E4 B8 89)
            (byte)0xe4, (byte)0xb8, (byte)0x89,
            // 四 (U+56DB UTF-8: E5 9B 9B)
            (byte)0xe5, (byte)0x9b, (byte)0x9b,
            // 五 (U+4E94 UTF-8: E4 B9 94)
            (byte)0xe4, (byte)0xb9, (byte)0x94,
            // 六 (U+516D UTF-8: E5 85 AD)
            (byte)0xe5, (byte)0x85, (byte)0xad,
            // 七 (U+4E03 UTF-8: E4 B8 83)
            (byte)0xe4, (byte)0xb8, (byte)0x83,
            // 八 (U+516B UTF-8: E5 85 AB)
            (byte)0xe5, (byte)0x85, (byte)0xab,
            // 九 (U+4E5D UTF-8: E4 B9 9D)
            (byte)0xe4, (byte)0xb9, (byte)0x9d,
            // 十 (U+5341 UTF-8: E5 8D 81)
            (byte)0xe5, (byte)0x8d, (byte)0x81,
            // 百 (U+767E UTF-8: E7 99 BE)
            (byte)0xe7, (byte)0x99, (byte)0xbe,
            // 千 (U+5343 UTF-8: E5 8D 83)
            (byte)0xe5, (byte)0x8d, (byte)0x83,
            // 万 (U+4E07 UTF-8: E4 B8 87)
            (byte)0xe4, (byte)0xb8, (byte)0x87,
            // 空格 0-9
            0x20, 0x30, 0x2d, 0x39,
            // ]+ 章 (U+7AE0 UTF-8: E7 AB A0)
            0x5d, 0x2b, (byte)0xe7, (byte)0xab, (byte)0xa0
        }, java.nio.charset.StandardCharsets.UTF_8),
        Pattern.CASE_INSENSITIVE
    );

    @Override
    public List<BookContent> listChapterTitles(Long bookId) {
        return baseMapper.listChapterTitles(bookId);
    }

    @Override
    public BookContent getChapterContent(Long bookId, Integer chapterIndex) {
        QueryWrapper<BookContent> wrapper = new QueryWrapper<>();
        wrapper.eq("book_id", bookId)
                .eq("chapter_index", chapterIndex)
                .eq("deleted", 0)
                .eq("status", 1);  // 只返回已审核通过的章节
        return this.getOne(wrapper);
    }

    @Override
    public BookContent getPreviousChapter(Long bookId, Integer currentChapterIndex) {
        QueryWrapper<BookContent> wrapper = new QueryWrapper<>();
        wrapper.eq("book_id", bookId)
                .lt("chapter_index", currentChapterIndex)
                .eq("deleted", 0)
                .eq("status", 1);  // 只返回已审核通过的章节
        wrapper.orderByDesc("chapter_index");
        wrapper.last("LIMIT 1");
        return this.getOne(wrapper);
    }

    @Override
    public BookContent getNextChapter(Long bookId, Integer currentChapterIndex) {
        QueryWrapper<BookContent> wrapper = new QueryWrapper<>();
        wrapper.eq("book_id", bookId)
                .gt("chapter_index", currentChapterIndex)
                .eq("deleted", 0)
                .eq("status", 1);  // 只返回已审核通过的章节
        wrapper.orderByAsc("chapter_index");
        wrapper.last("LIMIT 1");
        return this.getOne(wrapper);
    }

    @Override
    public int parseAndSaveContent(Long bookId, String filePath, String fileType) {
        File file = new File(filePath);
        if (!file.exists()) {
            return 0;
        }

        // 根据文件类型选择不同的解析方式
        int totalWordCount;
        if ("docx".equalsIgnoreCase(fileType)) {
            totalWordCount = parseDocxContent(bookId, file);
        } else {
            totalWordCount = parseTxtContent(bookId, filePath);
        }

        // 解析完成后，更新书籍的字数
        if (totalWordCount > 0) {
            Book book = new Book();
            book.setId(bookId);
            book.setWordCount(totalWordCount);
            bookMapper.updateById(book);
        }

        return totalWordCount;
    }

    /**
     * 解析 TXT 文件章节，返回总字数
     */
    private int parseTxtContent(Long bookId, String filePath) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath), java.nio.charset.StandardCharsets.UTF_8))) {

            List<BookContent> chapters = new ArrayList<>();
            StringBuilder currentContent = new StringBuilder();
            String currentChapterTitle = "第一章";
            int chapterIndex = 0;
            int totalWordCount = 0;
            String line;

            while ((line = reader.readLine()) != null) {
                String trimmedLine = line.trim();
                Matcher matcher = CHAPTER_PATTERN.matcher(trimmedLine);
                if (matcher.find()) {
                    // 保存上一章
                    if (currentContent.length() > 0) {
                        BookContent content = new BookContent();
                        content.setBookId(bookId);
                        content.setChapterIndex(chapterIndex);
                        content.setChapterTitle(currentChapterTitle);
                        content.setContent(currentContent.toString().trim());
                        content.setWordCount(currentContent.length());
                        totalWordCount += currentContent.length();
                        chapters.add(content);
                    }

                    // 新章节
                    chapterIndex++;
                    currentChapterTitle = line.trim();
                    currentContent = new StringBuilder();
                } else {
                    currentContent.append(line).append("\n");
                }
            }

            // 保存最后一章
            if (currentContent.length() > 0) {
                BookContent content = new BookContent();
                content.setBookId(bookId);
                content.setChapterIndex(chapterIndex);
                content.setChapterTitle(currentChapterTitle);
                content.setContent(currentContent.toString().trim());
                content.setWordCount(currentContent.length());
                totalWordCount += currentContent.length();
                chapters.add(content);
            }

            // 批量保存
            if (!chapters.isEmpty()) {
                this.saveBatch(chapters);
            }

            return totalWordCount;
        } catch (IOException e) {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 解析 DOCX 文件章节，返回总字数
     */
    private int parseDocxContent(Long bookId, File file) {
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(fis)) {

            List<BookContent> chapters = new ArrayList<>();
            StringBuilder currentContent = new StringBuilder();
            String currentChapterTitle = "第一章";
            int chapterIndex = 0;
            int totalWordCount = 0;

            // 遍历所有段落
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String text = paragraph.getText();
                if (text == null || text.trim().isEmpty()) {
                    continue;
                }

                Matcher matcher = CHAPTER_PATTERN.matcher(text.trim());
                if (matcher.find()) {
                    // 保存上一章
                    if (currentContent.length() > 0) {
                        BookContent content = new BookContent();
                        content.setBookId(bookId);
                        content.setChapterIndex(chapterIndex);
                        content.setChapterTitle(currentChapterTitle);
                        content.setContent(currentContent.toString().trim());
                        content.setWordCount(currentContent.length());
                        totalWordCount += currentContent.length();
                        chapters.add(content);
                    }

                    // 新章节
                    chapterIndex++;
                    currentChapterTitle = text.trim();
                    currentContent = new StringBuilder();
                } else {
                    currentContent.append(text).append("\n");
                }
            }

            // 保存最后一章
            if (currentContent.length() > 0) {
                BookContent content = new BookContent();
                content.setBookId(bookId);
                content.setChapterIndex(chapterIndex);
                content.setChapterTitle(currentChapterTitle);
                content.setContent(currentContent.toString().trim());
                content.setWordCount(currentContent.length());
                totalWordCount += currentContent.length();
                chapters.add(content);
            }

            // 批量保存
            if (!chapters.isEmpty()) {
                this.saveBatch(chapters);
            }

            return totalWordCount;
        } catch (IOException e) {
            e.printStackTrace();
            return 0;
        }
    }

    @Override
    public Integer getTotalWordCount(Long bookId) {
        // 使用 Mapper 原生 SQL 查询，避免聚合结果映射问题
        return baseMapper.getTotalWordCount(bookId);
    }

    @Override
    public void updateWordCount(Long bookId) {
        // 重新计算书籍的总字数
        Integer totalWordCount = getTotalWordCount(bookId);
        // 更新书籍的字数
        com.reading.system.entity.Book book = new com.reading.system.entity.Book();
        book.setId(bookId);
        book.setWordCount(totalWordCount);
        bookMapper.updateById(book);
    }

    @Override
    public List<BookContent> listChaptersForAudit(Integer pageNum, Integer pageSize) {
        // 查询待审核的章节（status=0），按创建时间倒序
        QueryWrapper<BookContent> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 0) // 待审核
                .eq("deleted", 0);
        wrapper.orderByDesc("id");

        // 分页查询
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<BookContent> page =
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize);
        com.baomidou.mybatisplus.core.metadata.IPage<BookContent> result =
            this.page(page, wrapper);

        return result.getRecords();
    }
}
