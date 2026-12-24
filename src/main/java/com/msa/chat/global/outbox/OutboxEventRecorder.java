package com.msa.chat.global.outbox;

import com.msa.chat.global.event.EventMessage;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

/**
 * [Outbox 1단계: 기록]
 * 서비스가 eventPublisher.publishEvent(EventMessage) 를 부르면 여기로 온다.
 * 이벤트를 RabbitMQ 로 "바로 보내지 않고" outbox 테이블에 한 줄로 "적어 두기만" 한다.
 * 실제 전송은 OutboxRelayService(2단계) 가 나중에 한다.
 * 전체 흐름
 *   [업무 트랜잭션]  좋아요 저장 → publishEvent → (커밋 직전) 여기서 outbox 행 저장 → 커밋
 *   [발송기, 2초마다] outbox 에서 pending 행을 꺼내 RabbitMQ 로 전송 → sent 로 표시
 */
@Slf4j
@Component
@AllArgsConstructor
public class OutboxEventRecorder {
    // EventMessage 객체 JSON 문자열 양방향 변환기. spring이 설정해 둔 것을 주입받아서
    // 날짜 형식 등 예전에 rabbitmq로 직접 보내던것과 똑같이 나와야 함
    private final ObjectMapper objectMapper;
    private final OutboxRepository outboxRepository;

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void connectEvent(EventMessage event){
        Outbox save = Outbox.builder()
                .eventId(event.getEventId())
                .type(event.getType())
                .payload(objectMapper.writeValueAsString(event))
                .build();
        outboxRepository.save(save);
        log.info("OutBox 저장: type={}", event.getType());
    }
}
