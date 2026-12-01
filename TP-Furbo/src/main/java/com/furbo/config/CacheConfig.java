package com.furbo.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();

        Caffeine<Object, Object> rankingSpec = Caffeine.newBuilder()
                .maximumSize(10)
                .expireAfterWrite(Duration.ofMinutes(60))
                .recordStats();

        Caffeine<Object, Object> trendsSpec = Caffeine.newBuilder()
                .maximumSize(5)
                .expireAfterWrite(Duration.ofHours(6))
                .recordStats();

        Caffeine<Object, Object> marketSpec = Caffeine.newBuilder()
                .maximumSize(10)
                .expireAfterWrite(Duration.ofSeconds(60))
                .recordStats();

        cacheManager.setCaches(List.of(
                new CaffeineCache("rankingSnapshot", rankingSpec.build()),
                new CaffeineCache("weeklyTrends", trendsSpec.build()),
                new CaffeineCache("marketMovers", marketSpec.build())
        ));
        return cacheManager;
    }
}
