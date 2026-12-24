package com.msa.chat.global.outbox;

import com.msa.chat.global.common.outbox.NonRetryableOutboxException;
import com.msa.chat.global.common.outbox.RetryableOutboxException;
import com.msa.chat.global.config.RabbitMQConfig;
import com.msa.chat.global.event.EventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@EnableScheduling // scheduled 동작하게 하는 스위치
@RequiredArgsConstructor
public class OutboxRelayService {
    // 첫 실패 이후 이만큼 일시 실패만 이어지면 경고를 한 번 남긴다
    static final Duration OUTAGE_WARN_AFTER = Duration.ofMinutes(1);
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;
    // 이번에 끊기기 시작한 시각(첫 일시 실패). null 이면 지금은 끊긴 상태가 아니다.
    // 실패할 때 비어 있으면 넣고, 성공하면 비운다. 마지막 성공부터 재면
    // 보낼 이벤트가 없던 시간까지 장애 시간에 들어가므로 첫 실패부터 잰다
    private Instant firstFailureAt;
    Clock clock = Clock.systemUTC();
    private boolean outageWarned = false;
    @Scheduled(fixedDelay = 2000)
    public void processPendingEvents(){
        // 보내는 행의 수가 중요한게 아니라, 적절한 시기에 종료되는것이 중요함.
        // 행이 50개건 100개건 20개건 이 프로그램에 큰 변화는 없다. 일단은 ID 오름차순으로 100개 꺼냄
        List<Outbox> pendingEvents = outboxRepository.findTop100ByStatusOrderByIdAsc("pending");
        for(Outbox outbox : pendingEvents){
            try{
                // 저장해둔 JSON 문자열을 다시 eventmessage로 읽는다.
                // 문자열을 그대로 convertandsend에 넣으면 json이 문자열을 한번 더 감싸서, 객체로 되돌려 보낸다.
                EventMessage message = readPayload(outbox);

                // rabbitmq로 전송, routing key = event type
                CorrelationData correlationData = new CorrelationData(outbox.getEventId());
                rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, outbox.getType(), message, correlationData);

                // 브로커의 확인 응답을 기다린다.
                CorrelationData.Confirm confirm = correlationData.getFuture().get(3, TimeUnit.SECONDS);

                if (!confirm.ack()) {
                    // nack: 브로커가 지금은 못 받는다 (자원 부족 등) → 나중에 다시
                    throw new RetryableOutboxException("RabbitMQ 브로커 Nack 응답 : " + confirm.reason());
                }
                if (correlationData.getReturned() != null) {
                    // 반송: 라우팅 키에 묶인 큐가 없다 → 사람이 큐 설정을 고쳐야 한다
                    throw new NonRetryableOutboxException("RabbitMQ 큐 라우팅 실패 (Returned) - routingKey: " + outbox.getType());
                }
                outbox.markAsSent();
                outboxRepository.save(outbox);
                onSuccess();
            }  catch (InterruptedException e) {
                // 서버가 꺼지는 중이라는 신호. 표시를 되살리고 반복문을 멈춘다
                // (멈추지 않으면 꺼지는 중에도 남은 행을 보내고, sent 표시를 못 할 수 있다)
                Thread.currentThread().interrupt();
                break;
            } catch (NonRetryableOutboxException e) {
                // 영구 실패: 확실히 아는 것만 (JSON 깨짐, 반송). 사람이 고쳐야 하므로 바로 failed
                outbox.increaseAttempts();
                outbox.markAsFailed();
                log.error("아웃박스 이벤트 발행 영구 실패 - id: {}, type: {}, error: {}",
                        outbox.getId(), outbox.getType(), e.getMessage(), e);
                save(outbox);
            } catch (Exception e) {
                // 일시 실패: 그 밖의 전부 (연결 실패, 확인 응답 타임아웃, nack, 모르는 예외).
                // 상태는 pending 그대로, 시도 횟수만 기록 → 다음 주기에 다시 시도된다
                outbox.increaseAttempts();
                log.debug("아웃박스 이벤트 발행 일시 실패 ({}번째) - id: {}, error: {}",
                        outbox.getAttempts(), outbox.getId(), e.toString());
                save(outbox);
                onTransientFailure(e);
            }
        }
    }
    private EventMessage readPayload(Outbox outbox){
        try{
            EventMessage message = objectMapper.readValue(outbox.getPayload(), EventMessage.class);
            if (message == null) {
                throw new NonRetryableOutboxException("JSON 파싱 에러: payload 가 null");
            }
            return message;
        } catch (JacksonException e) {
            throw new NonRetryableOutboxException("JSON 파싱 에러", e);
        }
    }
    private void onSuccess() {
        if (outageWarned) {
            long downSeconds = (firstFailureAt != null)
                    ? Duration.between(firstFailureAt, clock.instant()).toSeconds()
                    : 0L;
            log.info("아웃박스 발행 복구됨 - 끊긴 시간: {}초", downSeconds);
            outageWarned = false;
        }
        firstFailureAt = null;
    }
    private void onTransientFailure(Exception e) {
        Instant now = clock.instant();
        if(firstFailureAt == null){
            firstFailureAt = now;
        }
        Duration down = Duration.between(firstFailureAt, now);
        if (!outageWarned && down.compareTo(OUTAGE_WARN_AFTER) >= 0) {
            // 행마다·주기마다가 아니라 끊긴 동안 한 번만. 복구되면 onSuccess 가 "복구됨" 을 한 번 남긴다
            log.warn("아웃박스 발행이 {}초째 실패 중입니다. RabbitMQ 상태를 확인하세요. 마지막 오류: {}",
                    down.toSeconds(), e.toString());
            outageWarned = true;
        }
    }

    // 실패 상태·시도 횟수도 즉시 커밋한다. 이 save 까지 실패하면(DB 장애) 로그만 남기고 다음 행으로 넘어간다.
    // DB 에는 이전 상태가 그대로 있으므로 다음 주기에 다시 시도된다
    private void save(Outbox outbox) {
        try {
            outboxRepository.save(outbox);
        } catch (Exception dbEx) {
            log.error("아웃박스 실패 상태 업데이트 중 DB 오류 발생 - id: {}", outbox.getId(), dbEx);
        }
    }

    // 테스트에서 경고 상태를 확인할 때 쓴다
    boolean isOutageWarned() {
        return outageWarned;
    }
}
