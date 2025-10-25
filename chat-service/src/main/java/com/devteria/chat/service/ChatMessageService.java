package com.devteria.chat.service;

import com.devteria.chat.dto.request.ChatMessageRequest;
import com.devteria.chat.dto.response.ChatMessageResponse;
import com.devteria.chat.dto.response.UserProfileResponse;
import com.devteria.chat.entity.ChatMessage;
import com.devteria.chat.entity.ParticipantInfo;
import com.devteria.chat.exception.AppException;
import com.devteria.chat.exception.ErrorCode;
import com.devteria.chat.mapper.ChatMessageMapper;
import com.devteria.chat.repository.ChatMessageRepository;
import com.devteria.chat.repository.ConversationRepository;
import com.devteria.chat.repository.httpclient.ProfileClient;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ChatMessageService {
    ChatMessageRepository chatMessageRepository;
    ProfileClient profileClient;
    ChatMessageMapper chatMessageMapper;
    ConversationRepository conversationRepository;

    public List<ChatMessageResponse> getMessages(String conversationId) {
        // valid Conversation
        var userid = SecurityContextHolder.getContext().getAuthentication().getName();
        var conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CONVERSATION))
                .getParticipants()
                .stream()
                .filter(participantInfo -> userid.equals(participantInfo.getUserId()))
                .findAny()
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CONVERSATION));

        List<ChatMessage> listMessage = chatMessageRepository.findAllByConversationIdOrderByCreatedDateDesc(conversationId);

        return listMessage.stream().map(this::toChatMessageResponse).toList();
    }

    public ChatMessageResponse create(ChatMessageRequest request) {
        // valid Conversation
        var userid = SecurityContextHolder.getContext().getAuthentication().getName();
        var conversation = conversationRepository.findById(request.getConversationId())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CONVERSATION))
                .getParticipants()
                .stream()
                .filter(participantInfo -> userid.equals(participantInfo.getUserId()))
                .findAny()
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CONVERSATION));

        var userProfile = profileClient.getProfile(userid);
        if(Objects.isNull(userProfile)) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        UserProfileResponse userProfileResponse = userProfile.getResult();

        ChatMessage chatMessage = ChatMessage.builder()
                .conversationId(request.getConversationId())
                .message(request.getMessage())
                .createdDate(Instant.now())
                .sender(ParticipantInfo.builder()
                        .firstName(userProfileResponse.getFirstName())
                        .lastName(userProfileResponse.getLastName())
                        .avatar(userProfileResponse.getAvatar())
                        .userId(userid)
                        .username(userProfileResponse.getUsername())
                        .build())
                .build();

        chatMessageRepository.save(chatMessage);

        return toChatMessageResponse(chatMessage);
    }

    private ChatMessageResponse toChatMessageResponse(ChatMessage chatMessage) {
        var userId = SecurityContextHolder.getContext().getAuthentication().getName();
        ChatMessageResponse chatMessageResponse = chatMessageMapper.toChatMessageResponse(chatMessage);

        chatMessageResponse.setMe(userId.equals(chatMessage.getSender().getUserId()));

        return chatMessageResponse;
    }
}