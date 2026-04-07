package com.chumachou.common.dto.message;

import com.chumachou.common.enums.MessageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendMessageRequest {

    @NotNull(message = "Chat ID is required")
    private Long chatId;

    @NotBlank(message = "Content is required")
    @Size(max = 4096, message = "Content must be less than 4096 characters")
    private String content;

    private MessageType type;
}
