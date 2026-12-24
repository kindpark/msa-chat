package com.msa.chat.global.config;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/**
 * chat 이 sns.events 에서 보내기 전용.
 *  - 큐는 chat 전용. alarm 의 notification.events 를 같이 쓰면 두 서비스가 메시지를 나눠 먹는다 (한 메시지는 한 컨슈머에게만 감)
 */
@Configuration
@RequiredArgsConstructor
public class RabbitMQConfig {
    public static final String EXCHANGE_NAME = "sns.events";

    @Bean
    public TopicExchange snsEventExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    // JSON 메시지 변환. 이게 없으면 자바 직렬화로 주고받는다
    @Bean
    public MessageConverter jsonMessageConverter(JsonMapper jsonMapper) {
        return new JacksonJsonMessageConverter(jsonMapper);
    }
}
