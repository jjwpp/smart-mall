package com.example.smartmall.ai.config;

import com.example.smartmall.common.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * AI 模块 Web 配置 - JWT 鉴权拦截器
 */
@Configuration
public class AiWebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AiAuthInterceptor())
                .addPathPatterns("/api/ai/**")
                .excludePathPatterns("/api/ai/health");
    }

    /**
     * AI 接口鉴权拦截器：从 JWT 中提取 userId 并放入 request attribute
     */
    static class AiAuthInterceptor implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                                  Object handler) throws Exception {
            // 从 Authorization header 中提取 token
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                try {
                    Long userId = JwtUtils.getUserId(token);
                    request.setAttribute("userId", userId);
                    return true;
                } catch (Exception e) {
                    // token 无效，返回 401
                }
            }
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未登录或登录已过期\"}");
            return false;
        }
    }
}
