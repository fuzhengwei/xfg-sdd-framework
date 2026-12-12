package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.ImMediaResponseDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.types.common.AuthContext;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * IM 媒体接口（聊天图片 / 文件统一上传入口）
 * <p>
 * 职责边界：只负责「文件落盘 + 返回访问 URL」，不参与消息编排——
 * 上传得到 URL 后，由客户端按 IMAGE / FILE 消息类型走既有 MSG_SEND 通道，
 * 平台消息流仍以 content(URL/JSON) 为唯一事实，媒体存储与消息解耦。
 * <p>
 * 安全约束：登录态必检（拦截器）；扩展名白名单拒绝可执行文件；
 * 图片 10MB / 文件 50MB 双上限；文件名清洗 + UUID 重命名防路径穿越。
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/im/media")
public class ImMediaController {

    /** 图片扩展名白名单 */
    private static final Set<String> IMAGE_EXTS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    /** 明确拒绝的可执行/脚本扩展名（其余非白名单图片按 FILE 走通用上传） */
    private static final Set<String> BLOCKED_EXTS = Set.of(
            "exe", "bat", "cmd", "sh", "dll", "so", "dylib", "msi", "apk", "jsp", "php", "py");

    /** 媒体存储根目录（im.media.dir 配置） */
    @Value("${im.media.dir:${user.home}/data/im-media}")
    private String mediaDir;

    /**
     * 上传媒体文件
     * 调试：POST /api/v1/im/media/upload (multipart: file)
     */
    @PostMapping("/upload")
    public Response<ImMediaResponseDTO> upload(@RequestParam("file") MultipartFile file) {
        try {
            String userId = AuthContext.getUserId();
            if (file == null || file.isEmpty()) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "文件不能为空");
            }
            String rawName = file.getOriginalFilename();
            String ext = extractExt(rawName);
            if (ext != null && BLOCKED_EXTS.contains(ext)) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "不允许上传该类型文件");
            }
            boolean isImage = ext != null && IMAGE_EXTS.contains(ext);
            // 图片 10MB，其余文件 50MB（与 spring multipart 全局上限对齐）
            long maxBytes = isImage ? 10L * 1024 * 1024 : 50L * 1024 * 1024;
            if (file.getSize() > maxBytes) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                        (isImage ? "图片" : "文件") + "大小超出限制（" + (maxBytes / 1024 / 1024) + "MB）");
            }

            // 按月分目录 + UUID 重命名，规避重名与路径穿越
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
            Path dir = Paths.get(mediaDir, month).normalize();
            Files.createDirectories(dir);
            String storedName = UUID.randomUUID().toString().replace("-", "")
                    + (ext != null ? "." + ext : "");
            Path target = dir.resolve(storedName);
            file.transferTo(target.toFile());

            String url = "/media/" + month + "/" + storedName;
            log.info("IM 媒体上传完成 userId:{} {} -> {}", userId, rawName, url);
            return Response.<ImMediaResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(ImMediaResponseDTO.builder()
                            .url(url)
                            .name(sanitizeName(rawName))
                            .size(file.getSize())
                            .mediaType(isImage ? "IMAGE" : "FILE")
                            .build())
                    .build();
        } catch (AppException e) {
            return Response.<ImMediaResponseDTO>builder().code(e.getCode()).info(e.getInfo()).build();
        } catch (IOException e) {
            log.error("IM 媒体落盘失败", e);
            return Response.<ImMediaResponseDTO>builder().code(ResponseCode.UN_ERROR.getCode()).info("文件保存失败").build();
        } catch (Exception e) {
            log.error("IM 媒体上传未知异常", e);
            return Response.<ImMediaResponseDTO>builder().code(ResponseCode.UN_ERROR.getCode()).info(ResponseCode.UN_ERROR.getInfo()).build();
        }
    }

    /** 提取小写扩展名（无扩展名返回 null） */
    private String extractExt(String name) {
        if (name == null) return null;
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return null;
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** 原始文件名清洗：去掉路径分隔符与控制字符，限长 128 */
    private String sanitizeName(String name) {
        if (name == null || name.isBlank()) return "未命名文件";
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        return cleaned.length() > 128 ? cleaned.substring(cleaned.length() - 128) : cleaned;
    }

}
