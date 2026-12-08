package com.msa.chat.service;

import com.msa.chat.config.RabbitMQConfig;
import com.msa.chat.dto.EventMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;


 // sns.events 에서 chat 이 받는 이벤트 (RabbitMQConfig.ROUTING_KEYS).
@Slf4j
@Component
public class ChatEventListener {

    @RabbitListener(queues = "${rabbitmq.queue.name}")
    public void handleEvent(EventMessage evt) {
        switch (evt.getType()) {
            // TODO: 비번 변경·탈퇴 등으로 토큰이 회수된 사용자. 열려 있는 실시간 연결을 끊는다
            case "user.token.revoked" -> log.info("token revoked userId={}", evt.getActorId());
            // TODO: 탈퇴한 사용자의 대화·메시지를 어떻게 정리할지 정한다
            case "user.deleted" -> log.info("user deleted userId={}", evt.getActorId());
            default -> log.debug("처리하지 않는 이벤트 type={}", evt.getType());
        }
    }
}
