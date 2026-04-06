package com.reading.system.utils;

import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 文件上传工具类
 */
@Component
public class FileUploadUtil {
    
    @Value("${file.upload.path}")
    private String uploadPath;
    
    @Value("${file.upload.max-size}")
    private Long maxSize;
    
    // 支持的文件类型
    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(
        "txt", "pdf", "epub", "doc", "docx", "jpg", "jpeg", "png", "gif"
    );
    
    /**
     * 上传文件
     */
    public String uploadFile(MultipartFile file) throws IOException {
        // 检查文件是否为空
        if (file.isEmpty()) {
            throw new RuntimeException("文件不能为空");
        }
        
        // 检查文件大小
        if (file.getSize() > maxSize) {
            throw new RuntimeException("文件大小超出限制");
        }
        
        // 获取文件扩展名
        String extension = FilenameUtils.getExtension(file.getOriginalFilename()).toLowerCase();
        
        // 检查文件类型
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new RuntimeException("不支持的文件类型");
        }
        
        // 创建上传目录
        Path uploadDir = Paths.get(uploadPath);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }
        
        // 生成唯一文件名
        String fileName = UUID.randomUUID().toString() + "." + extension;
        Path filePath = uploadDir.resolve(fileName);
        
        // 保存文件
        Files.write(filePath, file.getBytes());
        
        return fileName;
    }
    
    /**
     * 删除文件
     */
    public boolean deleteFile(String fileName) {
        try {
            Path filePath = Paths.get(uploadPath, fileName);
            return Files.deleteIfExists(filePath);
        } catch (IOException e) {
            return false;
        }
    }
    
    /**
     * 获取文件完整路径
     */
    public String getFilePath(String fileName) {
        return Paths.get(uploadPath, fileName).toString();
    }
    
    /**
     * 检查文件是否存在
     */
    public boolean fileExists(String fileName) {
        Path filePath = Paths.get(uploadPath, fileName);
        return Files.exists(filePath);
    }
}