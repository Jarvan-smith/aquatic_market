package com.aquaticmarket.service.impl;

import com.aquaticmarket.dto.MediaUploadResponse;
import com.aquaticmarket.entity.MediaFile;
import com.aquaticmarket.repository.MediaFileRepository;
import com.aquaticmarket.service.MediaService;
import com.aquaticmarket.service.RedisService;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

@Slf4j
@Service
@Transactional
public class MediaServiceImpl implements MediaService {

    @Autowired
    private RedisService redisService;

    @Autowired
    private MediaFileRepository mediaFileRepository;

    @Value("${server}")
    private String server;
    @Value("${upload.dir}")
    private String uploadDirConfig;

    private static final String IMAGES_PATH = "images";
    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final long MAX_VIDEO_SIZE = 100 * 1024 * 1024; // 100MB

    @Override
    public MediaUploadResponse uploadImage(long userId, MultipartFile file, String isPublic) {
        log.debug("use upload interface");
        validateImageFile(file);
        return uploadFile(userId, file, "image", isPublic);
    }

    @Override
    public MediaUploadResponse uploadVideo(long userId, MultipartFile file, String isPublic) {
        log.debug("use upload video");
        return uploadFile(userId, file, "video",isPublic);
    }

    @Override
    public boolean deleteMediaFile(Long mediaId) {
        MediaFile mediaFile = mediaFileRepository.findById(mediaId)
                .orElseThrow(() -> new RuntimeException("媒体文件不存在"));
        
        // 删除物理文件
        try {
            // 构建完整的文件路径 - 与WebMvcConfig保持一致
            String userHomeDir = System.getProperty("user.home");
            String filePathStr = userHomeDir + "/" + uploadDirConfig;
            
            if (mediaFile.getFileType() != null) {
                filePathStr += mediaFile.getFileType().equals("image") ? "/images/" : "/videos/";
            }
            filePathStr += mediaFile.getFilePath();
            
            // 标准化路径
            filePathStr = filePathStr.replace("\\", "/");
            Path filePath = Paths.get(filePathStr);
            Files.deleteIfExists(filePath);
            
            // 缩略图路径也需要更新
            if (mediaFile.getThumbnailUrl() != null) {
                String thumbnailPathStr = userHomeDir + "/" + uploadDirConfig + "/images/" + mediaFile.getFileName();
                thumbnailPathStr = thumbnailPathStr.replace("\\", "/");
                Path thumbnailPath = Paths.get(thumbnailPathStr);
                Files.deleteIfExists(thumbnailPath);
            }
        } catch (IOException e) {
            // 记录错误但不中断删除操作
            System.err.println("删除物理文件失败: " + e.getMessage());
        }
        
        mediaFileRepository.delete(mediaFile);
        return true;
    }
  
