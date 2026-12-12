package cn.xiaofuge.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * IM 媒体静态资源映射
 * <p>
 * 聊天图片/文件上传落盘在 im.media.dir（默认 ~/data/im-media），
 * 通过 /media/** 以 file: 协议只读对外暴露——URL 即消息 content 里的引用地址，
 * 浏览器直接 GET 渲染，平台不做媒体代理转发。
 */
@Configuration
public class ImMediaConfig implements WebMvcConfigurer {

    @Value("${im.media.dir:${user.home}/data/im-media}")
    private String mediaDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String absolute = Paths.get(mediaDir).toAbsolutePath().normalize().toString();
        registry.addResourceHandler("/media/**")
                .addResourceLocations("file:" + absolute + "/");
    }

}
