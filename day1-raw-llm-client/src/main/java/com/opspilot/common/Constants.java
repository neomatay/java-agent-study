package com.opspilot.common;

public class Constants {

    public static final String BASE_URL = envOrDefault("LLM_BASE_URL", "https://api.deepseek.com");
    public static final String API_KEY = envOrDefault("LLM_API_KEY", "sk-eeca3974d1544dfbbf0e160c2b448967");
    public static final String MODEL = envOrDefault("LLM_MODEL", "deepseek-flash");


    private static String envOrDefault(String key, String defaultVal) {
        String val = System.getenv(key);
        return (val == null || val.isBlank()) ? defaultVal : val.trim();
    }
}
