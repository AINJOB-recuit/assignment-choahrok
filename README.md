# 전자결재 상태 변경 API

## 동시성 처리
- 방법: 클라이언트가 조회한 version 을 함께 보내고, `UPDATE approval_document … WHERE id = ? AND version = ?` 의 반영 행 수가 0이면 409 로 거절 (version 조건부 UPDATE 기반 낙관적 락)
- 트랜잭션 범위: `ApprovalService.changeStatus` 하나에서 문서 조회 → 전이·권한 검증 → 조건부 UPDATE → 결재선 결과 기록 → 이력 INSERT 까지 처리, 중간 실패 시 전체 롤백
- 동시에 같은 version 으로 들어온 요청은 먼저 커밋한 하나만 반영되고 나머지는 0건 갱신으로 409

## 잘못된 전이를 409 로 응답한 이유
- 요청 형식은 올바르지만 문서의 현재 상태와 충돌하는 요청이므로 409 Conflict 사용
- 동시 요청에서 밀린 경우도 같은 409 로 응답하고 `code` 로 구분 (`INVALID_TRANSITION`, `VERSION_CONFLICT`)

## API
`PATCH /approvals/{id}/status`

```json
{ "action": "APPROVE", "actorId": 2, "version": 0, "comment": "확인" }
```
- action: `APPROVE` 승인, `REJECT` 반려, `HOLD` 보류, `RESUME` 보류해제, `WITHDRAW` 회수
- 200 다음 상태·단계·version / 400 요청 오류 / 403 처리자 아님 / 404 문서 없음 / 409 전이 불가·version 충돌

## 실행
```bash
docker compose up -d   # PostgreSQL (localhost:5434)
./gradlew bootRun
./gradlew test         # Testcontainers 사용, Docker 필요
```
- 기술 스택: Java 17, Spring Boot 4.2, Spring Data JPA (쿼리는 모두 native query), PostgreSQL 16
- 동시성 테스트: `ApprovalConcurrencyTest` (승인·회수 동시 요청 시 하나만 성공)
