package com.upupup.onlineartsharingweb.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig  implements WebMvcConfigurer {
/**
 * 作用：新增corsmappings。
 * 输入：registry。
 * 输出：无返回值。
 */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")           // 匹配所有接口
                .allowedOrigins("http://localhost:5173") // 允许的前端地址
                .allowedMethods("GET", "POST", "PUT","PATCH", "DELETE", "OPTIONS")
                .allowCredentials(true);
    }

    // 将头像资源暴露
/**
 * 作用：新增资源handlers。
 * 输入：registry。
 * 输出：无返回值。
 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/avatar/**")
                .addResourceLocations("file:/Users/upupup/project/java/avatarArt");
    }
}
