# 블로그 서버 작업 기록 · 2026

| 시점 | 작업 | 상태 |
| --- | --- | --- |
| 2026-09-17 | [Haskell 전환 설계](superpowers/specs/2026-09-17-haskell-rewrite-design.md)와 [구현 계획](superpowers/plans/2026-09-17-haskell-rewrite.md)을 작성했다. | 검토 문서. 보관한 서버는 Kotlin이다. |
| 2026-12-03~05 | [Postman API 컬렉션](medium-personal-blog.postman_collection.json)을 기준으로 빈 초안, 자동 저장, 발행, 링크 공개 흐름을 검토했다. `DraftPost`와 `PublishedPost`로 상태를 나누고 링크 공개는 발행 글의 공개 범위로 표현했다. | API 명세 및 도메인 설계. |
| 2026-12 | DB 행과 도메인을 분리하고 양방향 Mapper, Repository Adapter, Arrow `Either`의 실패 경계를 검토했다. | 실험 중인 코드와 기존 API·서비스가 함께 남아 있는 작업 스냅샷이다. 최신 빌드와 실행은 확인하지 않았다. |

원본 서버 폴더에 Git 메타데이터가 없어 최초 커밋은 가져온 시점의 스냅샷이다. 위 날짜는 확인한 문서와 작업 기록의 시점이다.
