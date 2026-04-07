package com.chumachou.client.api;

import com.chumachou.common.dto.auth.AuthResponse;
import com.chumachou.common.dto.auth.LoginRequest;
import com.chumachou.common.dto.auth.RegisterRequest;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class AuthClient extends ApiClient {

    private static final String AUTH_URL = BASE_URL + "/auth";

    public CompletableFuture<AuthResponse> login(LoginRequest loginRequest) {
        try {
            String json = objectMapper.writeValueAsString(loginRequest);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(AUTH_URL + "/loginByLogin"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(resp -> {
                        if (resp.statusCode() == 200) {
                            try {
                                return objectMapper.readValue(resp.body(), AuthResponse.class);
                            } catch (Exception e) {
                                throw new RuntimeException("Failed to parse response", e);
                            }
                        }
                        throw new RuntimeException("Login failed. Status: " + resp.statusCode() + " " + resp.body());
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<AuthResponse> register(RegisterRequest registerRequest) {
        try {
            String json = objectMapper.writeValueAsString(registerRequest);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(AUTH_URL + "/register"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(resp -> {
                        if (resp.statusCode() == 200 || resp.statusCode() == 201) {
                            try {
                                return objectMapper.readValue(resp.body(), AuthResponse.class);
                            } catch (Exception e) {
                                throw new RuntimeException("Failed to parse response", e);
                            }
                        }
                        throw new RuntimeException("Register failed. Status: " + resp.statusCode() + " " + resp.body());
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}
