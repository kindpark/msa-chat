package com.msa.chat.service;

import com.msa.chat.client.FollowChecker;
import com.msa.chat.client.UsersChecker;
import com.msa.chat.global.common.BusinessException;
import com.msa.chat.global.common.ErrorCode;
import com.msa.chat.global.event.EventMessage;
import com.msa.chat.dto.MessageRequestDto;
import com.msa.chat.entity.Message;
import com.msa.chat.entity.Room;
import com.msa.chat.repository.MessageRepository;
import com.msa.chat.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDAssumptions.given;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SendMessageTest {
    static final Long ME = 1L, OTHER = 2L, ROOM = 10L;

    MessageRepository messages = mock(MessageRepository.class);
    RoomRepository rooms = mock(RoomRepository.class);
    FollowChecker followChecker = mock(FollowChecker.class);
    UsersChecker usersChecker = mock(UsersChecker.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    PlatformTransactionManager tx = mock(PlatformTransactionManager.class);
    SpamLimitService spamLimitService = mock(SpamLimitService.class);
    ChatService service = new ChatService(messages, rooms, spamLimitService, usersChecker, followChecker, events, new TransactionTemplate(tx));

    @BeforeEach
    void setUp() {
        Room room = Room.between(ME, OTHER, Instant.now());
        ReflectionTestUtils.setField(room, "id", ROOM);
        when(rooms.findById(ROOM)).thenReturn(Optional.of(room));
        when(messages.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void 팔로우_확인이_끝난_뒤에_트랜잭션을_열고_메시지와_이벤트를_같이_남긴다() {
        when(followChecker.hasFollow(OTHER, ME)).thenReturn(true);

        assertThat(service.sendMessages(new MessageRequestDto("안녕"), ME, ROOM).content()).isEqualTo("안녕");

        InOrder order = inOrder(followChecker, tx, messages, events);
        order.verify(followChecker).hasFollow(OTHER, ME);
        order.verify(tx).getTransaction(any());
        order.verify(messages).save(any(Message.class));
        order.verify(events).publishEvent(any(EventMessage.class));
        order.verify(tx).commit(any());
    }

    @Test
    void 상대가_나를_팔로우하지_않으면_아무것도_저장하지_않는다() {
        when(followChecker.hasFollow(OTHER, ME)).thenReturn(false);

        assertThatThrownBy(() -> service.sendMessages(new MessageRequestDto("안녕"), ME, ROOM))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CHAT_NOT_ALLOWED);
        verifyNoInteractions(tx, messages, events);
    }

    @Test
    void 도배_에러_테스트(){
        // given
        doThrow(new BusinessException(ErrorCode.TOO_MANY_CHAT))
                .when(spamLimitService)
                .checkAttempts(ME);
        assertThatThrownBy(() -> service.sendMessages(new MessageRequestDto("Hello"), ME, ROOM))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.TOO_MANY_CHAT);

        // followChecker와 저장소가 전혀 호출되지 않았는지 검증
        verifyNoInteractions(followChecker);
        verifyNoInteractions(tx, messages, events);
    }
}
