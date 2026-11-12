package com.marketplace.backend.service.impl;

import com.marketplace.backend.dto.ProductPageResponse;
import com.marketplace.backend.service.ProductCatalogCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductCatalogCacheImpl implements ProductCatalogCache {

    private static final String KEY_PREFIX = "catalog:";

    @Qualifier("productCatalogRedisTemplate")
    private final RedisTemplate<String, ProductPageResponse> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    @Value("${app.cache.catalog-ttl:90s}")
    private Duration catalogTtl;

    @Override
    public ProductPageResponse get(String key) {
        return redisTemplate.opsForValue().get(KEY_PREFIX + key);
    }

    @Override
    public void put(String key, ProductPageResponse value) {
        redisTemplate.opsForValue().set(KEY_PREFIX + key, value, catalogTtl);
    }

    @Override
    public void evictAll() {
        Set<String> keys = stringRedisTemplate.keys(KEY_PREFIX + "*");
        if (keys == null || keys.isEmpty()) {
            return;
        }

        stringRedisTemplate.delete(keys);
        log.info("Catalog cache invalidated, removed keys={}", keys.size());
    }
}