    @Transactional
    private MediaUploadResponse uploadFile(long userId, MultipartFile file, String fileType, String isPublic) {
        long totalSize = Long.valueOf(redisService.getTotalSizeByUserId(userId));
        log.debug("start to handle uploadfile");
        // 用于跟踪已创建的文件路径，以便在异常时删除
        Path filePath = null;
        String thumbnailName = null;
        MediaFile mediaFile = null;
        String uploadDir = null;
        log.debug("fileType:"+fileType);
        if ("image".equals(fileType)) {
            log.debug("start to save image file");
            uploadDir = "images/";
            try {
            // 直接从文件内容检测扩展名（不依赖原始文件名）
            String fileExtension = getFileExtensionFromContentType(file);
            String newFileName = generateFileName(fileExtension);
            // 创建上传目录 - 使用绝对路径
            log.debug("start to create new upload path");
            // 构建完整的上传路径 - 与WebMvcConfig保持一致
            String userHomeDir = System.getProperty("user.home");
            // 使用斜杠作为分隔符来连接路径，确保路径正确
            String combinedPath = userHomeDir + "/" + uploadDirConfig + "/" + uploadDir;
            // 标准化路径，处理不同操作系统的分隔符
            combinedPath = combinedPath.replace("\\", "/");
            log.debug("combinedPath:"+combinedPath);
            Path uploadPath = Paths.get(combinedPath);
            
            // 打印日志以验证路径构建是否正确
            System.out.println("文件上传配置：");
            System.out.println("- userHomeDir: " + userHomeDir);
            System.out.println("- uploadDirConfig: " + uploadDirConfig);
            System.out.println("- uploadDir: " + uploadDir);
            System.out.println("- 完整上传路径: " + uploadPath);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // 保存文件
            log.debug("start to save file");
            filePath = uploadPath.resolve(newFileName);
            byte[] bytes = file.getBytes();
            BufferedImage srcImage = ImageIO.read(new ByteArrayInputStream(bytes));
            if (srcImage != null) {
                BufferedImage stretched = scaleToAspectRatio(srcImage, 9.0/7.0);
                String formatName = fileExtension.replace(".", "").toLowerCase();
                ImageIO.write(stretched, formatName, filePath.toFile());
            } else {
                Files.write(filePath, bytes);
            }
            long savedSize = Files.size(filePath);
            log.debug("File saved to: {}", filePath.toString());
            
            log.debug("start to generate access path");
            // 构建访问URL - 使用HTTPS协议
            // 生成格式为：https://{server}/uploads/{fileType}/{newFileName}
            String fileUrl = String.format("https://%s/%s%s", server, uploadDir, newFileName);
            log.debug("fileUrl:"+fileUrl);
            String thumbnailUrl = null;
            
            // 生成缩略图（仅对图片）
            if ("image".equals(fileType)) {
                thumbnailName = generateThumbnailName(newFileName);
                thumbnailUrl = generateThumbnail(newFileName);
            }
            
            mediaFile = new MediaFile();
            mediaFile.setUserId(userId);
            mediaFile.setFileName(newFileName);
            mediaFile.setFileType(fileType);
            mediaFile.setMimeType(file.getContentType());
            mediaFile.setFileSize(savedSize);
            mediaFile.setFilePath(newFileName);
            mediaFile.setFullUrl(fileUrl);
            mediaFile.setThumbnailUrl(thumbnailUrl);
            mediaFile.setIsPublic(Boolean.parseBoolean(isPublic));
            
            mediaFile = mediaFileRepository.save(mediaFile);
            log.debug("mediaFile:"+mediaFile);
            // 更新用户使用空间总大小
            totalSize = totalSize+savedSize;
            Long remainingSeconds = redisService.getExpireSeconds("UserId"+Long.toString(userId));
            log.debug("UserId:{},remainingSeconds:{},totalSize:{}", userId, remainingSeconds, totalSize);
            redisService.storeTotalSizeByUserId(userId, totalSize, remainingSeconds);
            return new MediaUploadResponse(
                fileType,
                savedSize,
                fileUrl,
                thumbnailUrl
            );
            
        } catch (Exception e) {
            // 在异常时删除已创建的文件
            cleanupUploadedFiles(filePath, thumbnailName, mediaFile);
            throw new RuntimeException("upload failed: " + e.getMessage(), e);
        }
        }
        else if ("video".equals(fileType)){
            log.debug("start to save video file");
            uploadDir = "videos/";
            try {
            // 视频文件强制使用webm格式保存
            String fileExtension = ".webm";
            String newFileName = generateFileName(fileExtension);
            // 创建上传目录 - 使用绝对路径
            log.debug("start to create new upload path");
            // 构建完整的上传路径 - 与WebMvcConfig保持一致
            String userHomeDir = System.getProperty("user.home");
            // 使用斜杠作为分隔符来连接路径，确保路径正确
            String combinedPath = userHomeDir + "/" + uploadDirConfig + "/" + uploadDir;
            // 标准化路径，处理不同操作系统的分隔符
            combinedPath = combinedPath.replace("\\", "/");
            log.debug("combinedPath:"+combinedPath);
            Path uploadPath = Paths.get(combinedPath);
            
            // 打印日志以验证路径构建是否正确
            System.out.println("文件上传配置：");
            System.out.println("- userHomeDir: " + userHomeDir);
            System.out.println("- uploadDirConfig: " + uploadDirConfig);
            System.out.println("- uploadDir: " + uploadDir);
            System.out.println("- 完整上传路径: " + uploadPath);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // 保存文件
            log.debug("start to save file");
            filePath = uploadPath.resolve(newFileName);
            Files.copy(file.getInputStream(), filePath);
            log.debug("File saved to: {}", filePath.toString());
            
            log.debug("start to generate access path");
            // 构建访问URL - 使用HTTPS协议
            // 生成格式为：https://{server}/uploads/{fileType}/{newFileName}
            String fileUrl = String.format("https://%s/%s%s", server, uploadDir, newFileName);
            log.debug("fileUrl:"+fileUrl);
            String thumbnailUrl = null;
            
            // 生成缩略图（仅对图片）
            if ("image".equals(fileType)) {
                thumbnailName = generateThumbnailName(newFileName);
                thumbnailUrl = generateThumbnail(newFileName);
            }
            
            mediaFile = new MediaFile();
            mediaFile.setUserId(userId);
            mediaFile.setFileName(newFileName);
            mediaFile.setFileType(fileType);
            mediaFile.setMimeType("video/webm");
            mediaFile.setFileSize(file.getSize());
            mediaFile.setFilePath(newFileName);
            mediaFile.setFullUrl(fileUrl);
            mediaFile.setThumbnailUrl(thumbnailUrl);
            mediaFile.setIsPublic(Boolean.parseBoolean(isPublic));
            
            mediaFile = mediaFileRepository.save(mediaFile);
            log.debug("mediaFile:"+mediaFile);
            // 更新用户使用空间总大小
            totalSize = totalSize+file.getSize();
            Long remainingSeconds = redisService.getExpireSeconds("UserId"+Long.toString(userId));
            log.debug("UserId:{},remainingSeconds:{},totalSize:{}", userId, remainingSeconds, totalSize);
            redisService.storeTotalSizeByUserId(userId, totalSize, remainingSeconds);
            return new MediaUploadResponse(
                fileType,
                file.getSize(),
                fileUrl,
                thumbnailUrl
            );
            
        } catch (Exception e) {
            // 在异常时删除已创建的文件
            cleanupUploadedFiles(filePath, thumbnailName, mediaFile);
            throw new RuntimeException("upload failed: " + e.getMessage(), e);
        }
        } else {
            throw new RuntimeException("Unsupported file type: " + fileType);
        }
    }
    
