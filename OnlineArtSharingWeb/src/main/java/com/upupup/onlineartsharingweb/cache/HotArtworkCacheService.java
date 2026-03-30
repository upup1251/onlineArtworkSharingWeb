package com.upupup.onlineartsharingweb.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class HotArtworkCacheService {
    private static final String KEY_PREFIX = "hot:artworks:";
    private static final String LATEST_KEY = "latest:artworks";
    private static final TypeReference<List<Long>> LONG_LIST_TYPE = new TypeReference<>() {};
    private static final Logger log = LoggerFactory.getLogger(HotArtworkCacheService.class);

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${hot-score.cache.enabled:true}")
    private boolean enabled;

    @Value("${hot-score.cache.ttl-minutes:30}")
    private long ttlMinutes;

    @Value("${hot-score.ranking.windows:all,24h,7d,30d}")
    private String configuredWindows;

    @Value("${latest-cache.enabled:true}")
    private boolean latestCacheEnabled;

    @Value("${latest-cache.ttl-minutes:10}")
    private long latestCacheTtlMinutes;

/**
 * 作用：获取热门作品ID集合。
 * 输入：window（时间窗口）。
 * 输出：列表数据。
 */
    public List<Long> getHotArtworkIds(String window) {
        if (!enabled) {
            log.info("hot cache disabled, skip redis lookup for window={}", normalizeWindow(window));
            return null;
        }
        try {
            String value = stringRedisTemplate.opsForValue().get(buildKey(window));
            if (value == null || value.isBlank()) {
                log.info("hot cache miss, window={}", normalizeWindow(window));
                return null;
            }
            List<Long> artworkIds = objectMapper.readValue(value, LONG_LIST_TYPE);
            log.info("hot cache hit, window={}, size={}", normalizeWindow(window), artworkIds.size());
            return artworkIds;
        } catch (Exception ignored) {
            log.warn("hot cache unavailable, fallback to mysql, window={}", normalizeWindow(window));
            return null;
        }
    }

/**
 * 作用：处理cacheHotArtworkIds相关逻辑。
 * 输入：window（时间窗口）；artworkIds。
 * 输出：无返回值。
 */
    public void cacheHotArtworkIds(String window, List<Long> artworkIds) {
        if (!enabled) {
            return;
        }
        try {
            String payload = objectMapper.writeValueAsString(artworkIds == null ? Collections.emptyList() : artworkIds);
            stringRedisTemplate.opsForValue().set(buildKey(window), payload, Duration.ofMinutes(ttlMinutes));
            log.info("hot cache write, window={}, size={}, ttlMinutes={}",
                    normalizeWindow(window),
                    artworkIds == null ? 0 : artworkIds.size(),
                    ttlMinutes);
        } catch (Exception ignored) {
            log.warn("hot cache write failed, window={}", normalizeWindow(window));
        }
    }

/**
 * 作用：清理all热门作品caches。
 * 输入：无。
 * 输出：无返回值。
 */
    public void evictAllHotArtworkCaches() {
        if (!enabled) {
            return;
        }
        for (String window : getSupportedWindows()) {
            try {
                stringRedisTemplate.delete(buildKey(window));
                log.info("hot cache evict, window={}", window);
            } catch (DataAccessException ignored) {
                log.warn("hot cache evict failed, window={}", window);
            }
        }
    }

/**
 * 作用：获取最新作品ID集合。
 * 输入：无。
 * 输出：列表数据。
 */
    public List<Long> getLatestArtworkIds() {
        if (!latestCacheEnabled) {
            log.info("latest cache disabled, skip redis lookup");
            return null;
        }
        try {
            String value = stringRedisTemplate.opsForValue().get(LATEST_KEY);
            if (value == null || value.isBlank()) {
                log.info("latest cache miss");
                return null;
            }
            List<Long> artworkIds = objectMapper.readValue(value, LONG_LIST_TYPE);
            log.info("latest cache hit, size={}", artworkIds.size());
            return artworkIds;
        } catch (Exception ignored) {
            log.warn("latest cache unavailable, fallback to mysql");
            return null;
        }
    }

/**
 * 作用：处理cacheLatestArtworkIds相关逻辑。
 * 输入：artworkIds。
 * 输出：无返回值。
 */
    public void cacheLatestArtworkIds(List<Long> artworkIds) {
        if (!latestCacheEnabled) {
            return;
        }
        try {
            String payload = objectMapper.writeValueAsString(artworkIds == null ? Collections.emptyList() : artworkIds);
            stringRedisTemplate.opsForValue().set(LATEST_KEY, payload, Duration.ofMinutes(latestCacheTtlMinutes));
            log.info("latest cache write, size={}, ttlMinutes={}",
                    artworkIds == null ? 0 : artworkIds.size(),
                    latestCacheTtlMinutes);
        } catch (Exception ignored) {
            log.warn("latest cache write failed");
        }
    }

/**
 * 作用：清理最新作品cache。
 * 输入：无。
 * 输出：无返回值。
 */
    public void evictLatestArtworkCache() {
        if (!latestCacheEnabled) {
            return;
        }
        try {
            stringRedisTemplate.delete(LATEST_KEY);
            log.info("latest cache evict");
        } catch (DataAccessException ignored) {
            log.warn("latest cache evict failed");
        }
    }

/**
 * 作用：获取supportedwindows。
 * 输入：无。
 * 输出：列表数据。
 */
    public List<String> getSupportedWindows() {
        return Arrays.stream(configuredWindows.split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .distinct()
                .collect(Collectors.toList());
    }

/**
 * 作用：构建key。
 * 输入：window（时间窗口）。
 * 输出：String 类型结果。
 */
    private String buildKey(String window) {
        return KEY_PREFIX + normalizeWindow(window);
    }

/**
 * 作用：规范化window。
 * 输入：window（时间窗口）。
 * 输出：String 类型结果。
 */
    private String normalizeWindow(String window) {
        return window == null || window.isBlank() ? "all" : window.trim().toLowerCase();
    }
}
