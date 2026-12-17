package com.shuai.monitor;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class PriceMonitorService {

    public record MonitorTarget(String id, String productName, String sourceUrl, String webhookUrl) {}
    public record PriceSnapshot(String monitorId, BigDecimal price, Instant checkedAt, boolean changed) {}

    private final StringRedisTemplate redisTemplate;
    private final RestClient restClient;
    private final List<MonitorTarget> targets = new CopyOnWriteArrayList<>();

    public PriceMonitorService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.restClient = RestClient.create();
    }

    public MonitorTarget registerTarget(MonitorTarget target) {
        targets.add(target);
        return target;
    }

    @Scheduled(fixedDelayString = "${app.monitor.interval-ms:60000}")
    public void pollAllTargets() {
        for (MonitorTarget target : targets) {
            BigDecimal currentPrice = fetchCurrentPrice(target.sourceUrl());
            if (currentPrice == null) {
                continue;
            }

            String cacheKey = "monitor:price:last:" + target.id();
            String previousRaw = redisTemplate.opsForValue().get(cacheKey);
            BigDecimal previousPrice = previousRaw != null ? new BigDecimal(previousRaw) : null;

            if (previousPrice == null || currentPrice.compareTo(previousPrice) != 0) {
                redisTemplate.opsForValue().set(cacheKey, currentPrice.toPlainString(), Duration.ofDays(7));
                if (previousPrice != null) {
                    sendWebhookAlert(target, previousPrice, currentPrice);
                }
            }
        }
    }

    private BigDecimal fetchCurrentPrice(String sourceUrl) {
        try {
            Map<?, ?> response = restClient.get().uri(sourceUrl).retrieve().body(Map.class);
            if (response != null && response.get("price") != null) {
                return new BigDecimal(response.get("price").toString());
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void sendWebhookAlert(MonitorTarget target, BigDecimal oldPrice, BigDecimal newPrice) {
        Map<String, Object> alert = Map.of(
                "monitorId", target.id(),
                "productName", target.productName(),
                "previousPrice", oldPrice,
                "currentPrice", newPrice,
                "detectedAt", Instant.now().toString()
        );
        try {
            ResponseEntity<Void> res = restClient.post()
                    .uri(target.webhookUrl())
                    .body(alert)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
        }
    }
}
