package com.example.aicustomer.service.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

@Component
@Slf4j
public class WeatherTool implements Tool {
    
    private final RestTemplate restTemplate = new RestTemplate();
    
    // 模拟天气数据（实际项目可以调用和风天气、心知天气等API）
    private static final Map<String, String> WEATHER_CACHE = new HashMap<>();
    
    static {
        WEATHER_CACHE.put("北京", "晴朗，25℃，空气质量良，东南风2级");
        WEATHER_CACHE.put("上海", "小雨，22℃，空气质量优，东北风3级");
        WEATHER_CACHE.put("广州", "多云，28℃，空气质量良，南风2级");
        WEATHER_CACHE.put("深圳", "阴天，26℃，空气质量优，微风");
        WEATHER_CACHE.put("杭州", "阵雨，23℃，空气质量良，北风1级");
        WEATHER_CACHE.put("成都", "阴天，24℃，空气质量良，静风");
        WEATHER_CACHE.put("武汉", "晴天，27℃，空气质量轻度污染，东风2级");
        WEATHER_CACHE.put("西安", "多云，26℃，空气质量良，西风2级");
    }

    @Override
    public String getName() {
        return "天气查询";
    }

    @Override
    public String getDescription() {
        return "查询指定城市的实时天气。输入城市名称，例如 '北京'、'上海'";
    }

    @Override
    public String execute(String input) {
        log.info("调用天气工具，查询城市: {}", input);
        
        // 清理输入
        String city = input.trim().replace("市", "").replace("天气", "");
        
        // 从缓存获取（模拟真实API）
        String weather = WEATHER_CACHE.get(city);
        
        if (weather != null) {
            String result = String.format("%s天气：%s", city, weather);
            log.info(result);
            return result;
        } else {
            // 如果是未知城市，返回模拟数据（实际项目应该调用真实API）
            String mockWeather = String.format("%s天气：多云，24℃，空气质量良", city);
            log.info("未找到缓存，返回模拟数据: {}", mockWeather);
            return mockWeather + "（模拟数据）";
        }
    }
    
    @Override
    public String getExample() {
        return "北京";
    }
}