    /**
     * 在上传失败时清理已创建的文件
     */
    private void cleanupUploadedFiles(Path filePath, String thumbnailName, MediaFile mediaFile) {
        log.debug("cleaning up uploaded files due to upload failure");
        // 删除主文件
        if (filePath != null && Files.exists(filePath)) {
            try {
                Files.delete(filePath);
                log.debug("Deleted file: {}", filePath);
            } catch (IOException e) {
                log.error("Failed to delete file: {}", filePath, e);
            }
        }
        
        // 删除缩略图文件
        if (thumbnailName != null) {
            try {
                String userHomeDir = System.getProperty("user.home");
                String combinedPath = userHomeDir + "/" + uploadDirConfig + "/" + IMAGES_PATH + "/" + thumbnailName;
                combinedPath = combinedPath.replace("\\", "/");
                Path thumbnailPath = Paths.get(combinedPath);
                
                if (Files.exists(thumbnailPath)) {
                    Files.delete(thumbnailPath);
                    log.debug("Deleted thumbnail: {}", thumbnailPath);
                }
            } catch (IOException e) {
                log.error("Failed to delete thumbnail", e);
            }
        }
        
        // 删除数据库记录（如果已保存）
        if (mediaFile != null && mediaFile.getId() != null) {
            try {
                mediaFileRepository.delete(mediaFile);
                log.debug("Deleted media file record from database: {}", mediaFile.getId());
            } catch (Exception e) {
                log.error("Failed to delete media file record from database: {}", mediaFile.getId(), e);
            }
        }
    }
    
