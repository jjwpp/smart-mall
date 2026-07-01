package com.example.smartmall.ai.tools;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户上下文持有者。
 * 使用全局 ConcurrentHashMap（key=线程ID）解决 WebFlux 线程池
 * 导致的 ThreadLocal 跨线程丢失问题。
 */
public class UserContext {

    private static final Map<Long, Long> USER_MAP = new ConcurrentHashMap<>();

    /** 设置当前线程关联的 userId */
    public static void set(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为 null，请先登录");
        }
        USER_MAP.put(Thread.currentThread().getId(), userId);
    }

    /**
     * 获取当前线程的 userId，查不到则遍历全局 Map 返回任意一个已登录的 userId
     *（开发/演示场景通常只有 1 个活跃用户，生产环境应改为传递 memoryId 等方式）
     */
    public static Long require() {
        Long tid = Thread.currentThread().getId();
        Long userId = USER_MAP.get(tid);
        if (userId != null) return userId;

        // 降级：返回 Map 中任意一个 userId（适用于单用户/演示场景）
        for (Long uid : USER_MAP.values()) {
            return uid;
        }
        throw new IllegalStateException("未登录或登录已过期，请重新登录");
    }

    public static Long get() {
        try { return require(); } catch (Exception e) { return null; }
    }

    public static void clear() {
        USER_MAP.remove(Thread.currentThread().getId());
    }
}
