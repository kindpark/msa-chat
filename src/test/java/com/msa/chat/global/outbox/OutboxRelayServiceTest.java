package com.msa.chat.global.outbox;

import com.msa.chat.global.event.EventMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Spring 없이 도는 단위 테스트 (Docker 필요 없음) */
@ExtendWith(MockitoExtension.class)
class OutboxRelayServiceTest {
    @InjectMocks
    OutboxRelayService relayService;
    @Mock
    OutboxRepository outboxRepository;
    @Mock
    RabbitTemplate rabbitTemplate;
    @Spy // 실제로 JSON 을 읽고 써야 하므로 mock 이 아니라 진짜 객체
    ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void 오래_끊기면_경고는_한_번만_복구되면_해제() {
        // 발송기 전체의 상태(첫 실패 시각, 경고했는지)를 본다. 시각은 Clock 으로 움직인다
        Outbox row = new Outbox(
                "1",
                "dm.created",
                objectMapper.writeValueAsString(EventMessage.ofChat(1L, 2L, 1L, "안녕")));
        ReflectionTestUtils.setField(row, "id", 1L);
        when(outboxRepository.findTop100ByStatusOrderByIdAsc("pending"))
                .thenReturn(List.of(row));
        doThrow(new AmqpConnectException(new java.net.ConnectException()))
                .when(rabbitTemplate).convertAndSend(anyString(),
                        anyString(), any(Object.class), any(CorrelationData.class));
        Instant start = Instant.parse("2026-12-01T00:00:00Z");

        // 끊긴 지 얼마 안 됨 → 경고 없음
        relayService.clock = Clock.fixed(start, ZoneOffset.UTC);
        relayService.processPendingEvents();
        assertThat(relayService.isOutageWarned()).isFalse();

        // 기준(1분)을 넘김 → 경고. 그 뒤로 계속 실패해도 경고 상태는 그대로 (다시 찍지 않는다)
        relayService.clock = Clock.fixed(start.plus(OutboxRelayService.OUTAGE_WARN_AFTER).plusSeconds(1), ZoneOffset.UTC);
        relayService.processPendingEvents();
        assertThat(relayService.isOutageWarned()).isTrue();
        relayService.processPendingEvents();
        assertThat(relayService.isOutageWarned()).isTrue();
        assertThat(row.getStatus()).isEqualTo("pending");

        // 브로커가 살아나 발송 성공 → 경고 해제, 행은 sent
        doAnswer(invocation -> {
            CorrelationData cd = invocation.getArgument(3);
            cd.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).convertAndSend(anyString(),
                anyString(), any(Object.class), any(CorrelationData.class));
        relayService.processPendingEvents();
        assertThat(relayService.isOutageWarned()).isFalse();
        assertThat(row.getStatus()).isEqualTo("sent");
    }

    @Test
    void 오래_보낼_것이_없다가_처음_실패하면_바로_경고하지_않는다() {
        // 장애 시간은 "마지막 성공"이 아니라 "첫 실패"부터 잰다.
        // 마지막 성공부터 재면, 보낼 이벤트가 없던 3시간까지 장애로 보고 첫 실패에 바로 경고한다
        Outbox sentRow = pendingRow(1L);
        Outbox failingRow = pendingRow(2L);
        when(outboxRepository.findTop100ByStatusOrderByIdAsc("pending"))
                .thenReturn(List.of(sentRow))
                .thenReturn(List.of(failingRow));
        // 첫 발송만 성공하고, 그 뒤로는 브로커에 연결되지 않는다
        doAnswer(invocation -> {
            CorrelationData cd = invocation.getArgument(3);
            cd.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).doThrow(new AmqpConnectException(new java.net.ConnectException()))
                .when(rabbitTemplate).convertAndSend(anyString(),
                        anyString(), any(Object.class), any(CorrelationData.class));

        // 01:00 발송 성공
        Instant success = Instant.parse("2026-12-01T01:00:00Z");
        relayService.clock = Clock.fixed(success, ZoneOffset.UTC);
        relayService.processPendingEvents();
        assertThat(sentRow.getStatus()).isEqualTo("sent");

        // 04:00 첫 실패 → 방금 끊겼으므로 경고 없음
        Instant firstFailure = success.plus(Duration.ofHours(3));
        relayService.clock = Clock.fixed(firstFailure, ZoneOffset.UTC);
        relayService.processPendingEvents();
        assertThat(failingRow.getAttempts()).isEqualTo(1);
        assertThat(relayService.isOutageWarned()).isFalse();

        // 첫 실패부터 기준(1분)을 넘김 → 경고
        relayService.clock = Clock.fixed(firstFailure.plus(OutboxRelayService.OUTAGE_WARN_AFTER).plusSeconds(1), ZoneOffset.UTC);
        relayService.processPendingEvents();
        assertThat(relayService.isOutageWarned()).isTrue();
        assertThat(failingRow.getStatus()).isEqualTo("pending");
    }

    private Outbox pendingRow(Long id) {
        Outbox row = new Outbox(
                String.valueOf(id),
                "dm.created",
                objectMapper.writeValueAsString(EventMessage.ofChat(1L, 2L, 1L, "안녕")));
        ReflectionTestUtils.setField(row, "id", id);
        return row;
    }
}
