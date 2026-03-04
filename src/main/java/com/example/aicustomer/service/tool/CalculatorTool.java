package com.example.aicustomer.service.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import javax.script.ScriptEngineManager;
import javax.script.ScriptEngine;
import javax.script.ScriptException;

@Component
@Slf4j
public class CalculatorTool implements Tool {

    @Override
    public String getName() {
        return "计算器";
    }

    @Override
    public String getDescription() {
        return "数学计算工具，支持加减乘除、幂运算等。输入数学表达式，例如 '123 * 456' 或 '2^10'";
    }

    @Override
    public String execute(String input) {
        log.info("调用计算器工具，输入: {}", input);
        
        try {
            // 清理输入，移除中文括号等
            String expr = input.replace("×", "*")
                               .replace("÷", "/")
                               .replace("，", ",")
                               .replace(" ", "");
            
            // 使用简易计算器
            double result = SimpleCalculator.evaluate(expr);
            
            String resultStr = formatResult(result);
            log.info("计算结果: {} = {}", expr, resultStr);
            
            return String.format("计算结果: %s = %s", input, resultStr);
            
        } catch (Exception e) {
            log.error("计算器异常", e);
            return String.format("计算器出错: %s", e.getMessage());
        }
    }
    
    private String formatResult(Object result) {
        if (result instanceof Double) {
            Double d = (Double) result;
            // 如果是整数，去掉小数部分
            if (d == d.longValue()) {
                return String.valueOf(d.longValue());
            }
            // 保留两位小数
            return String.format("%.2f", d);
        }
        return result.toString();
    }
    
    @Override
    public String getExample() {
        return "123 * 456";
    }
}