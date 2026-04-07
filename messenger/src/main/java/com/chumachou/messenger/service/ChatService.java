package com.chumachou.messenger.service;

import com.chumachou.common.dto.chat.ChatResponse;
import com.chumachou.common.dto.chat.CreateChatRequest;
import com.chumachou.common.dto.chat.CreateChatResponse;
import com.chumachou.common.dto.user.PartisipantResponse;
import com.chumachou.messenger.model.entity.ChatEntity;
import com.chumachou.messenger.model.entity.ChatParticipantEntity;
import com.chumachou.messenger.model.entity.MessageEntity;
import com.chumachou.messenger.model.entity.UserEntity;
import com.chumachou.common.enums.ChatType;
import com.chumachou.common.enums.UserChatRole;
import com.chumachou.messenger.repository.ChatParticipantRepository;
import com.chumachou.messenger.repository.ChatRepository;
import com.chumachou.messenger.repository.MessageRepository;
import com.chumachou.messenger.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Сервис для управления чатами и их участниками.
 * <p>
 * Бизнес-правила:
 * <ul>
 *   <li>Нельзя создать приватный чат с самим собой</li>
 *   <li>Нельзя создать дублирующий приватный чат с тем же пользователем</li>
 *   <li>Групповой чат обязан иметь название</li>
 *   <li>Создатель чата получает роль {@link UserChatRole#ADMIN}, остальные — {@link UserChatRole#MEMBER}</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ChatService {

    private final ChatRepository chatRepository;
    private final ChatParticipantRepository chatParticipantRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    /**
     * Создаёт новый чат и добавляет участников.
     *
     * @param request     параметры чата (участники, название, тип)
     * @param currentUser создатель чата
     * @return идентификатор созданного чата
     * @throws IllegalArgumentException при нарушении бизнес-правил
     */
    public CreateChatResponse createChat(CreateChatRequest request, UserEntity currentUser) {
        List<String> participantLogins = request.getParticipantLogins();

        Set<String> uniqueLogins = new HashSet<>(participantLogins);
        if (uniqueLogins.size() != participantLogins.size()) {
            throw new IllegalArgumentException("Duplicate participants are not allowed");
        }

        if (uniqueLogins.size() == 1 && uniqueLogins.contains(currentUser.getLogin())) {
            throw new IllegalArgumentException("Cannot create a chat with yourself");
        }

        List<UserEntity> participants = userRepository.findAllByLoginIn(participantLogins);
        if (participants.size() != participantLogins.size()) {
            List<String> foundLogins = participants.stream().map(UserEntity::getLogin).toList();
            List<String> notFound = participantLogins.stream()
                    .filter(l -> !foundLogins.contains(l)).toList();
            throw new IllegalArgumentException("Users not found: " + notFound);
        }

        if (request.getType() == ChatType.GROUP
                && (request.getTitle() == null || request.getTitle().isBlank())) {
            throw new IllegalArgumentException("Group chat requires a title");
        }

        if (request.getType() == ChatType.PRIVATE) {
            List<UserEntity> others = participants.stream()
                    .filter(p -> !p.getLogin().equals(currentUser.getLogin()))
                    .toList();

            if (others.size() != 1) {
                throw new IllegalArgumentException("Private chat must have exactly one other participant");
            }

            UserEntity otherUser = others.get(0);
            if (chatParticipantRepository.existsChatBetweenUsersWithType(
                    currentUser, otherUser, ChatType.PRIVATE)) {
                throw new IllegalArgumentException(
                        "Private chat with user '" + otherUser.getLogin() + "' already exists");
            }
        }

        ChatEntity chat = new ChatEntity();
        chat.setType(request.getType());
        chat.setTitle(request.getTitle());
        chatRepository.save(chat);

        saveParticipant(chat, currentUser, UserChatRole.ADMIN);
        for (UserEntity participant : participants) {
            if (!participant.getLogin().equals(currentUser.getLogin())) {
                saveParticipant(chat, participant, UserChatRole.MEMBER);
            }
        }

        return CreateChatResponse.builder()
                .message("Chat created successfully")
                .chatId(chat.getId())
                .build();
    }

    /**
     * Возвращает список чатов пользователя с превью последнего сообщения.
     *
     * @param currentUser аутентифицированный пользователь
     * @return список {@link ChatResponse}
     */
    @Transactional(readOnly = true)
    public List<ChatResponse> getChats(UserEntity currentUser) {
        List<ChatParticipantEntity> participations =
                chatParticipantRepository.findByUser(currentUser);

        return participations.stream()
                .map(p -> {
                    ChatEntity chat = p.getChat();
                    Optional<MessageEntity> lastMsg =
                            messageRepository.findTopByChatOrderByCreatedAtDesc(chat);
                    return ChatResponse.builder()
                            .chatId(chat.getId())
                            .type(chat.getType().name())
                            .title(chat.getTitle())
                            .lastMessage(lastMsg.map(MessageEntity::getContent).orElse(null))
                            .lastMessageTime(lastMsg.map(MessageEntity::getCreatedAt).orElse(null))
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * Возвращает список участников чата.
     * Доступ проверяется — запрашивающий должен быть участником.
     *
     * @param chatId      идентификатор чата
     * @param currentUser аутентифицированный пользователь
     * @return список {@link PartisipantResponse}
     */
    @Transactional(readOnly = true)
    public List<PartisipantResponse> getParticipants(Long chatId, UserEntity currentUser) {
        ChatEntity chat = getChatOrThrow(chatId);
        checkAccess(chat, currentUser);

        return chatParticipantRepository.findByChat(chat).stream()
                .map(p -> PartisipantResponse.builder()
                        .uuid(p.getUser().getUuid())
                        .login(p.getUser().getLogin())
                        .displayName(p.getUser().getDisplayName())
                        .email(p.getUser().getUserEmail())
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * Находит чат по ID или бросает исключение.
     *
     * @param chatId идентификатор чата
     * @return {@link ChatEntity}
     * @throws IllegalArgumentException если чат не найден
     */
    ChatEntity getChatOrThrow(Long chatId) {
        return chatRepository.findById(chatId)
                .orElseThrow(() -> new IllegalArgumentException("Chat not found: " + chatId));
    }

    /**
     * Проверяет, является ли пользователь участником чата.
     *
     * @param chat чат
     * @param user пользователь
     * @throws ResponseStatusException 403 если пользователь не участник
     */
    void checkAccess(ChatEntity chat, UserEntity user) {
        if (!chatParticipantRepository.existsByChatAndUser(chat, user)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You are not a participant of this chat");
        }
    }

    /**
     * Создаёт запись участника чата с указанной ролью.
     *
     * @param chat чат
     * @param user пользователь
     * @param role роль в чате
     */
    private void saveParticipant(ChatEntity chat, UserEntity user, UserChatRole role) {
        ChatParticipantEntity cp = new ChatParticipantEntity();
        cp.setChat(chat);
        cp.setUser(user);
        cp.setRole(role);
        cp.setJoinedAt(LocalDateTime.now());
        chatParticipantRepository.save(cp);
    }
}
