package com.chumachou.client.api;

import com.chumachou.common.dto.user.DeleteUserRequest;
import com.chumachou.common.dto.user.UserResponse;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class UserClient extends ApiClient {

    private static final String USERS_URL = BASE_URL + "/users";

    public CompletableFuture<UserResponse> getMe() {
        return get(USERS_URL + "/me", UserResponse.class);
    }

    public CompletableFuture<UserResponse> getByLogin(String login) {
        return get(USERS_URL + "/" + login, UserResponse.class);
    }

    public CompletableFuture<Void> deleteMe(String password) {
        DeleteUserRequest req = new DeleteUserRequest();
        req.setPassword(password);
        try {
            String json = objectMapper.writeValueAsString(req);
            HttpRequest request = authorizedRequest(USERS_URL + "/me")
                    .method("DELETE", HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(resp -> {
                        LOG.info("Delete account response: " + resp.statusCode());
                        if (resp.statusCode() == 204 || resp.statusCode() == 200) return null;
                        throw new RuntimeException("HTTP " + resp.statusCode() + ": " + resp.body());
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}
