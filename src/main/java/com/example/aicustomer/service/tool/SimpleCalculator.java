package com.example.aicustomer.service.tool;

public class SimpleCalculator {
    
    public static double evaluate(String expression) {
        // 移除空格
        String expr = expression.replaceAll("\\s+", "");
        
        // 简单递归下降解析（只支持 + - * / ^ 和括号）
        return new Parser(expr).parse();
    }
    
    private static class Parser {
        private final String input;
        private int pos = -1;
        private int ch;
        
        public Parser(String input) {
            this.input = input;
            nextChar();
        }
        
        private void nextChar() {
            ch = (++pos < input.length()) ? input.charAt(pos) : -1;
        }
        
        private boolean eat(int charToEat) {
            while (ch == ' ') nextChar();
            if (ch == charToEat) {
                nextChar();
                return true;
            }
            return false;
        }
        
        public double parse() {
            double result = parseExpression();
            if (pos < input.length()) throw new RuntimeException("无法解析的字符: " + (char)ch);
            return result;
        }
        
        private double parseExpression() {
            double x = parseTerm();
            for (;;) {
                if (eat('+')) x += parseTerm();
                else if (eat('-')) x -= parseTerm();
                else return x;
            }
        }
        
        private double parseTerm() {
            double x = parseFactor();
            for (;;) {
                if (eat('*')) x *= parseFactor();
                else if (eat('/')) x /= parseFactor();
                else return x;
            }
        }
        
        private double parseFactor() {
            if (eat('+')) return parseFactor();
            if (eat('-')) return -parseFactor();
            
            double x;
            int startPos = this.pos;
            if (eat('(')) {
                x = parseExpression();
                eat(')');
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                x = Double.parseDouble(input.substring(startPos, this.pos));
            } else {
                throw new RuntimeException("无法解析的字符: " + (char)ch);
            }
            
            if (eat('^')) x = Math.pow(x, parseFactor());
            return x;
        }
    }
    
    // 测试
    public static void main(String[] args) {
        System.out.println(evaluate("2+3*4"));     // 14.0
        System.out.println(evaluate("(2+3)*4"));   // 20.0
        System.out.println(evaluate("2^10"));      // 1024.0
    }
}
