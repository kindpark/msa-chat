package com.msa.chat.outbox;

import com.msa.chat.dto.EventMessage;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

/**
 * [Outbox 1단계: 기록]
 * 서비스가 eventPublisher.publishEvent(EventMessage) 를 부르면 여기로 온다.
 * 이벤트를 RabbitMQ 로 "바로 보내지 않고" outbox 테이블에 한 줄로 "적어 두기만" 한다.
 * 실제 전송은 OutboxRelayService(2단계) 가 나중에 한다.
 *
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

    /*
     * BEFORE_COMMIT: 업무 트랜잭션이 "커밋되기 직전", 아직 그 트랜잭션 안에 있을 때 실행된다.
     *  → 좋아요 저장과 outbox 저장이 같은 트랜잭션에 묶인다.
     *  → 커밋되면 둘 다 남고, 롤백되면 둘 다 사라진다 ("좋아요는 됐는데 이벤트는 없음"이 생길 수 없다).
     *
     * 왜 AFTER_COMMIT 이 아닌가:
     *  AFTER_COMMIT 은 이미 커밋이 끝난 뒤라, 여기서 저장이 실패해도 좋아요는 되돌릴 수 없다.
     *  예전 코드(AFTER_COMMIT 에서 RabbitMQ 로 바로 전송)가 바로 그 문제로 이벤트를 잃을 수 있었다.
     *
     * try-catch 가 없는 이유:
     *  저장이나 JSON 변환이 실패하면 예외가 그대로 올라가 업무 트랜잭션 전체가 롤백된다.
     */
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
