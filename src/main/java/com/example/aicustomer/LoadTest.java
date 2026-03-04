package com.example.aicustomer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class LoadTest {

    private static final String URL = "http://localhost:8080/api/agent/chat";
    private static final int THREAD_COUNT = 10;
    private static final int REQUESTS_PER_THREAD = 20;
    
    private static final HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();
    
    private static final AtomicInteger successCount = new AtomicInteger(0);
    private static final AtomicInteger failureCount = new AtomicInteger(0);
    private static final ConcurrentLinkedQueue<Long> responseTimes = new ConcurrentLinkedQueue<>();

    public static void main(String[] args) throws InterruptedException {
        System.out.println("开始压力测试...");
        System.out.println("线程数: " + THREAD_COUNT);
        System.out.println("每个线程请求数: " + REQUESTS_PER_THREAD);
        
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch latch = new CountDownLatch(THREAD_COUNT * REQUESTS_PER_THREAD);
        
        Instant start = Instant.now();
        
        for (int i = 0; i < THREAD_COUNT; i++) {
            final int threadId = i;
            executor.submit(() -> {
                for (int j = 0; j < REQUESTS_PER_THREAD; j++) {
                    try {
                        long requestStart = System.currentTimeMillis();
                        
                        String requestBody = String.format(
                            "{\"sessionId\":\"load-test-%d-%d\",\"userId\":\"test-user\",\"message\":\"计算 %d + %d\"}",
                            threadId, j, j, j+1
                        );
                        
                        HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(URL))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                            .build();
                        
                        HttpResponse<String> response = client.send(request, 
                            HttpResponse.BodyHandlers.ofString());
                        
                        long duration = System.currentTimeMillis() - requestStart;
                        
                        if (response.statusCode() == 200) {
                            successCount.incrementAndGet();
                            responseTimes.add(duration);
                        } else {
                            failureCount.incrementAndGet();
                            System.err.println("请求失败: " + response.statusCode());
                        }
                    } catch (Exception e) {
                        failureCount.incrementAndGet();
                        System.err.println("请求异常: " + e.getMessage());
                    } finally {
                        latch.countDown();
                    }
                }
            });
        }
        
        latch.await(5, TimeUnit.MINUTES);
        executor.shutdown();
        
        Instant end = Instant.now();
        Duration totalTime = Duration.between(start, end);
        
        // 统计结果
        int total = successCount.get() + failureCount.get();
        double avgTime = responseTimes.stream().mapToLong(Long::longValue).average().orElse(0);
        long maxTime = responseTimes.stream().mapToLong(Long::longValue).max().orElse(0);
        long minTime = responseTimes.stream().mapToLong(Long::longValue).min().orElse(0);
        
        System.out.println("\n========== 测试结果 ==========");
        System.out.println("总请求数: " + total);
        System.out.println("成功: " + successCount.get());
        System.out.println("失败: " + failureCount.get());
        System.out.println("成功率: " + String.format("%.2f%%", 
            successCount.get() * 100.0 / total));
        System.out.println("总耗时: " + totalTime.getSeconds() + "秒");
        System.out.println("QPS: " + String.format("%.2f", 
            total / totalTime.getSeconds()));
        System.out.println("平均响应时间: " + String.format("%.2fms", avgTime));
        System.out.println("最大响应时间: " + maxTime + "ms");
        System.out.println("最小响应时间: " + minTime + "ms");
        
        // 百分位统计
        Long[] times = responseTimes.toArray(new Long[0]);
        java.util.Arrays.sort(times);
        if (times.length > 0) {
            System.out.println("P90: " + times[(int)(times.length * 0.9)] + "ms");
            System.out.println("P95: " + times[(int)(times.length * 0.95)] + "ms");
            System.out.println("P99: " + times[(int)(times.length * 0.99)] + "ms");
        }
    }
}