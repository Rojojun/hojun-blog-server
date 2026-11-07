# blog: Kotlin -> Haskell 전면 재작성 설계

- 날짜: 2026-09-17
- 상태: 사용자 검토 대기

## 목표

기존 Kotlin/Spring Boot 블로그 백엔드(`src/main/kotlin/com/rojojun/blog/`)를 하스켈로 전면 재작성한다.
목적은 완성된 하스켈 백엔드 자체보다, **사용자가 실제로 알고 있는 코드베이스를 하스켈/순수 함수형 스타일로 직접 포팅하며 배우는 것**이다.
따라서 이 문서는 "무엇을 만드는가"뿐 아니라 "누가 어떤 코드를 작성하는가"도 함께 규정한다.

## 범위

- 전체 애플리케이션: HTTP API, 도메인 로직/검증, DB 영속성, 스키마까지 포함.
- 기존 Kotlin 코드(`src/`, `build.gradle.kts` 등)는 **건드리지 않고 그대로 유지**한다. 새 하스켈 프로젝트는 저장소 루트의 별도 디렉토리 `haskell/`에 만든다.
- DB 엔진은 MySQL -> PostgreSQL로 전환한다 (하스켈 생태계에서 postgresql-simple이 mysql 계열 라이브러리보다 성숙함).

## 코드 스타일

- "LISP 계열의 순수한 함수형": 커스텀 typeclass 남용, 모나드 트랜스포머 스택, Template Haskell을 피하고, 단순한 순수 함수 + 패턴 매칭 + 명시적 재귀 + 명시적 데이터 흐름 위주로 작성한다.
- 의존성은 Spring의 `@Autowired` 같은 암묵적 주입 대신, 함수 인자로 명시적으로 전달한다. 지금 Kotlin `PostService`가 이미 `(PostRepository) -> (Post.WritingPost) -> Post.IssuedPost` 형태의 고차함수로 이 스타일을 일부 쓰고 있으므로, 이를 하스켈 전체로 확장한다.
- Repository 등 "교체 가능해야 하는 것"은 커스텀 typeclass 대신, 함수를 값으로 넘기는 방식(레코드-of-functions 또는 파라미터로 함수 전달)으로 추상화한다. 테스트에서는 실제 DB 함수 대신 in-memory 함수를 그대로 끼워 넣는다.

## 기술 스택

| 항목 | 선택 |
|---|---|
| 웹 레이어 | 프레임워크 없이 WAI/Warp 직접 사용 |
| DB 드라이버 | postgresql-simple (raw SQL) |
| DB 엔진 | PostgreSQL (기존 MySQL에서 전환) |
| 빌드 툴 | GHCup + Cabal |
| 테스트 | Hspec |

로컬 환경에는 2026-09-17 기준 GHC/Cabal/Stack이 전혀 설치되어 있지 않다. GHCup 설치가 선행 작업이다.

## 프로젝트 구조

```
haskell/
  blog-hs.cabal
  app/Main.hs                  -- 진입점: DB 커넥션 생성, Warp 서버 기동, 라우팅 연결
  src/Blog/Http.hs              -- 최소 라우팅 헬퍼 (method+path 매칭, 프레임워크 대체)
  src/Blog/Post/Types.hs        -- Post(IssuedPost/WritingPost), PostTitle, PostContent 스마트 생성자
  src/Blog/Post/Error.hs        -- PostError
  src/Blog/Post/Repository.hs   -- postgresql-simple 기반 raw SQL 함수 (save/findPost/findPosts)
  src/Blog/Post/Service.hs      -- 순수 오케스트레이션 함수 (PostCommand -> Either PostError IssuedPost)
  src/Blog/Post/Api.hs          -- JSON 인코딩/디코딩 + HTTP 핸들러
  sql/schema.sql                -- PostgreSQL로 옮긴 posts 테이블 스키마
  test/
    Blog/Post/TypesSpec.hs      -- PostTitleTest/PostContentTest 대응
    Blog/Post/ServiceSpec.hs    -- PostServiceTest 대응 (fake in-memory repository)
    Blog/Post/ApiSpec.hs        -- PostApiTest 대응
docker-compose.yml               -- 기존 docker-compose.yml의 postgres 버전 (haskell/ 하위, 별도 포트)
```

