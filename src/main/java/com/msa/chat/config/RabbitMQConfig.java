package com.msa.chat.config;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/**
 * chat 이 sns.events 에서 받아 갈 이벤트.
 *  - 큐는 chat 전용. alarm 의 notification.events 를 같이 쓰면 두 서비스가 메시지를 나눠 먹는다 (한 메시지는 한 컨슈머에게만 감)
 *  - DLX 도 chat 전용. alarm 의 sns.events.dlx 는 fanout 이라, 거기에 큐를 붙이면 alarm 의 실패 메시지까지 복사돼 들어온다
 */
@Configuration
@RequiredArgsConstructor
public class RabbitMQConfig {
    public static final String EXCHANGE_NAME = "sns.events";
    public static final String QUEUE = "chat.events";
    public static final String DLX = "chat.events.dlx";
    public static final String DLQ = "chat.events.dlq";

    // 이 서비스가 받을 이벤트. 토큰 회수(열린 연결 끊기)와 탈퇴(대화 정리)만
    public static final List<String> ROUTING_KEYS =
            List.of("user.token.revoked",
                    "user.deleted");
    @Bean
    public TopicExchange snsEventExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    // JSON 메시지 변환. 이게 없으면 자바 직렬화로 주고받는다
    @Bean
    public MessageConverter jsonMessageConverter(JsonMapper jsonMapper) {
        return new JacksonJsonMessageConverter(jsonMapper);
    }

    @Bean
    public Queue chatQueue() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DLX).build();
    }

    @Bean
    public FanoutExchange deadLetterExchange() {
        return new FanoutExchange(DLX);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, FanoutExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange);
    }

    // 라우팅 키마다 sns.events -> chat.events 바인딩 하나씩
    @Bean
    public Declarables chatBinding(Queue chatQueue, TopicExchange snsEventExchange) {
        return new Declarables(
                ROUTING_KEYS.stream()
                        .map(key -> BindingBuilder
                                .bind(chatQueue).to(snsEventExchange)
                                .with(key))
                        .toList());
    }
}
