package com.msa.chat.service;

import com.msa.chat.global.common.BusinessException;
import com.msa.chat.global.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class SpamLimitService {
    private final StringRedisTemplate redisTemplate;
    static final Duration ATTEMPT_WINDOW = Duration.ofSeconds(10);
    static final String ATTEMPT_KEY = "spam:attempt:";
    static final Integer MAX_ATTEMPTS = 20;
    public void checkAttempts(Long userId){
        String key = ATTEMPT_KEY + userId;
        try{
            Long count = redisTemplate.opsForValue().increment(key);
            Long expire = redisTemplate.getExpire(key);
            if (expire != null && expire == -1L) {
                redisTemplate.expire(key, ATTEMPT_WINDOW); // 만료 없으면 10초 시간제한
            }
            if (count > MAX_ATTEMPTS) {
                throw new BusinessException(ErrorCode.TOO_MANY_CHAT);
            }
        }catch (DataAccessException e) {
            // 3. Redis 장애 시 쪽지 기능은 정상 동작하도록 예외를 삼키고 통과 (Fail-Open)
            log.warn("Redis 장애로 스팸 제한 검사를 건너뜁니다. userId={}", userId, e);
        }
    }
}
