package com.example.aicustomer.service.tool;

/**
 * 工具接口 - 所有工具都要实现这个接口
 */
public interface Tool {
    
    /**
     * 工具名称
     */
    String getName();
    
    /**
     * 工具描述（告诉AI这个工具是干什么的）
     */
    String getDescription();
    
    /**
     * 执行工具
     * @param input 工具输入参数
     * @return 执行结果
     */
    String execute(String input);
    
    /**
     * 参数示例（帮助AI理解怎么用）
     */
    default String getExample() {
        return "";
    }
}