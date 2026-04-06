package com.reading.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Book;
import com.reading.system.entity.BookCategory;
import com.reading.system.entity.BookContent;
import com.reading.system.service.BookService;
import com.reading.system.service.BookCategoryService;
import com.reading.system.service.BookContentService;
import com.reading.system.utils.FileUploadUtil;
import com.reading.system.utils.JwtUtil;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * 图书控制器
 */
@RestController
@RequestMapping("/book")
@CrossOrigin
public class BookController {
    
    @Autowired
    private BookService bookService;

    @Autowired
    private BookCategoryService categoryService;

    @Autowired
    private BookContentService bookContentService;

    @Autowired
    private FileUploadUtil fileUploadUtil;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 获取用户创作的图书列表
     */
    @GetMapping("/my")
    public Result<Page<Book>> getMyBooks(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        Page<Book> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Book> wrapper = new QueryWrapper<>();
        wrapper.eq("uploader_id", userId);
        wrapper.orderByDesc("created_time");
        Page<Book> result = bookService.page(page, wrapper);
        return Result.success(result);
    }

    /**
     * 获取图书列表（分页）
     */
    @GetMapping("/list")
    public Result<Page<Book>> getBookList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {
        
        Page<Book> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Book> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1); // 只显示已发布的图书
        
        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }
        
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("title", keyword).or().like("author", keyword));
        }
        
        wrapper.orderByDesc("created_time");
        Page<Book> result = bookService.page(page, wrapper);
        return Result.success(result);
    }
    
    /**
     * 上传图书
     */
    @PostMapping("/upload")
    public Result<String> uploadBook(@RequestParam("file") MultipartFile file,
                                   @RequestParam(value = "coverFile", required = false) MultipartFile coverFile,
                                   @ModelAttribute Book book,
                                   HttpServletRequest request) {
        try {
            // 获取当前用户 ID
            Long userId = getUserIdFromToken(request);
            if (userId == null) {
                return Result.error("请先登录");
            }

            // 上传图书文件
            String fileName = fileUploadUtil.uploadFile(file);
            String filePath = fileUploadUtil.getFilePath(fileName);

            // 处理封面图片
            String coverImageUrl = null;
            if (coverFile != null && !coverFile.isEmpty()) {
                coverImageUrl = fileUploadUtil.uploadFile(coverFile);
                book.setCoverImage(coverImageUrl);
            }

            // 设置文件大小和类型
            book.setFileSize(file.getSize());
            String originalName = file.getOriginalFilename();
            if (originalName != null) {
                String extension = FilenameUtils.getExtension(originalName).toLowerCase();
                book.setFileType(extension);
            }

            // 设置上传者 ID
            book.setUploaderId(userId);

            // 保存图书信息并解析章节内容（txt/docx 文件）
            if (bookService.uploadBookWithContent(book, fileName, filePath, book.getFileType())) {
                return Result.success("上传成功，等待审核");
            }
            // 如果保存失败，删除已上传的文件
            fileUploadUtil.deleteFile(fileName);
            if (coverImageUrl != null) {
                fileUploadUtil.deleteFile(coverImageUrl);
            }
            return Result.error("上传失败");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error(e.getMessage());
        }
    }
    
    /**
     * 下载图书
     */
    @GetMapping("/download/{id}")
    public void downloadBook(@PathVariable Long id, HttpServletResponse response) {
        Book book = bookService.getById(id);
        if (book != null && book.getStatus().equals(1)) {
            try {
                String filePath = fileUploadUtil.getFilePath(book.getFilePath());
                File file = new File(filePath);

                if (file.exists()) {
                    // 设置响应头 - 下载模式
                    response.setContentType("application/octet-stream");
                    response.setHeader("Content-Disposition",
                        "attachment; filename=\"" + book.getTitle() + "." + book.getFileType() + "\"");
                    response.setContentLength((int) file.length());

                    // 输出文件
                    FileInputStream fis = new FileInputStream(file);
                    OutputStream os = response.getOutputStream();

                    byte[] buffer = new byte[1024];
                    int len;
                    while ((len = fis.read(buffer)) != -1) {
                        os.write(buffer, 0, len);
                    }

                    fis.close();
                    os.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 在线预览图书（PDF 等在浏览器中打开）
     */
    @GetMapping("/preview/{id}")
    public void previewBook(@PathVariable Long id, HttpServletResponse response) {
        Book book = bookService.getById(id);
        if (book != null && book.getStatus().equals(1)) {
            try {
                String filePath = fileUploadUtil.getFilePath(book.getFilePath());
                File file = new File(filePath);

                if (file.exists()) {
                    // 根据文件类型设置 Content-Type
                    String contentType = "application/octet-stream";
                    if ("pdf".equalsIgnoreCase(book.getFileType())) {
                        contentType = "application/pdf";
                    } else if ("txt".equalsIgnoreCase(book.getFileType())) {
                        contentType = "text/html; charset=utf-8";
                        // TXT 文件使用 HTML 包装，提供更好的阅读体验
                        response.setContentType("text/html; charset=utf-8");
                        response.setHeader("Content-Disposition", "inline");
                        response.setHeader("X-Frame-Options", "SAMEORIGIN");

                        // 读取 txt 文件内容并转换为 HTML
                        java.io.BufferedReader reader = new java.io.BufferedReader(
                            new java.io.InputStreamReader(new java.io.FileInputStream(file), "UTF-8"));
                        StringBuilder content = new StringBuilder();
                        content.append("<!DOCTYPE html><html><head><meta charset='utf-8'>");
                        content.append("<style>body{font-family:Arial,sans-serif;padding:20px;white-space:pre-wrap;word-wrap:break-word;line-height:1.8;}p{margin:10px 0;text-indent:2em;}</style>");
                        content.append("</head><body>");

                        String line;
                        while ((line = reader.readLine()) != null) {
                            // 转义 HTML 特殊字符
                            line = line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
                            content.append("<p>").append(line).append("</p>");
                        }

                        content.append("</body></html>");

                        byte[] htmlContent = content.toString().getBytes("UTF-8");
                        response.setContentLength(htmlContent.length);
                        response.getOutputStream().write(htmlContent);
                        response.getOutputStream().flush();
                        reader.close();
                        return;
                    }

                    // 设置响应头 - 在线预览模式
                    response.setContentType(contentType);
                    response.setHeader("Content-Disposition",
                        "inline; filename=\"" + book.getTitle() + "." + book.getFileType() + "\"");
                    response.setContentLength((int) file.length());
                    response.setHeader("X-Content-Type-Options", "nosniff");
                    response.setHeader("X-Frame-Options", "SAMEORIGIN");

                    // 输出文件
                    FileInputStream fis = new FileInputStream(file);
                    OutputStream os = response.getOutputStream();

                    byte[] buffer = new byte[1024];
                    int len;
                    while ((len = fis.read(buffer)) != -1) {
                        os.write(buffer, 0, len);
                    }

                    fis.close();
                    os.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
    
    /**
     * 获取分类列表
     */
    @GetMapping("/categories")
    public Result<List<BookCategory>> getCategories() {
        return Result.success(categoryService.getCategoryTree());
    }
    
    /**
     * 搜索图书（支持全文检索和多种排序）
     */
    @GetMapping("/search")
    public Result<List<Book>> searchBooks(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Long categoryId,
                                        @RequestParam(defaultValue = "newest") String sortBy) {
        List<Book> books = bookService.searchBooks(keyword, categoryId, sortBy);
        return Result.success(books);
    }

    /**
     * 提交图书审核
     * 逻辑：
     * 1. 如果所有章节都是待审核状态（新建图书时上传的章节），则将图书直接设为已发布状态，章节全部设为已通过
     * 2. 如果有章节是已通过状态，但新增了待审核章节，则只提交新增章节审核，图书保持已发布状态
     */
    @PostMapping("/{id}/submit-audit")
    public Result<String> submitAudit(@PathVariable Long id, HttpServletRequest request) {
        try {
            Long userId = getUserIdFromToken(request);
            if (userId == null) {
                return Result.error("请先登录");
            }

            Book book = bookService.getById(id);
            if (book == null) {
                return Result.error("图书不存在");
            }

            // 检查是否为作者本人
            if (!book.getUploaderId().equals(userId)) {
                return Result.error("只能提交自己的图书");
            }

            // 检查是否有章节内容
            QueryWrapper<BookContent> chapterQuery = new QueryWrapper<>();
            chapterQuery.eq("book_id", id).eq("deleted", 0);
            Long chapterCount = bookContentService.count(chapterQuery);

            if (chapterCount == 0) {
                return Result.error("请先添加章节内容");
            }

            // 获取所有章节，检查状态
            List<BookContent> chapters = bookContentService.list(chapterQuery);
            boolean hasApprovedChapter = false; // 是否有已通过的章节
            boolean hasPendingChapter = false;  // 是否有待审核的章节

            for (BookContent chapter : chapters) {
                if (chapter.getStatus() == 1) {
                    hasApprovedChapter = true;
                } else if (chapter.getStatus() == 0) {
                    hasPendingChapter = true;
                }
            }

            if (!hasApprovedChapter && hasPendingChapter) {
                // 情况 1：所有章节都是待审核状态（新建图书时上传的章节）
                // 将所有章节设为已通过，图书直接设为已发布
                for (BookContent chapter : chapters) {
                    chapter.setStatus(1);
                    bookContentService.updateById(chapter);
                }
                book.setStatus(1); // 已发布
                book.setIsDraft(0);
                book.setRejectReason(null);
                bookService.updateById(book);
                return Result.success("图书已发布");
            } else if (hasApprovedChapter && hasPendingChapter) {
                // 情况 2：已有已通过的章节，但有新增待审核章节
                // 图书保持已发布状态，只提交新增章节审核
                book.setIsDraft(0);
                bookService.updateById(book);
                return Result.success("新增章节已提交审核");
            } else if (hasApprovedChapter && !hasPendingChapter) {
                // 所有章节都已通过，无需提交
                return Result.error("所有章节已通过审核，无需重复提交");
            } else {
                // 所有章节都是已驳回状态
                book.setStatus(0);
                book.setIsDraft(0);
                book.setRejectReason(null);
                bookService.updateById(book);
                return Result.success("提交成功，等待管理员审核");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("提交失败：" + e.getMessage());
        }
    }

    /**
     * 保存为草稿
     */
    @PostMapping("/{id}/save-draft")
    public Result<String> saveDraft(@PathVariable Long id, HttpServletRequest request) {
        try {
            Long userId = getUserIdFromToken(request);
            if (userId == null) {
                return Result.error("请先登录");
            }

            Book book = bookService.getById(id);
            if (book == null) {
                return Result.error("图书不存在");
            }

            // 检查是否为作者本人
            if (!book.getUploaderId().equals(userId)) {
                return Result.error("只能操作自己的图书");
            }

            // 保存为草稿
            book.setIsDraft(1);

            if (bookService.updateById(book)) {
                return Result.success("草稿保存成功");
            }
            return Result.error("保存失败");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("保存失败：" + e.getMessage());
        }
    }
    
    /**
     * 获取推荐图书
     */
    @GetMapping("/recommended")
    public Result<List<Book>> getRecommendedBooks(@RequestParam(defaultValue = "10") int size) {
        List<Book> books = bookService.getRecommendedBooks(null, size);
        return Result.success(books);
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
}