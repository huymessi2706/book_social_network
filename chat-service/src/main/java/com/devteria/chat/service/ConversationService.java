package com.devteria.chat.service;

import com.devteria.chat.dto.request.ConversationRequest;
import com.devteria.chat.dto.response.ConversationResponse;
import com.devteria.chat.dto.response.UserProfileResponse;
import com.devteria.chat.entity.Conversation;
import com.devteria.chat.entity.ParticipantInfo;
import com.devteria.chat.exception.AppException;
import com.devteria.chat.exception.ErrorCode;
import com.devteria.chat.mapper.ConversationMapper;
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
import java.util.StringJoiner;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConversationService {
    ConversationRepository conversationRepository;
    ProfileClient profileClient;
    ConversationMapper conversationMapper;

    private String getUserId(){
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    public List<ConversationResponse> myConversations() {
        var listConversation = conversationRepository.findAllByParticipantIdsContains(getUserId());

        return listConversation.stream().map(this::toConversationResponse).toList();
    }

    public ConversationResponse create(ConversationRequest request) {
        var participantId = request.getParticipantIds().getFirst();
        var sortedParticipants = request.getParticipantIds().stream().sorted().toList();

        UserProfileResponse currentUserInfo = profileClient.getProfile(getUserId()).getResult();
        UserProfileResponse participantInfo = profileClient.getProfile(participantId).getResult();

        log.info(currentUserInfo.getUserId());
        log.info(participantInfo.getUserId());

        if (Objects.isNull(participantInfo) || Objects.isNull(currentUserInfo)) {
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }

        List<ParticipantInfo> listParticipants = List.of(
                ParticipantInfo.builder()
                        .username(currentUserInfo.getUsername())
                        .avatar(currentUserInfo.getAvatar())
                        .firstName(currentUserInfo.getFirstName())
                        .lastName(currentUserInfo.getLastName())
                        .userId(currentUserInfo.getUserId())
                        .build(),
                ParticipantInfo.builder()
                        .username(participantInfo.getUsername())
                        .avatar(participantInfo.getAvatar())
                        .firstName(participantInfo.getFirstName())
                        .lastName(participantInfo.getLastName())
                        .userId(participantInfo.getUserId())
                        .build()
        );

        var conversation = Conversation.builder()
                .participants(listParticipants)
                .type(request.getType())
                .participantsHash(generateParticipantHash(sortedParticipants))
                .createdDate(Instant.now())
                .modifiedDate(Instant.now())
                .build();

        var createdConversation = conversationRepository.save(conversation);

        return toConversationResponse(createdConversation);
    }

    private String generateParticipantHash(List<String> ids) {
        StringJoiner stringJoiner = new StringJoiner("_");
        ids.forEach(stringJoiner::add);
        return stringJoiner.toString();
    }

    private ConversationResponse toConversationResponse(Conversation conversation) {
        ConversationResponse conversationResponse = conversationMapper.toConversationResponse(conversation);

        conversation.getParticipants().stream()
                .filter(participantInfo -> !participantInfo.getUserId().equals(getUserId()))
                .findFirst().ifPresent(participantInfo -> {
                    conversationResponse.setConversationName(participantInfo.getUsername());
                    conversationResponse.setConversationAvatar(participantInfo.getAvatar());
                });

        log.info(conversationResponse.getConversationName());
        log.info(conversationResponse.getConversationAvatar());

        return conversationResponse;
    }
}
