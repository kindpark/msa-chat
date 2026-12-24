package com.msa.chat.client;

import com.msa.chat.global.common.BusinessException;
import com.msa.chat.global.common.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Component
public class UsersChecker {
    private final RestClient client;
    public UsersChecker(
            @Value("${user-service.url}")
            String baseUrl
    ){
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }
    public boolean hasUsers(Long userId){
        try{
            Boolean result = client.get()
                    .uri("/internal/users/{id}/exists", userId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Boolean>() {
                    });
            return Boolean.TRUE.equals(result);
        }catch (RestClientException e) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }
}
