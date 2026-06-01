package com.damage.websocket;

import com.damage.model.DamageResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DamageWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(DamageWebSocketHandler.class);

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
        log.info("WebSocket connected: {}", session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
        log.info("WebSocket disconnected: {}", session.getId());
    }

    public void sendEventUpdate(Long eventId, String status, List<DamageResult> results) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("type", "event_update");
        message.put("eventId", eventId);
        message.put("status", status);

        List<Map<String, Object>> resultList = new ArrayList<>();
        for (DamageResult r : results) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("targetName", r.getTargetName());
            item.put("targetType", r.getTargetType());
            item.put("hitFlag", r.getHitFlag());
            item.put("distance", r.getDistance());
            item.put("damageLevel", r.getDamageLevel());
            item.put("shockwaveOverpressure", r.getShockwaveOverpressure());
            item.put("shockwaveDamageLevel", r.getShockwaveDamageLevel());
            item.put("penetrationDepth", r.getPenetrationDepth());
            item.put("penetrationDamageLevel", r.getPenetrationDamageLevel());
            item.put("fragmentHitCount", r.getFragmentHitCount());
            item.put("fragmentKillProbability", r.getFragmentKillProbability());
            item.put("fragmentDamageLevel", r.getFragmentDamageLevel());
            item.put("overallDamageScore", r.getOverallDamageScore());
            item.put("preIntegrity", r.getPreIntegrity());
            item.put("postIntegrity", r.getPostIntegrity());
            item.put("explanation", r.getExplanation());
            if (r.getTargetLocation() != null) {
                item.put("latitude", r.getTargetLocation().getLatitude());
                item.put("longitude", r.getTargetLocation().getLongitude());
            }
            resultList.add(item);
        }
        message.put("results", resultList);

        try {
            String json = objectMapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(json);
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    try {
                        session.sendMessage(textMessage);
                    } catch (IOException e) {
                        log.error("WebSocket send error: {}", e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            log.error("WebSocket message build error: {}", e.getMessage());
        }
    }
}
