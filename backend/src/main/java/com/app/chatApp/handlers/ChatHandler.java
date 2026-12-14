package com.app.chatApp.handlers;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.app.chatApp.dto.TransientMessageDto;
import com.app.chatApp.service.OneTimeTicketService;
import com.app.chatApp.vo.enums.MessageStatus;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
@SuppressWarnings("null")
public class ChatHandler extends TextWebSocketHandler {

    private final OneTimeTicketService ticketService;
    private final ObjectMapper objectMapper;

    ChatHandler(OneTimeTicketService ticketService, ObjectMapper objectMapper) {
        this.ticketService = ticketService;
        this.objectMapper = objectMapper;
    }

    Map<String, WebSocketSession> users = new ConcurrentHashMap<>();

    private boolean isSamePhoneNumber(String a, String b) {
        if (a == null || b == null) return false;
        if (a.equals(b)) return true;
        String cleanA = a.replaceAll("[^0-9]", "");
        String cleanB = b.replaceAll("[^0-9]", "");
        if (cleanA.equals(cleanB)) return true;
        if (cleanA.length() >= 10 && cleanB.length() >= 10) {
            String tailA = cleanA.substring(cleanA.length() - 10);
            String tailB = cleanB.substring(cleanB.length() - 10);
            return tailA.equals(tailB);
        }
        return false;
    }

    private WebSocketSession getSessionForUser(String targetMblNo) {
        if (targetMblNo == null) return null;
        WebSocketSession direct = users.get(targetMblNo);
        if (direct != null && direct.isOpen()) return direct;

        for (Map.Entry<String, WebSocketSession> entry : users.entrySet()) {
            if (isSamePhoneNumber(entry.getKey(), targetMblNo)) {
                if (entry.getValue() != null && entry.getValue().isOpen()) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) throws Exception {
        String ticket = session.getUri().getQuery().split("=")[1];

        String mblNo = ticketService.redeemTicket(ticket);
        if (mblNo == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        session.getAttributes().put("mblNo", mblNo);

        users.put(mblNo, session);

        // Send list of currently online users to the connected user
        try {
            Map<String, Object> onlineListEvent = new HashMap<>();
            onlineListEvent.put("type", "ONLINE_USERS_LIST");
            onlineListEvent.put("users", users.keySet());
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(onlineListEvent)));
        } catch (Exception e) {
            // System.err.println("Failed to send online users list to " + mblNo + ": " + e.getMessage());
        }

        // Broadcast to other users that this user is online
        broadcastUserStatus(mblNo, "ONLINE");
    }

    private void broadcastUserStatus(String mblNo, String status) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "USER_STATUS");
        event.put("user", mblNo);
        event.put("status", status);
        try {
            String json = objectMapper.writeValueAsString(event);
            TextMessage textMessage = new TextMessage(json);
            for (Map.Entry<String, WebSocketSession> entry : users.entrySet()) {
                if (!entry.getKey().equals(mblNo)) {
                    WebSocketSession wsSession = entry.getValue();
                    if (wsSession != null && wsSession.isOpen()) {
                        wsSession.sendMessage(textMessage);
                    }
                }
            }
        } catch (Exception e) {
            // System.err.println("Failed to broadcast user status: " + e.getMessage());
        }
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) throws Exception {

        TransientMessageDto msg = objectMapper.readValue(message.getPayload(), TransientMessageDto.class);

        String sessionMblNo = (String) session.getAttributes().get("mblNo");

        if (sessionMblNo != null && isSamePhoneNumber(sessionMblNo, msg.getSender())) {
            if ("PING".equals(msg.getType())) {
                return;
            }
            if ("EDIT".equals(msg.getType())) {
                try {
                    msg.setIsEdited(true);

                    String editJson = objectMapper.writeValueAsString(msg);

                    if (session != null && session.isOpen()) {
                        session.sendMessage(new TextMessage(editJson));
                    }
                    WebSocketSession receiverSession = getSessionForUser(msg.getReceiver());
                    if (receiverSession != null && receiverSession.isOpen() && !receiverSession.equals(session)) {
                        receiverSession.sendMessage(new TextMessage(editJson));
                    }
                } catch (Exception e) {
                    // System.err.println("Failed to process EDIT event: " + e.getMessage());
                }
                return;
            }
            if ("DELETE_FOR_ME".equals(msg.getType())) {
                return;
            }
            if ("DELETE_EVERYONE".equals(msg.getType())) {
                try {
                    msg.setIsDeletedForEveryone(true);

                    String deleteJson = objectMapper.writeValueAsString(msg);
                    if (session != null && session.isOpen()) {
                        session.sendMessage(new TextMessage(deleteJson));
                    }
                    WebSocketSession receiverSession = getSessionForUser(msg.getReceiver());
                    if (receiverSession != null && receiverSession.isOpen() && !receiverSession.equals(session)) {
                        receiverSession.sendMessage(new TextMessage(deleteJson));
                    }
                } catch (Exception e) {
                    // System.err.println("Failed to process DELETE_EVERYONE event: " + e.getMessage());
                }
                return;
            }
            if ("READ".equals(msg.getType())) {
                WebSocketSession originalSenderSession = getSessionForUser(msg.getReceiver());
                if (originalSenderSession != null && originalSenderSession.isOpen()) {
                    Map<String, Object> updateEvent = new HashMap<>();
                    updateEvent.put("type", "STATUS_UPDATE");
                    updateEvent.put("sender", msg.getReceiver());
                    updateEvent.put("receiver", msg.getSender());
                    updateEvent.put("status", "READ");
                    originalSenderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(updateEvent)));
                }
                return;
            }
            if (msg.getSender() != null && isSamePhoneNumber(msg.getSender(), msg.getReceiver())) {
                msg.setType("CHAT");
                msg.setStatus(MessageStatus.READ);
                String chatJson = objectMapper.writeValueAsString(msg);
                session.sendMessage(new TextMessage(chatJson));
                return;
            }

            msg.setType("CHAT");
            WebSocketSession receiverSession = getSessionForUser(msg.getReceiver());
            // Both Online
            if (receiverSession != null && receiverSession.isOpen()) {
                msg.setStatus(MessageStatus.DELIVERED);
                String chatJson = objectMapper.writeValueAsString(msg);
                receiverSession.sendMessage(new TextMessage(chatJson));
                if (!receiverSession.equals(session)) {
                    session.sendMessage(new TextMessage(chatJson));
                }
            }
            // sender Online , Receiver Offline
            else {
                msg.setStatus(MessageStatus.SENT);
                String chatJson = objectMapper.writeValueAsString(msg);
                session.sendMessage(new TextMessage(chatJson));
            }
        }
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status)
            throws Exception {
        String mblNo = (String) session.getAttributes().get("mblNo");
        if (mblNo != null) {
            boolean removed = users.remove(mblNo, session);
            if (removed) {
                broadcastUserStatus(mblNo, "OFFLINE");
            }
        }
    }
}
