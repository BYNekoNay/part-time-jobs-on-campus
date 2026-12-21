package com.campus.workstudy.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * LocalDateTime 统一序列化为 yyyy-MM-dd HH:mm:ss；
 * 反序列化同时兼容 "yyyy-MM-dd HH:mm:ss" 与 ISO "yyyy-MM-ddTHH:mm:ss" 两种前端格式。
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter SPACE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> {
            SimpleModule module = new SimpleModule("FlexibleLocalDateTime");
            module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(SPACE_FMT));
            module.addDeserializer(LocalDateTime.class, new JsonDeserializer<>() {
                @Override
                public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
                    String text = p.getText();
                    if (text == null || text.isBlank()) {
                        return null;
                    }
                    String normalized = text.trim();
                    try {
                        if (normalized.contains("T")) {
                            return LocalDateTime.parse(normalized, ISO_FMT);
                        }
                        if (normalized.length() == 16) {
                            normalized = normalized + ":00";
                        }
                        return LocalDateTime.parse(normalized, SPACE_FMT);
                    } catch (Exception e) {
                        throw new IOException("时间格式不正确，应为 yyyy-MM-dd HH:mm:ss: " + text, e);
                    }
                }
            });
            builder.modulesToInstall(module);
        };
    }
}
