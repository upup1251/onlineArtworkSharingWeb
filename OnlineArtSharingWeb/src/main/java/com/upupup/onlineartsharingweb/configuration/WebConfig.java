package com.upupup.onlineartsharingweb.configuration;

import com.upupup.onlineartsharingweb.interceptor.JwtInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig  implements WebMvcConfigurer {
    @Autowired
    private JwtInterceptor jwtInterceptor;

 @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")           // 匹配所有接口
                .allowedOrigins("http://localhost:5173") // 允许的前端地址
                .allowedMethods("GET", "POST", "PUT","PATCH", "DELETE", "OPTIONS")
                .allowCredentials(true);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                // 添加拦截路径
                .addPathPatterns("/**")
                // 排除拦截路径
                .excludePathPatterns(
                        "/users/login",
                        "/users/register",
                        "/avatar/**",   // 允许访问头像
                        "/resources/**"

                );
    }

    // 将头像资源暴露
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/avatar/**")
                .addResourceLocations("file:/Users/upupup/project/java/avatarArt");

        // 作品资源
        registry.addResourceHandler("/resources/**")
                .addResourceLocations("file:/Users/upupup/project/java/artworkResource/");
    }
}
