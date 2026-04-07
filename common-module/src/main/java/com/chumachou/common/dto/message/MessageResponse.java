package com.chumachou.common.dto.message;

import com.chumachou.common.dto.user.UserSummary;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {
    private Long id;
    private Long chatId;
    private UserSummary sender;
    private String content;
    private String type;
    private LocalDateTime createdAt;
}
