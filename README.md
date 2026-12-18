# 채팅 서비스 (msa-chat)

> **MSA 기반 SNS · 피드 시스템**의 1:1 쪽지 서비스입니다.
> 전체 구조, 설계, 장애 실험, 실행 방법은 중심 저장소 **[msa_post_feed](https://github.com/kindpark/msa_post_feed)** 에 정리되어 있습니다.

## 하는 일

- 1:1 쪽지 보내기와 조회
- 받는 사람이 보낸 사람을 팔로우하고 있어야 보낼 수 있음 (user-service에 HTTP로 확인)
- 이벤트는 Publisher Confirms를 켜고 RabbitMQ로 발행
- JWT는 공개키로 검증만 하고, 토큰 버전(`TV:{userId}`)은 Redis에서 읽기 전용으로 확인 (Redis를 못 읽으면 통과)

## 실행

- 포트: `8083`
- DB: `chat_db`
- 필요한 환경 변수: `DB_PASSWORD`, `RABBITMQ_PASSWORD`, `JWT_PUBLIC_KEY`
- user-service(`8081`)가 먼저 떠 있어야 합니다.

```bash
./gradlew bootRun
./gradlew test
```

## 관련 문서

- [API 명세](https://miniature-maple-90d.notion.site/API-420f13bfc3e8814eb76dc7a60ed0bb94)