## 데이터 흐름 / 컴포넌트

Kotlin 버전과 개념적으로 동일한 파이프라인:

1. HTTP 요청 수신 (`Http.hs`가 method+path 매칭 후 핸들러로 위임)
2. 요청 바디 JSON 디코드 -> `PostCommand { title :: Text, content :: Text }`
3. 스마트 생성자로 검증: `PostTitle :: Text -> Either PostError PostTitle`, `PostContent :: Text -> Either PostError PostContent`
4. 검증 통과 시 `Post.WritingPost`
5. Repository 함수로 저장 -> `Post.IssuedPost`
6. `IssuedPost` -> JSON 인코드 -> HTTP 응답

`Main.hs`에서 만든 DB 커넥션(혹은 커넥션 풀)을 핸들러 체인에 함수 인자로 명시적으로 흘려보낸다.

## 에러 처리

`PostError`를 그대로 포팅:

```haskell
data PostError
  = BlankTitle
  | TitleTooLong Int
  | BlankContent
  | ContentTooLong Int
  | PostNotFound
```

HTTP 매핑:
- 검증 에러(`BlankTitle`/`TitleTooLong`/`BlankContent`/`ContentTooLong`) -> 400 + 에러 JSON
- `PostNotFound` -> 404
- 요청 바디 JSON 디코드 실패 -> 400

## 테스트 전략

기존 Kotlin 테스트와 1:1 대응하는 Hspec 스펙:

| 기존 Kotlin | 대응 Haskell |
|---|---|
| `PostTitleTest`, `PostContentTest` | `Blog.Post.TypesSpec` |
| `PostServiceTest` (+ `FakePostRepository`) | `Blog.Post.ServiceSpec` (in-memory 함수로 fake) |
| `PostApiTest` | `Blog.Post.ApiSpec` |
| `PostApiIntegrationTest`, `PostRepositoryAdapterTest` | 실제 PostgreSQL(로컬 docker-compose) 대상 통합 스펙 |

## 작업 진행 방식 (중요)

이 프로젝트는 **사용자가 하스켈을 배우기 위해 직접 코드를 작성**하는 것이 목적이다. 향후 이 저장소에서 하스켈 작업을 도울 때는 다음 경계를 지킨다:

- **Claude가 만드는 것**: `.cabal` 파일, 디렉토리 구조, 타입 시그니처만 있는 빈 모듈 스텁, `sql/schema.sql`, `docker-compose.yml` 같은 보일러플레이트.
- **사용자가 직접 작성하는 것**: 위 "프로젝트 구조"에 나열된 각 모듈의 실제 함수 본문(로직).
- Claude는 완성된 모듈/함수를 대신 작성해주지 않는다. 개념을 설명하고, 필요하면 (해당 로직과 무관한) 최소 예제로 문법만 보여주고, 사용자가 작성한 코드를 리뷰한다.

포팅 순서 (의존성 낮은 것부터):

1. `Post/Types.hs` (스마트 생성자)
2. `Post/Error.hs`
3. `Post/Repository.hs`
4. `Post/Service.hs`
5. `Post/Api.hs` / `Http.hs`
6. `Main.hs` (배선)

GHCup 설치는 Claude가 명령어를 안내하고, 사용자가 `!` 접두사로 직접 실행한다 (시스템 전역 툴체인 설치이므로).

## 이 저장소는 git 저장소가 아님

`/Users/deepnoid/Desktop/dev/me/blog`는 현재 git 저장소가 아니므로, 이 스펙 문서는 커밋하지 않고 파일로만 저장한다.
