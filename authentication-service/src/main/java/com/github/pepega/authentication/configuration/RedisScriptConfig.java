package com.github.pepega.authentication.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

@Configuration
public class RedisScriptConfig {

    @Value("${app.redis.scripts.rotate-tokens}")
    private String rotateScriptPath;
    @Value("${app.redis.scripts.logout}")
    private String logoutScriptPath;

    @Bean
    public RedisScript<Long> rotateTokenScript(){
        return buildScript(rotateScriptPath, Long.class);
    }

    @Bean
    public RedisScript<Long> logoutScript(){
        return buildScript(logoutScriptPath, Long.class);
    }

    private <T> RedisScript<T> buildScript(String path, Class<T> resultType){
        DefaultRedisScript<T> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(path));
        script.setResultType(resultType);
        return script;
    }
}
