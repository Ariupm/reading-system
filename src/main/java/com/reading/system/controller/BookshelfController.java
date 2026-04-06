package com.reading.system.controller;

import com.reading.system.common.Result;
import com.reading.system.entity.UserBookshelf;
import com.reading.system.service.UserBookshelfService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 用户书架控制器
 */
@RestController
@RequestMapping("/bookshelf")
@CrossOrigin
public class BookshelfController {
    
    @Autowired
    private UserBookshelfService bookshelfService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    /**
     * 获取用户书架列表
     */
    @GetMapping("/list")
    public Result<List<UserBookshelf>> getBookshelf(HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }
            
            List<UserBookshelf> bookshelf = bookshelfService.getUserBookshelf(userId);
            return Result.success(bookshelf);
        } catch (Exception e) {
            return Result.error("获取书架列表失败: " + e.getMessage());
        }
    }
    
    /**
     * 添加图书到书架
     */
    @PostMapping("/add")
    public Result<String> addToBookshelf(@RequestBody BookshelfRequest request, 
                                       HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }
            
            if (bookshelfService.addToBookshelf(userId, request.getBookId())) {
                return Result.success("添加成功");
            }
            return Result.error("添加失败");
        } catch (Exception e) {
            return Result.error("添加失败: " + e.getMessage());
        }
    }
    
    /**
     * 从书架移除图书
     */
    @DeleteMapping("/remove/{bookId}")
    public Result<String> removeFromBookshelf(@PathVariable Long bookId, 
                                            HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }
            
            if (bookshelfService.removeFromBookshelf(userId, bookId)) {
                return Result.success("移除成功");
            }
            return Result.error("移除失败");
        } catch (Exception e) {
            return Result.error("移除失败: " + e.getMessage());
        }
    }
    
    /**
     * 检查图书是否在书架中
     */
    @GetMapping("/check/{bookId}")
    public Result<Boolean> checkBookInBookshelf(@PathVariable Long bookId, 
                                              HttpServletRequest request) {
        try {
            Long userId = getUserIdFromRequest(request);
            if (userId == null) {
                return Result.error("未登录");
            }
            
            boolean isInBookshelf = bookshelfService.isInBookshelf(userId, bookId);
            return Result.success(isInBookshelf);
        } catch (Exception e) {
            return Result.error("检查失败: " + e.getMessage());
        }
    }
    
    /**
     * 从请求中获取用户ID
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
     * 书架操作请求类
     */
    public static class BookshelfRequest {
        private Long bookId;
        
        public Long getBookId() {
            return bookId;
        }
        
        public void setBookId(Long bookId) {
            this.bookId = bookId;
        }
    }
}