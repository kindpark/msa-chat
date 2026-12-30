package com.msa.chat.client;

import com.msa.chat.global.common.BusinessException;
import com.msa.chat.global.common.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.lang.reflect.Type;
import java.time.Duration;
import java.util.List;

/**
 * user-service 에 팔로우 관계를 묻는다. post-feed 의 HttpFollowReader 와 같은 내부 API 를 쓴다.
 * 실패하면 SERVICE_UNAVAILABLE (fail-closed): "보내도 되나" 를 모르면 보내지 않는다.
 * 지금은 팔로잉 목록 전체를 받아 확인한다. 한 쌍만 묻는 내부 API 는 명세 15.7 미결
 */
@Component
public class FollowChecker {
    private final RestClient client;

    public FollowChecker(
            @Value("${user-service.url}")
            String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    /** follower 가 following 을 팔로우하고 있나 */
    public boolean hasFollows(Long followerId, Long followingId) {
        try {
            List<Long> ids = client.get()
                    .uri("/internal/users/{userId}/following-ids", followerId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Long>>() {});
            return ids != null && ids.contains(followingId);
        } catch (RestClientException e) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    /** 한 쌍의 팔로우 여부 조회*/
    public boolean hasFollow(Long followerId, Long followingId){
        try{
            Boolean isFollow = client.get()
                    .uri(
                            uriBuilder -> uriBuilder
                                    .path("/internal/users/{followerId}/following/{followingId}")
                            .build(followerId, followingId))
                    .retrieve()
                    .body(Boolean.class);
            return Boolean.TRUE.equals(isFollow);
        }catch(RestClientException e){
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }
}