    /**
     * 生成缩略图文件名
     */
    private String generateThumbnailName(String fileName) {
        int dotIndex = fileName.lastIndexOf(".");
        if (dotIndex > 0) {
            String nameWithoutExt = fileName.substring(0, dotIndex);
            String ext = fileName.substring(dotIndex);
            return nameWithoutExt + "_thumbnail" + ext;
        }
        return fileName + "_thumbnail";
    }
    
    /**
     * 从文件内容检测扩展名（不依赖原始文件名）
     */
    private String getFileExtensionFromContentType(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType != null) {
            if (contentType.contains("image/jpeg")) return ".jpg";
            if (contentType.contains("image/png")) return ".png";
            if (contentType.contains("image/gif")) return ".gif";
            if (contentType.contains("image/bmp")) return ".bmp";
            if (contentType.contains("image/webp")) return ".webp";
            if (contentType.contains("video/mp4")) return ".mp4";
            if (contentType.contains("video/avi")) return ".avi";
            if (contentType.contains("video/mov")) return ".mov";
            if (contentType.contains("video/wmv")) return ".wmv";
        }
        
        // 如果无法通过contentType确定，使用默认扩展名
        return ".dat";
    }

    private void validateImageFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new RuntimeException("file is empty");
        }
        
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new RuntimeException("max size:10MB");
        }
        
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new RuntimeException("only image supported");
        }
    }

    private void validateVideoFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new RuntimeException("file is empty");
        }
        
        if (file.getSize() > MAX_VIDEO_SIZE) {
            throw new RuntimeException("max size:100MB");
        }
        
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("video/")) {
            throw new RuntimeException("only video supported");
        }
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf(".");
        return (lastDotIndex > 0) ? filename.substring(lastDotIndex) : "";
    }

    private String generateFileName(String extension) {
        return UUID.randomUUID().toString() + extension;
    }

    private String generateThumbnail(String fileName) {
        // 简化实现：返回缩略图URL，实际应该生成缩略图文件
        // 使用与主文件相同的目录结构，确保与WebMvcConfig中的静态资源映射配置一致
        String thumbnailName = generateThumbnailName(fileName);
        
        // 构建缩略图文件的物理路径
        String userHomeDir = System.getProperty("user.home");
        String combinedPath = userHomeDir + "/" + uploadDirConfig + "/" + IMAGES_PATH + "/" + thumbnailName;
        combinedPath = combinedPath.replace("\\", "/");
        
        // 实际应该在这里生成缩略图文件，但简化实现只返回URL
        
        // 返回缩略图URL - 使用与WebMvcConfig一致的路径格式
        return String.format("https://%s/uploads/images/%s", server, thumbnailName);
    }

    private BufferedImage scaleToAspectRatio(BufferedImage src, double targetRatio) {
        int w = src.getWidth();
        int h = src.getHeight();
        double currentRatio = (double) w / (double) h;
        int newW = w;
        int newH = h;
        if (Math.abs(currentRatio - targetRatio) < 1e-9) {
            return src;
        }
        if (currentRatio > targetRatio) {
            newH = (int) Math.max(1, Math.round(w / targetRatio));
        } else if (currentRatio < targetRatio) {
            newW = (int) Math.max(1, Math.round(h * targetRatio));
        }
        int type = src.getType() == 0 ? BufferedImage.TYPE_INT_ARGB : src.getType();
        BufferedImage dst = new BufferedImage(newW, newH, type);
        Graphics2D g2d = dst.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.drawImage(src, 0, 0, newW, newH, null);
        g2d.dispose();
        return dst;
    }
}