package com.damage.config;

import com.damage.websocket.DamageWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final DamageWebSocketHandler damageWebSocketHandler;

    public WebSocketConfig(DamageWebSocketHandler damageWebSocketHandler) {
        this.damageWebSocketHandler = damageWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(damageWebSocketHandler, "/ws/damage").setAllowedOrigins("*");
    }
}
