package com.devteria.chat.repository;

import com.devteria.chat.entity.ChatMessage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {
    Optional<ChatMessage> findByConversationIdOrderByCreatedDateDesc(String conversationId);
    List<ChatMessage> findAllByConversationIdOrderByCreatedDateDesc(String conversationId);
}
