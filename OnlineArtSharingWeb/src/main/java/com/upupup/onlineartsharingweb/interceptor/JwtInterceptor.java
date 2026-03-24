package com.upupup.onlineartsharingweb.interceptor;

import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.utils.JwtUtil;
import com.upupup.onlineartsharingweb.utils.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.lang.constant.Constable;

@Component
public class JwtInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        // 获取http属性
        String token = request.getHeader("Authorization");
        System.out.println("当前登陆用户token:"+token);
        if (token == null){
            throw new RuntimeException("当前未登陆");
        }
        if (token.startsWith("Bearer ")){
            token = token.substring(7).trim(); // 去掉token前面的Bearer
        }
        Long userID = JwtUtil.getUserId(token);
        // 设置线程属性值id
        UserContext.setUserId((userID));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 清理id数据
        UserContext.clear();
    }
}
