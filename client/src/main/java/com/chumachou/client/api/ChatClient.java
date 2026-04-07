package com.chumachou.client.api;

import com.chumachou.common.dto.chat.ChatResponse;
import com.chumachou.common.dto.chat.CreateChatRequest;
import com.chumachou.common.dto.chat.CreateChatResponse;
import com.chumachou.common.dto.user.PartisipantResponse;
import com.fasterxml.jackson.core.type.TypeReference;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ChatClient extends ApiClient {

    private static final String CHATS_URL = BASE_URL + "/chats";

    public CompletableFuture<List<ChatResponse>> getMyChats() {
        HttpRequest request = authorizedRequest(CHATS_URL).GET().build();
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(resp -> {
                    if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                        try {
                            return objectMapper.readValue(resp.body(),
                                    new TypeReference<List<ChatResponse>>() {});
                        } catch (Exception e) {
                            throw new RuntimeException("Failed to parse chats", e);
                        }
                    }
                    throw new RuntimeException("HTTP " + resp.statusCode() + ": " + resp.body());
                });
    }

    public CompletableFuture<List<PartisipantResponse>> getParticipants(Long chatId) {
        String url = CHATS_URL + "/" + chatId + "/participants";
        HttpRequest request = authorizedRequest(url).GET().build();
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(resp -> {
                    if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                        try {
                            return objectMapper.readValue(resp.body(),
                                    new TypeReference<List<PartisipantResponse>>() {});
                        } catch (Exception e) {
                            throw new RuntimeException("Failed to parse participants", e);
                        }
                    }
                    throw new RuntimeException("HTTP " + resp.statusCode() + ": " + resp.body());
                });
    }

    public CompletableFuture<CreateChatResponse> createChat(CreateChatRequest req) {
        return post(CHATS_URL, req, CreateChatResponse.class);
    }
}
