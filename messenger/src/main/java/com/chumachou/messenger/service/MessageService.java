package com.chumachou.messenger.service;

import com.chumachou.common.dto.message.MessageResponse;
import com.chumachou.common.dto.message.SendMessageRequest;
import com.chumachou.common.dto.message.SendMessageResponse;
import com.chumachou.common.dto.user.UserSummary;
import com.chumachou.messenger.model.entity.ChatEntity;
import com.chumachou.messenger.model.entity.MessageEntity;
import com.chumachou.messenger.model.entity.UserEntity;
import com.chumachou.common.enums.MessageType;
import com.chumachou.messenger.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Сервис для работы с сообщениями.
 * <p>
 * Ключевая особенность: после сохранения сообщения в БД выполняется
 * WebSocket broadcast на топик {@code /topic/chat.{chatId}}.
 * Все клиенты, подписанные на этот топик, получают сообщение мгновенно.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MessageService {

    private final MessageRepository messageRepository;
    private final ChatService chatService;

    /** Spring STOMP broker — используется для broadcast сообщений подписчикам. */
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Сохраняет сообщение в БД и рассылает его всем участникам чата через WebSocket.
     * <p>
     * Если {@code createdAt} не был проставлен Hibernate до broadcast —
     * используется {@code LocalDateTime.now()} как fallback.
     *
     * @param request     данные сообщения (chatId, content, type)
     * @param currentUser аутентифицированный отправитель
     * @return подтверждение отправки
     */
    public SendMessageResponse sendMessage(SendMessageRequest request, UserEntity currentUser) {
        ChatEntity chat = chatService.getChatOrThrow(request.getChatId());
        chatService.checkAccess(chat, currentUser);

        MessageEntity message = new MessageEntity();
        message.setChat(chat);
        message.setSender(currentUser);
        message.setContent(request.getContent());
        message.setType(request.getType() != null ? request.getType() : MessageType.TEXT);
        MessageEntity saved = messageRepository.save(message);

        MessageResponse event = MessageResponse.builder()
                .id(saved.getId())
                .chatId(chat.getId())
                .sender(UserSummary.builder()
                        .uuid(currentUser.getUuid())
                        .login(currentUser.getLogin())
                        .displayName(currentUser.getDisplayName())
                        .build())
                .content(saved.getContent())
                .type(saved.getType().name())
                .createdAt(saved.getCreatedAt() != null ? saved.getCreatedAt() : java.time.LocalDateTime.now())
                .build();

        // Broadcast всем подписчикам топика этого чата
        messagingTemplate.convertAndSend("/topic/chat." + chat.getId(), event);

        return SendMessageResponse.builder()
                .message("Message sent successfully")
                .build();
    }

    /**
     * Возвращает страницу сообщений чата в порядке убывания даты.
     * Доступ проверяется — пользователь должен быть участником чата.
     *
     * @param chatId      идентификатор чата
     * @param pageable    параметры пагинации и сортировки
     * @param currentUser аутентифицированный пользователь
     * @return страница {@link MessageResponse}
     */
    @Transactional(readOnly = true)
    public Page<MessageResponse> getMessages(Long chatId, Pageable pageable, UserEntity currentUser) {
        ChatEntity chat = chatService.getChatOrThrow(chatId);
        chatService.checkAccess(chat, currentUser);

        return messageRepository.findByChat(chat, pageable)
                .map(m -> MessageResponse.builder()
                        .id(m.getId())
                        .chatId(chat.getId())
                        .sender(UserSummary.builder()
                                .uuid(m.getSender().getUuid())
                                .login(m.getSender().getLogin())
                                .displayName(m.getSender().getDisplayName())
                                .build())
                        .content(m.getContent())
                        .type(m.getType().name())
                        .createdAt(m.getCreatedAt())
                        .build());
    }
}
