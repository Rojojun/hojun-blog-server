# blog Haskell 포팅 Implementation Plan

> **실행 방식 (표준 writing-plans 템플릿과의 의도적 차이):** 이 계획은 subagent-driven-development나 executing-plans로 자동 실행하지 않는다.
> 사용자가 하스켈을 배우기 위해 도메인 로직/함수 본문을 직접 작성하고, Claude는 개념 설명 + 리뷰 + 빌드/테스트 실행만 담당한다
> (근거: 2026-09-17 브레인스토밍에서 사용자가 명시적으로 요청함, `docs/superpowers/specs/2026-09-17-haskell-rewrite-design.md`의 "작업 진행 방식" 절 참고).
> 이 때문에 각 태스크의 "구현" 스텝은 완성 코드를 제공하지 않고 시그니처/동작 명세/참고할 개념만 제시한다.
> **테스트 코드는 예외적으로 전체 코드를 제공한다** — 테스트는 "무엇을 만들어야 하는가"의 명세이지 구현 자체가 아니기 때문이다.
> 체크박스(`- [ ]`)는 대화 세션에서 진행 상황을 추적하는 용도로만 쓴다.

**Goal:** 기존 Kotlin/Spring Boot 블로그 백엔드(Post CRUD)를 하스켈로 전면 재작성한다. 프레임워크 없이 WAI/Warp 위에 최소 라우팅을 직접 짜고, DB는 PostgreSQL + postgresql-simple(raw SQL)로 접근하며, 커스텀 typeclass/모나드 트랜스포머/Template Haskell 없이 순수 함수 + 패턴 매칭 위주로 작성한다.

**Architecture:** `haskell/` 디렉토리에 독립된 Cabal 프로젝트를 만든다. 의존성은 함수 인자로 명시적으로 전달한다 (Spring의 암묵적 DI 없음). Repository는 "함수를 값으로 담은 레코드"(`PostRepositoryOps`)로 추상화해서, 실제 Postgres 구현과 테스트용 fake를 동일한 방식으로 끼워 넣는다.

**Tech Stack:** GHCup + Cabal, WAI/Warp(프레임워크 없음), postgresql-simple, aeson, Hspec, PostgreSQL 16 (docker-compose).

**Spec:** `docs/superpowers/specs/2026-09-17-haskell-rewrite-design.md`

## Global Constraints

- 커스텀 typeclass 남용 금지, 모나드 트랜스포머 스택 금지, Template Haskell 금지 — 순수 함수 + 패턴 매칭 + 명시적 재귀 위주.
- 의존성은 함수 인자로 명시적 전달 (레코드-of-functions 패턴), 암묵적 DI 없음.
- 웹 프레임워크 없음: WAI/Warp 직접 사용.
- DB: PostgreSQL(기존 MySQL에서 전환), postgresql-simple로 raw SQL 작성.
- 빌드: GHCup + Cabal. 테스트: Hspec.
- 기존 Kotlin 코드(`src/`)는 건드리지 않는다. 새 코드는 전부 `haskell/` 아래.
- 이 저장소는 git 저장소가 아니므로 커밋 스텝은 없다.
- **도메인 로직(함수 본문)은 사용자가 직접 작성한다.** Claude는 스캐폴딩(cabal 파일, 디렉토리, 빈 모듈, schema.sql, docker-compose.yml)만 만든다.
- `OverloadedStrings` 확장을 cabal 파일의 공통 스탄자에서 프로젝트 전역으로 켠다 (Text/ByteString/`Query` 리터럴을 그냥 문자열처럼 쓰기 위함). Template Haskell과 달리 이건 "리터럴 타입 추론 방식"만 바꾸는 아주 흔한 확장이라 "커스텀 매크로 금지" 원칙과 충돌하지 않는다.

## 스펙 대비 소폭 조정 사항

계획을 짜면서 스펙의 내용을 세 가지 지점에서 조정했다:

1. **`Post/Repository.hs` + `Post/RepositoryAdapter.hs`를 한 파일로 합침.** 프로젝트 규모상 실제 DB 백엔드를 여러 개 지원할 계획이 없으므로, `PostRepositoryOps` 타입과 Postgres 구현(`pgRepository`)을 같은 파일에 둔다.
2. **`PostCommand`를 `Post/Api.hs`가 아니라 `Post/Service.hs`에 정의.** Kotlin은 같은 패키지 안에서 `PostApi.kt`에 정의된 `PostCommand`를 `PostService.kt`가 암묵적으로 가져다 쓴다. 하스켈은 모듈 import가 반드시 비순환(acyclic)이어야 하는데, `Api.hs`가 `Service.hs`의 `createPost`를 쓰고 `Service.hs`가 `Api.hs`의 `PostCommand`를 쓰면 순환 참조가 생겨 컴파일이 안 된다. 그래서 `PostCommand`(와 그 `FromJSON` 인스턴스)는 이를 실제로 소비하는 `Service.hs` 쪽에 둔다. `PostResponse`는 반대 방향 의존성이 없어서 Kotlin처럼 `Api.hs`에 그대로 둔다.
3. **`PostApiIntegrationTest`(실서버 기동 + 실제 DB 왕복) 대응을 자동 테스트가 아니라 Task 7의 수동 curl 스모크 테스트로 대체.** Kotlin은 testcontainers로 매 테스트마다 격리된 MySQL을 띄워서 이 테스트를 자동화했다. 하스켈에도 동급 라이브러리(`tmp-postgres` 등)가 있지만, 이 프로젝트 규모와 학습 목적을 고려하면 지금 도입하는 건 과하다고 판단해 범위에서 뺐다. `Blog.Post.RepositorySpec`(Task 3)이 실제 PostgreSQL 왕복은 이미 검증하고, `Blog.Post.ApiSpec`(Task 6)이 HTTP 계약은 fake repository로 이미 검증하므로, 실서버 기동만 수동으로 한 번 확인하면 커버리지 공백은 크지 않다. 나중에 자동화하고 싶어지면 별도 태스크로 추가하면 된다.

## 전체 파일 구조

```
haskell/
  blog-hs.cabal
  app/Main.hs
  src/Blog/Http.hs
  src/Blog/Post/Error.hs
  src/Blog/Post/Types.hs
  src/Blog/Post/Repository.hs
  src/Blog/Post/Service.hs
  src/Blog/Post/Api.hs
  sql/schema.sql
  docker-compose.yml
  test/Spec.hs
  test/Blog/Post/TypesSpec.hs
  test/Blog/Post/RepositorySpec.hs
  test/Blog/Post/ServiceSpec.hs
  test/Blog/HttpSpec.hs
  test/Blog/Post/ApiSpec.hs
```

## 전체 타입 시그니처 한눈에 보기

나중 태스크가 앞 태스크의 이름/타입을 정확히 알아야 하므로 여기 모아둔다 (각 태스크에도 반복해서 적어둠).

```haskell
-- Blog.Post.Error
data PostError = BlankTitle | TitleTooLong Int | BlankContent | ContentTooLong Int | PostNotFound
  deriving (Eq, Show)

-- Blog.Post.Types
newtype PostTitle = PostTitle { postTitleText :: Text } deriving (Eq, Show)
mkPostTitle :: Text -> Either PostError PostTitle
newtype PostContent = PostContent { postContentText :: Text } deriving (Eq, Show)
mkPostContent :: Text -> Either PostError PostContent

data WritingPost = WritingPost { writingTitle :: PostTitle, writingContent :: PostContent }
  deriving (Eq, Show)
data IssuedPost = IssuedPost
  { issuedId :: Int, issuedReadCount :: Int, issuedPost :: WritingPost
  , issuedCreatedAt :: UTCTime, issuedUpdatedAt :: UTCTime
  } deriving (Eq, Show)
data Page a = Page { pageContent :: [a], pageTotalElements :: Int, pageTotalPages :: Int }
  deriving (Eq, Show)

-- Blog.Post.Repository
data PostRepositoryOps = PostRepositoryOps
  { save      :: WritingPost -> IO IssuedPost
  , findPost  :: Int -> IO (Maybe IssuedPost)
  , findPosts :: Int -> Int -> IO (Page IssuedPost)   -- pageNumber(0-based) pageSize
  }
pgRepository :: Connection -> PostRepositoryOps

-- Blog.Post.Service
data PostCommand = PostCommand { commandTitle :: Text, commandContent :: Text } deriving (Eq, Show)
createPost :: PostRepositoryOps -> PostCommand -> IO (Either PostError IssuedPost)
getPost    :: PostRepositoryOps -> Int -> IO (Either PostError IssuedPost)
getPosts   :: PostRepositoryOps -> Int -> Int -> IO (Page IssuedPost)

-- Blog.Http
data PathSegment = Literal Text | Capture
matchPath :: [PathSegment] -> [Text] -> Maybe [Text]
route :: [(StdMethod, [PathSegment], [Text] -> Application)] -> Application

-- Blog.Post.Api
postApiApplication :: PostRepositoryOps -> Application
```

---

### Task 1: 프로젝트 스캐폴딩 + 툴체인 설치

**Files:**
- Create: `haskell/blog-hs.cabal`
- Create: `haskell/app/Main.hs` (임시 stub)
- Create: `haskell/src/Blog/Http.hs`, `haskell/src/Blog/Post/Error.hs`, `haskell/src/Blog/Post/Types.hs`, `haskell/src/Blog/Post/Repository.hs`, `haskell/src/Blog/Post/Service.hs`, `haskell/src/Blog/Post/Api.hs` (전부 빈 stub)
- Create: `haskell/test/Spec.hs` (빈 스펙)
- Create: `haskell/sql/schema.sql`
- Create: `haskell/docker-compose.yml`

**Interfaces:**
- Consumes: 없음 (첫 태스크)
- Produces: `cabal build`/`cabal test`/`cabal run`가 동작하는 빈 프로젝트 골격. 이후 태스크는 이 골격의 각 파일 내용을 채운다.

이 태스크는 전부 스캐폴딩이라 Claude가 만든다.

- [ ] **Step 1: GHCup 설치**

터미널에서 직접 실행 (대화창에 `!` 접두사로 실행):

```bash
curl --proto '=https' --tlsv1.2 -sSf https://get-ghcup.haskell.org | sh
```

설치 스크립트가 GHC/Cabal/HLS 설치 여부를 물어보면 GHC와 Cabal은 설치, HLS(Haskell Language Server)는 편집기에서 쓸 계획이 있으면 설치. 완료 후 새 셸을 열거나 `source ~/.ghcup/env`를 실행한다.

- [ ] **Step 2: 설치 확인**

Run: `ghc --version && cabal --version`
Expected: 둘 다 버전 문자열 출력 (에러 없음)

- [ ] **Step 3: 디렉토리와 cabal 파일 생성**

`haskell/blog-hs.cabal`:

```cabal
cabal-version:      2.4
name:               blog-hs
version:            0.1.0.0
build-type:         Simple

common warnings
    ghc-options: -Wall
    default-extensions: OverloadedStrings

library
    import:           warnings
    hs-source-dirs:   src
    exposed-modules:  Blog.Http
                      Blog.Post.Error
                      Blog.Post.Types
                      Blog.Post.Repository
                      Blog.Post.Service
                      Blog.Post.Api
    build-depends:    base
                    , text
                    , time
                    , bytestring
                    , aeson
                    , wai
                    , warp
                    , http-types
                    , postgresql-simple
    default-language: Haskell2010

executable blog-hs
    import:           warnings
    main-is:          Main.hs
    hs-source-dirs:   app
    build-depends:    base
                    , blog-hs
                    , wai
                    , warp
                    , postgresql-simple
    default-language: Haskell2010

test-suite blog-hs-test
    import:           warnings
    type:             exitcode-stdio-1.0
    main-is:          Spec.hs
    hs-source-dirs:   test
    other-modules:    Blog.Post.TypesSpec
                      Blog.Post.RepositorySpec
                      Blog.Post.ServiceSpec
                      Blog.HttpSpec
                      Blog.Post.ApiSpec
    build-depends:    base
                    , blog-hs
                    , hspec
                    , text
                    , time
                    , aeson
                    , wai
                    , wai-extra
                    , http-types
                    , postgresql-simple
    default-language: Haskell2010
```

- [ ] **Step 4: 빈 stub 모듈 생성**

`haskell/app/Main.hs`:
```haskell
module Main (main) where

main :: IO ()
main = putStrLn "blog-hs scaffold ready"
```

`haskell/src/Blog/Http.hs`, `haskell/src/Blog/Post/Error.hs`, `haskell/src/Blog/Post/Types.hs`, `haskell/src/Blog/Post/Repository.hs`, `haskell/src/Blog/Post/Service.hs`, `haskell/src/Blog/Post/Api.hs` — 각각 아래처럼 모듈 이름만 있고 내용은 없는 stub:

```haskell
module Blog.Http () where
```
```haskell
module Blog.Post.Error () where
```
```haskell
module Blog.Post.Types () where
```
```haskell
module Blog.Post.Repository () where
```
```haskell
module Blog.Post.Service () where
```
```haskell
module Blog.Post.Api () where
```

`haskell/test/Blog/Post/TypesSpec.hs`, `haskell/test/Blog/Post/RepositorySpec.hs`, `haskell/test/Blog/Post/ServiceSpec.hs`, `haskell/test/Blog/HttpSpec.hs`, `haskell/test/Blog/Post/ApiSpec.hs` — 각각:

```haskell
module Blog.Post.TypesSpec (spec) where
import Test.Hspec
spec :: Spec
spec = pure ()
```
(모듈 이름만 파일별로 맞게 바꿔서 5개 파일에 동일한 패턴으로 작성)

`haskell/test/Spec.hs`:
```haskell
module Main (main) where

import Test.Hspec
import qualified Blog.Post.TypesSpec
import qualified Blog.Post.RepositorySpec
import qualified Blog.Post.ServiceSpec
import qualified Blog.HttpSpec
import qualified Blog.Post.ApiSpec

main :: IO ()
main = hspec $ do
  describe "Blog.Post.Types" Blog.Post.TypesSpec.spec
  describe "Blog.Post.Repository" Blog.Post.RepositorySpec.spec
  describe "Blog.Post.Service" Blog.Post.ServiceSpec.spec
  describe "Blog.Http" Blog.HttpSpec.spec
  describe "Blog.Post.Api" Blog.Post.ApiSpec.spec
```

- [ ] **Step 5: PostgreSQL용 docker-compose 작성**

`haskell/docker-compose.yml`:
```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: blog
      POSTGRES_USER: blog
      POSTGRES_PASSWORD: blog
    ports:
      - "5433:5432"
    volumes:
      - postgres-data:/var/lib/postgresql/data

volumes:
  postgres-data:
```

(기존 `docker-compose.yml`의 MySQL은 3307 포트를 쓰므로 5433으로 겹치지 않게 했다.)

- [ ] **Step 6: 스키마 작성**

`haskell/sql/schema.sql`:
```sql
CREATE TABLE IF NOT EXISTS posts (
    id SERIAL PRIMARY KEY,
    read_count INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
```

- [ ] **Step 7: 빌드 확인**

Run: `cd haskell && cabal build`
Expected: 성공 (경고는 있을 수 있으나 에러 없음)

- [ ] **Step 8: 실행 확인**

Run: `cabal run blog-hs`
Expected: `blog-hs scaffold ready` 출력

- [ ] **Step 9: 테스트 골격 확인**

Run: `cabal test`
Expected: 0개 테스트로 성공 (통과)

---

### Task 2: `Blog.Post.Error` + `Blog.Post.Types` (도메인 타입, 스마트 생성자)

**Files:**
- Modify: `haskell/src/Blog/Post/Error.hs`
- Modify: `haskell/src/Blog/Post/Types.hs`
- Modify: `haskell/test/Blog/Post/TypesSpec.hs`
- Modify: `haskell/test/Spec.hs` 불필요 (이미 describe 줄 있음)

**Interfaces:**
- Consumes: 없음
- Produces:
  ```haskell
  data PostError = BlankTitle | TitleTooLong Int | BlankContent | ContentTooLong Int | PostNotFound
    deriving (Eq, Show)

  newtype PostTitle = PostTitle { postTitleText :: Text } deriving (Eq, Show)
  mkPostTitle :: Text -> Either PostError PostTitle
  newtype PostContent = PostContent { postContentText :: Text } deriving (Eq, Show)
  mkPostContent :: Text -> Either PostError PostContent

  data WritingPost = WritingPost { writingTitle :: PostTitle, writingContent :: PostContent }
    deriving (Eq, Show)
  data IssuedPost = IssuedPost
    { issuedId :: Int, issuedReadCount :: Int, issuedPost :: WritingPost
    , issuedCreatedAt :: UTCTime, issuedUpdatedAt :: UTCTime
    } deriving (Eq, Show)
  data Page a = Page { pageContent :: [a], pageTotalElements :: Int, pageTotalPages :: Int }
    deriving (Eq, Show)
  ```
  (이후 모든 태스크가 이 타입들을 가져다 씀)

- [ ] **Step 1: 실패하는 테스트 작성**

`haskell/test/Blog/Post/TypesSpec.hs`:
```haskell
module Blog.Post.TypesSpec (spec) where

import Test.Hspec
import qualified Data.Text as T
import Blog.Post.Error (PostError(..))
import Blog.Post.Types (mkPostTitle, postTitleText, mkPostContent, postContentText)

spec :: Spec
spec = do
  describe "mkPostTitle" $ do
    it "공백이 아니고 100자 이하면 PostTitle을 반환한다" $ do
      case mkPostTitle "제목" of
        Right title -> postTitleText title `shouldBe` "제목"
        Left err -> expectationFailure ("검증을 통과해야 한다: " <> show err)

    it "공백이면 BlankTitle 에러를 반환한다" $
      mkPostTitle " " `shouldBe` Left BlankTitle

    it "100자를 초과하면 TitleTooLong 에러를 반환한다" $
      mkPostTitle (T.replicate 101 "가") `shouldBe` Left (TitleTooLong 100)

  describe "mkPostContent" $ do
    it "공백이 아니고 5000자 이하면 PostContent를 반환한다" $ do
      case mkPostContent "내용" of
        Right content -> postContentText content `shouldBe` "내용"
        Left err -> expectationFailure ("검증을 통과해야 한다: " <> show err)

    it "공백이면 BlankContent 에러를 반환한다" $
      mkPostContent " " `shouldBe` Left BlankContent

    it "5000자를 초과하면 ContentTooLong 에러를 반환한다" $
      mkPostContent (T.replicate 5001 "가") `shouldBe` Left (ContentTooLong 5000)
```

- [ ] **Step 2: 실패 확인**

Run: `cabal test`
Expected: 컴파일 에러 (`mkPostTitle`/`postTitleText`/`mkPostContent`/`postContentText`가 존재하지 않음)

- [ ] **Step 3: `Blog.Post.Error` 직접 작성**

`data PostError`를 위 시그니처대로 정의하고 `deriving (Eq, Show)`를 붙인다. 이 타입은 export list에 `PostError(..)`로 내보내야 한다 (생성자까지 전부 공개). Kotlin의 `sealed interface PostError`와 동일한 대응이다.

- [ ] **Step 4: `Blog.Post.Types` 직접 작성**

`PostTitle`/`PostContent`는 Kotlin의 `@JvmInline value class ... private constructor`와 같은 패턴이다: 실제 생성자(`PostTitle`, `PostContent`)는 export list에서 감추고, `mkPostTitle`/`mkPostContent` 스마트 생성자와 `postTitleText`/`postContentText` 접근자만 밖으로 공개한다.

- `mkPostTitle`: 공백 검사(`Data.Text`의 `strip`/`null`류 함수를 찾아보라), 길이 100자 초과 검사(`Data.Text.length`) 순서로 `Either PostError PostTitle`을 만든다. Kotlin의 `PostTitle`과 검사 순서/에러 종류가 같아야 한다 (공백 먼저, 길이 나중).
- `mkPostContent`: 같은 패턴, 길이 상한만 5000.
- `WritingPost`/`IssuedPost`/`Page`는 순수 데이터 선언이라 시그니처 그대로 옮기면 된다. `UTCTime`은 `Data.Time`에서 가져온다.

Kotlin의 `sealed interface Post { IssuedPost, WritingPost }`처럼 공통 부모 타입은 두지 않는다 — 어디에서도 "Post 전체"에 대해 패턴매칭하지 않으므로 불필요한 추상화다 (YAGNI).

- [ ] **Step 5: 통과 확인**

Run: `cabal test`
Expected: `Blog.Post.Types`의 6개 테스트 모두 통과

---

### Task 3: `Blog.Post.Repository` (PostgreSQL 연동)

**Files:**
- Modify: `haskell/src/Blog/Post/Repository.hs`
- Modify: `haskell/test/Blog/Post/RepositorySpec.hs`

**Interfaces:**
- Consumes: Task 2의 `WritingPost`, `IssuedPost`, `Page`, `PostTitle`/`PostContent`(+ 접근자), `mkPostTitle`/`mkPostContent`
- Produces:
  ```haskell
  data PostRepositoryOps = PostRepositoryOps
    { save      :: WritingPost -> IO IssuedPost
    , findPost  :: Int -> IO (Maybe IssuedPost)
    , findPosts :: Int -> Int -> IO (Page IssuedPost)   -- pageNumber(0-based) pageSize
    }
  pgRepository :: Connection -> PostRepositoryOps
  ```
  (`Connection`은 `Database.PostgreSQL.Simple`의 타입. 이후 Task 7의 `Main.hs`가 `pgRepository`를 호출하고, Task 4의 `Service.hs`는 `PostRepositoryOps`만 알면 된다.)

**사전 준비:** `cd haskell && docker compose up -d` 로 PostgreSQL을 띄우고, 아래로 스키마를 적용한다.

Run: `docker compose exec -T postgres psql -U blog -d blog < sql/schema.sql`

- [ ] **Step 1: 실패하는 테스트 작성**

`haskell/test/Blog/Post/RepositorySpec.hs`:
```haskell
module Blog.Post.RepositorySpec (spec) where

import Test.Hspec
import Data.Either (fromRight)
import qualified Data.Text as T
import Database.PostgreSQL.Simple (Connection, connectPostgreSQL, execute_, close)
import Blog.Post.Types
  ( mkPostTitle, mkPostContent, WritingPost(..)
  , issuedId, issuedReadCount, pageContent, pageTotalElements, pageTotalPages
  )
import Blog.Post.Repository (PostRepositoryOps(..), pgRepository)

testWritingPost :: String -> String -> WritingPost
testWritingPost t c =
  WritingPost
    (fromRight (error "제목 검증 실패") (mkPostTitle (T.pack t)))
    (fromRight (error "내용 검증 실패") (mkPostContent (T.pack c)))

withConn :: (Connection -> IO a) -> IO a
withConn action = do
  conn <- connectPostgreSQL "host=localhost port=5433 dbname=blog user=blog password=blog"
  result <- action conn
  close conn
  pure result

clearTable :: IO ()
clearTable = withConn (\conn -> () <$ execute_ conn "DELETE FROM posts")

spec :: Spec
spec = before_ clearTable $ around withConn $ do
  it "WritingPost를 저장하면 id가 발급되고 PostgreSQL에 그대로 저장된다" $ \conn -> do
    let repo = pgRepository conn
    issued <- save repo (testWritingPost "제목" "내용")
    issuedReadCount issued `shouldBe` 1

  it "저장된 글을 findPost로 조회하면 IssuedPost로 매핑된다" $ \conn -> do
    let repo = pgRepository conn
    issued <- save repo (testWritingPost "제목" "내용")
    found <- findPost repo (issuedId issued)
    fmap issuedId found `shouldBe` Just (issuedId issued)

  it "존재하지 않는 id로 findPost를 조회하면 Nothing을 반환한다" $ \conn -> do
    let repo = pgRepository conn
    found <- findPost repo (-1)
    found `shouldBe` Nothing

  it "findPosts로 조회하면 페이지 정보와 함께 저장된 글 목록을 반환한다" $ \conn -> do
    let repo = pgRepository conn
    mapM_ (\i -> save repo (testWritingPost ("제목" <> show i) ("내용" <> show i))) [1 .. 3 :: Int]
    page <- findPosts repo 0 2
    length (pageContent page) `shouldBe` 2
    pageTotalElements page `shouldBe` 3
    pageTotalPages page `shouldBe` 2
```

`testWritingPost`는 일부러 `String -> String -> WritingPost`로 받아서 안에서 `T.pack`으로 `Text`로 바꾼다 (`"제목" <> show i`처럼 `show`가 만들어내는 `String`과 자연스럽게 이어붙이기 위함). `withConn`의 연결 문자열, `execute_ conn "DELETE FROM posts"`의 SQL 문자열은 `OverloadedStrings`(cabal에서 전역으로 켜둠) 덕분에 각각 `ByteString`/`Query`로 리터럴을 바로 쓸 수 있다.

- [ ] **Step 2: 실패 확인**

Run: `docker compose up -d` (haskell 디렉토리에서) 후 `cabal test`
Expected: 컴파일 에러 (`PostRepositoryOps`/`pgRepository`가 정의되어 있지 않음)

- [ ] **Step 3: `Blog.Post.Repository` 직접 작성**

시그니처는 위 "Produces" 그대로. 구현 힌트:

- `postgresql-simple`의 `query`, `query_`, `execute`, `returning`(또는 `query`로 `RETURNING id, created_at, updated_at` 절 활용) 함수를 찾아보라.
- `WritingPost -> IO IssuedPost`(`save`)는 `INSERT INTO posts (read_count, title, content, created_at, updated_at) VALUES (1, ?, ?, now(), now()) RETURNING id, read_count, created_at, updated_at` 같은 SQL로 발급된 id/시간을 한 번에 받아오는 방법을 생각해보라 (Kotlin의 `PostEntity.issue`가 하던 일과 같다).
- `Int -> IO (Maybe IssuedPost)`(`findPost`)는 `SELECT ... FROM posts WHERE id = ?`.
- `Int -> Int -> IO (Page IssuedPost)`(`findPosts`, pageNumber/pageSize)는 `LIMIT`/`OFFSET`으로 목록을 가져오고, `SELECT count(*) FROM posts`로 전체 개수를 따로 조회해서 `pageTotalElements`/`pageTotalPages`를 계산하라 (`totalPages = ceiling (totalElements / pageSize)`).
- DB row(제목/내용 문자열)를 다시 `PostTitle`/`PostContent`로 만들 때 `mkPostTitle`/`mkPostContent`가 실패할 수 있는데, 이미 DB에 저장된 값이 검증을 통과했던 값이므로 여기서 실패하면 프로그램 버그다 — Kotlin의 `PostEntity.toIssuedPost()`가 `getOrElse { error(...) }`로 처리한 것과 같은 방식(패턴 매칭 실패 시 명시적 에러)으로 처리하라.

- [ ] **Step 4: 통과 확인**

Run: `cabal test`
Expected: `Blog.Post.Repository`의 4개 테스트 모두 통과 (PostgreSQL이 떠 있어야 함)

---

### Task 4: `Blog.Post.Service` (순수 오케스트레이션)

**Files:**
- Modify: `haskell/src/Blog/Post/Service.hs`
- Modify: `haskell/test/Blog/Post/ServiceSpec.hs`

**Interfaces:**
- Consumes: Task 2의 `PostError`, `WritingPost`, `IssuedPost`, `Page`, `mkPostTitle`, `mkPostContent`; Task 3의 `PostRepositoryOps(..)`
- Produces:
  ```haskell
  data PostCommand = PostCommand { commandTitle :: Text, commandContent :: Text } deriving (Eq, Show)
  createPost :: PostRepositoryOps -> PostCommand -> IO (Either PostError IssuedPost)
  getPost    :: PostRepositoryOps -> Int -> IO (Either PostError IssuedPost)
  getPosts   :: PostRepositoryOps -> Int -> Int -> IO (Page IssuedPost)
  ```
  (Task 6의 `Api.hs`가 이 세 함수와 `PostCommand`를 가져다 씀)

- [ ] **Step 1: 실패하는 테스트 작성**

`haskell/test/Blog/Post/ServiceSpec.hs`:
```haskell
module Blog.Post.ServiceSpec (spec) where

import Test.Hspec
import Data.Either (fromRight)
import Data.IORef (newIORef, readIORef, writeIORef)
import qualified Data.Text as T
import Blog.Post.Error (PostError(..))
import Blog.Post.Types
  ( IssuedPost(..), Page(..), WritingPost(..)
  , mkPostTitle, mkPostContent, postTitleText, postContentText
  )
import Blog.Post.Repository (PostRepositoryOps(..))
import Blog.Post.Service (PostCommand(..), createPost, getPost, getPosts)
import Data.Time (getCurrentTime)

testWritingPost :: String -> String -> WritingPost
testWritingPost t c =
  WritingPost
    (fromRight (error "제목 검증 실패") (mkPostTitle (T.pack t)))
    (fromRight (error "내용 검증 실패") (mkPostContent (T.pack c)))

failRepo :: PostRepositoryOps
failRepo = PostRepositoryOps
  { save = \_ -> error "save가 호출되면 안 된다"
  , findPost = \_ -> error "findPost가 호출되면 안 된다"
  , findPosts = \_ _ -> error "findPosts가 호출되면 안 된다"
  }

spec :: Spec
spec = do
  it "제목이 공백이면 BlankTitle 에러를 반환한다" $ do
    result <- createPost failRepo (PostCommand "  " "내용")
    result `shouldBe` Left BlankTitle

  it "본문이 공백이면 BlankContent 에러를 반환한다" $ do
    result <- createPost failRepo (PostCommand "제목" "  ")
    result `shouldBe` Left BlankContent

  it "command를 model로 변환해 post를 생성한다" $ do
    now <- getCurrentTime
    savedRef <- newIORef Nothing
    let issued = IssuedPost 42 1 (testWritingPost "제목" "내용") now now
        repo = failRepo { save = \post -> writeIORef savedRef (Just post) >> pure issued }
    result <- createPost repo (PostCommand "CommandToModel 써보기" "함수를 호출한다.")
    result `shouldBe` Right issued
    saved <- readIORef savedRef
    fmap (postTitleText . writingTitle) saved `shouldBe` Just "CommandToModel 써보기"
    fmap (postContentText . writingContent) saved `shouldBe` Just "함수를 호출한다."

  it "존재하는 id로 조회하면 IssuedPost를 반환한다" $ do
    now <- getCurrentTime
    let issued = IssuedPost 1 3 (testWritingPost "제목" "내용") now now
        repo = failRepo { findPost = \i -> pure (if i == 1 then Just issued else Nothing) }
    result <- getPost repo 1
    result `shouldBe` Right issued

  it "존재하지 않는 id로 조회하면 PostNotFound 에러를 반환한다" $ do
    let repo = failRepo { findPost = \_ -> pure Nothing }
    result <- getPost repo 999
    result `shouldBe` Left PostNotFound

  it "getPosts는 저장소가 반환한 페이지를 그대로 반환한다" $ do
    now <- getCurrentTime
    let issued = IssuedPost 1 0 (testWritingPost "제목" "내용") now now
        page = Page [issued] 1 1
        repo = failRepo { findPosts = \_ _ -> pure page }
    result <- getPosts repo 0 10
    result `shouldBe` page
```

`writingTitle`/`writingContent`는 Task 2에서 `WritingPost`에 이미 정의한 필드 접근자다 (import 목록에 추가했다). "command를 model로 변환해 post를 생성한다" 테스트는 Kotlin의 `savedPosts` 캡처와 같은 역할을 `IORef`로 한다: `save`가 실제로 호출될 때 넘어온 `WritingPost`를 기록해뒀다가, 그게 command의 제목/본문으로 정확히 변환됐는지 검증한다.

- [ ] **Step 2: 실패 확인**

Run: `cabal test`
Expected: 컴파일 에러 (`PostCommand`/`createPost`/`getPost`/`getPosts`가 정의되어 있지 않음)

- [ ] **Step 3: `Blog.Post.Service` 직접 작성**

- `createPost`: `mkPostTitle`/`mkPostContent`로 커맨드를 검증해서 `WritingPost`를 만들고(둘 다 성공해야 함 — `Either`의 `do` 표기법이나 `Applicative`의 조합을 찾아보라), 성공하면 `save`로 저장한다. 실패하면 저장을 호출하지 않아야 한다 (테스트의 `failRepo`가 이를 검증한다).
- `getPost`: `findPost`가 `Nothing`이면 `PostNotFound`, `Just x`면 `Right x`.
- `getPosts`: `findPosts`를 그대로 호출해서 결과를 그대로 반환한다 (변환 없음).
- `instance FromJSON PostCommand`도 이 파일에 같이 정의한다 (`aeson`의 `withObject`, `.:` 연산자를 찾아보라). JSON 필드 이름은 `title`, `content`.

- [ ] **Step 4: 통과 확인**

Run: `cabal test`
Expected: `Blog.Post.Service`의 6개 테스트 모두 통과

---

### Task 5: `Blog.Http` (최소 라우팅 헬퍼)

**Files:**
- Modify: `haskell/src/Blog/Http.hs`
- Modify: `haskell/test/Blog/HttpSpec.hs`

**Interfaces:**
- Consumes: 없음 (WAI/`http-types`만 사용)
- Produces:
  ```haskell
  data PathSegment = Literal Text | Capture
  matchPath :: [PathSegment] -> [Text] -> Maybe [Text]
  route :: [(StdMethod, [PathSegment], [Text] -> Application)] -> Application
  ```
  (`Application`은 `Network.Wai`의 타입, `StdMethod`는 `Network.HTTP.Types`의 타입. Task 6의 `Api.hs`가 `route`로 실제 핸들러들을 배선한다.)

- [ ] **Step 1: 실패하는 테스트 작성**

`haskell/test/Blog/HttpSpec.hs`:
```haskell
module Blog.HttpSpec (spec) where

import Test.Hspec
import Blog.Http (PathSegment(..), matchPath)

spec :: Spec
spec = describe "matchPath" $ do
  it "리터럴만 있고 정확히 일치하면 빈 캡처 목록을 반환한다" $
    matchPath [Literal "posts"] ["posts"] `shouldBe` Just []

  it "캡처가 있으면 해당 값을 반환한다" $
    matchPath [Literal "posts", Capture] ["posts", "42"] `shouldBe` Just ["42"]

  it "세그먼트 개수가 다르면 매칭되지 않는다" $
    matchPath [Literal "posts"] ["posts", "42"] `shouldBe` Nothing

  it "리터럴 값이 다르면 매칭되지 않는다" $
    matchPath [Literal "posts"] ["users"] `shouldBe` Nothing
```

- [ ] **Step 2: 실패 확인**

Run: `cabal test`
Expected: 컴파일 에러 (`Blog.Http`가 아무것도 내보내지 않음)

- [ ] **Step 3: `Blog.Http` 직접 작성**

- `PathSegment`는 `deriving (Eq, Show)`를 붙인다.
- `matchPath`: 두 리스트를 동시에 순회하면서(재귀 또는 `zip` 활용) `Literal` 세그먼트는 정확히 일치해야 하고 `Capture`는 아무 값이나 캡처해서 결과 리스트에 쌓는다. 길이가 다르면 `Nothing`. 명시적 재귀로 짜보라 (패턴 매칭: 빈 리스트 vs `Literal` vs `Capture`, 3가지 케이스 조합).
- `route`: `Network.Wai`의 `Application`이 `Request -> (Response -> IO ResponseReceived) -> IO ResponseReceived` 타입이라는 걸 확인하고, `requestMethod`/`pathInfo`(`Network.Wai`)와 `parseMethod`(`Network.HTTP.Types`)로 요청의 메서드/경로를 뽑아서, 라우트 목록을 순회하며 `matchPath`가 성공하고 메서드가 일치하는 첫 핸들러를 호출한다. 아무것도 안 맞으면 404 `Response`를 만들어 respond한다 (`Network.Wai.responseLBS`를 찾아보라).

- [ ] **Step 4: 통과 확인**

Run: `cabal test`
Expected: `Blog.Http`의 4개 테스트 모두 통과

---

### Task 6: `Blog.Post.Api` (JSON 인코딩 + 핸들러 배선)

**Files:**
- Modify: `haskell/src/Blog/Post/Api.hs`
- Modify: `haskell/test/Blog/Post/ApiSpec.hs`

**Interfaces:**
- Consumes: Task 2의 타입들, Task 3의 `PostRepositoryOps`, Task 4의 `PostCommand`/`createPost`/`getPost`/`getPosts`, Task 5의 `PathSegment`/`route`
- Produces:
  ```haskell
  postApiApplication :: PostRepositoryOps -> Application
  ```
  (Task 7의 `Main.hs`가 이 함수에 `pgRepository conn`을 넘겨서 `Warp.run`으로 띄운다.)

에러 응답 JSON 형식(직접 정한 것 — 기존 Kotlin 테스트는 이 모양을 검증하지 않으므로 자유롭게 설계):
```json
{"error":"BlankTitle"}
{"error":"TitleTooLong","max":100}
{"error":"BlankContent"}
{"error":"ContentTooLong","max":5000}
{"error":"PostNotFound"}
```

- [ ] **Step 1: 실패하는 테스트 작성**

`haskell/test/Blog/Post/ApiSpec.hs`:
```haskell
module Blog.Post.ApiSpec (spec) where

import Test.Hspec
import Test.Hspec.Wai
import Data.Aeson (object, (.=), encode)
import Data.Either (fromRight)
import qualified Data.Text as T
import Blog.Post.Repository (PostRepositoryOps(..))
import Blog.Post.Types (IssuedPost(..), Page(..), WritingPost(..), mkPostTitle, mkPostContent)
import Blog.Post.Api (postApiApplication)
import Data.Time (getCurrentTime)

testWritingPost :: String -> String -> WritingPost
testWritingPost t c =
  WritingPost
    (fromRight (error "제목 검증 실패") (mkPostTitle (T.pack t)))
    (fromRight (error "내용 검증 실패") (mkPostContent (T.pack c)))

spec :: Spec
spec = do
  now <- runIO getCurrentTime
  let issued = IssuedPost 1 1 (testWritingPost "제목" "내용") now now
      okRepo = PostRepositoryOps
        { save = \_ -> pure issued
        , findPost = \i -> pure (if i == 1 then Just issued else Nothing)
        , findPosts = \_ _ -> pure (Page [issued] 1 1)
        }

  with (pure (postApiApplication okRepo)) $ do
    describe "POST /posts" $ do
      it "유효한 커맨드면 201을 반환한다" $
        request "POST" "/posts" [("Content-Type", "application/json")]
          (encode (object ["title" .= ("제목" :: T.Text), "content" .= ("내용" :: T.Text)]))
          `shouldRespondWith` 201

      it "제목이 공백이면 400을 반환한다" $
        request "POST" "/posts" [("Content-Type", "application/json")]
          (encode (object ["title" .= (" " :: T.Text), "content" .= ("내용" :: T.Text)]))
          `shouldRespondWith` 400

    describe "GET /posts/:id" $ do
      it "존재하는 id면 200을 반환한다" $
        get "/posts/1" `shouldRespondWith` 200

      it "존재하지 않는 id면 404를 반환한다" $
        get "/posts/999" `shouldRespondWith` 404

    describe "GET /posts" $
      it "글 목록을 조회하면 200을 반환한다" $
        get "/posts" `shouldRespondWith` 200
```

`with`/`request`/`get`/`shouldRespondWith`는 전부 `hspec-wai` 패키지가 제공한다 (`Application`에 직접 가짜 HTTP 요청을 보내는 테스트 유틸리티 — 라우팅/프레임워크가 아니라 테스트 전용 헬퍼라 "프레임워크 없음" 원칙과 무관하다). 아직 cabal 의존성에 없으니 다음 스텝에서 추가한다.

- [ ] **Step 2: cabal 파일에 `hspec-wai` 추가**

`blog-hs.cabal`의 `test-suite blog-hs-test` 의존성 목록에 `hspec-wai`를 추가하고 `cabal build`로 확인.

- [ ] **Step 3: 실패 확인**

Run: `cabal test`
Expected: 컴파일 에러 (`postApiApplication`이 정의되어 있지 않음)

- [ ] **Step 4: `Blog.Post.Api` 직접 작성**

- `PostResponse` 레코드를 Kotlin의 `PostResponse`와 같은 필드로 정의하고 `instance ToJSON PostResponse`를 작성한다 (필드 이름: `id`, `readCount`, `createdAt`, `updatedAt`, `title`, `content`).
- `IssuedPost -> PostResponse` 변환 함수를 하나 만든다 (Kotlin의 `ModelToResponse` 람다와 같은 역할 — 커스텀 typeclass 없이 그냥 함수로).
- `postApiApplication`: `Blog.Http.route`를 이용해 세 라우트를 배선한다.
  - `POST /posts`: 요청 바디를 `Data.Aeson`의 `decode`로 `PostCommand`로 파싱 → `createPost` 호출 → `Right`면 201 + 위치/바디, `Left`면 400 + 에러 JSON.
  - `GET /posts/:id`: path capture는 `matchPath`가 돌려주는 `[Text]`의 원소 하나다. `Int`로 파싱하려면 먼저 `Data.Text`의 `unpack`으로 `String`으로 바꾼 뒤 `Text.Read.readMaybe`를 쓰거나, `Data.Text.Read.decimal`을 바로 써도 된다. 파싱 실패/`PostNotFound`는 둘 다 404로 처리 → `Right`면 200.
  - `GET /posts`: 쿼리스트링에서 `page`/`size`를 읽는다 (`Network.Wai.queryString`은 `[(ByteString, Maybe ByteString)]`을 돌려주므로, 값을 `Data.ByteString.Char8.unpack`으로 `String`으로 바꾼 뒤 파싱하라). 없거나 파싱 실패하면 기본값 `page=0`, `size=20`. `getPosts` 호출 → 200 + `Page PostResponse`.
- 에러를 JSON으로 바꾸는 `errorBody :: PostError -> Data.Aeson.Value` 함수를 만들어서 위 명세의 JSON 형식대로 인코딩한다.

- [ ] **Step 5: 통과 확인**

Run: `cabal test`
Expected: `Blog.Post.Api`의 모든 테스트 통과

---

### Task 7: `Main.hs` (서버 기동 + 수동 스모크 테스트)

**Files:**
- Modify: `haskell/app/Main.hs`

**Interfaces:**
- Consumes: Task 3의 `pgRepository`, Task 6의 `postApiApplication`
- Produces: 실행 가능한 서버 (`cabal run blog-hs`)

이 태스크는 자동 테스트 대신 수동 확인으로 마무리한다 (Kotlin의 `PostApiIntegrationTest`가 testcontainers로 하던 전체 기동 확인을, 여기서는 실제로 떠 있는 로컬 서버에 curl로 대체 — 이 프로젝트 규모에서 Haskell testcontainers 동급 라이브러리까지 도입하는 건 과하다고 판단).

- [ ] **Step 1: `Main.hs` 직접 작성**

- `connectPostgreSQL`(`Database.PostgreSQL.Simple`)로 커넥션을 만든다 (연결 문자열은 Task 3 테스트와 같은 `"host=localhost port=5433 dbname=blog user=blog password=blog"`).
- `pgRepository conn`으로 `PostRepositoryOps`를 만든다.
- `Network.Wai.Handler.Warp`의 `run 8080 (postApiApplication repo)`로 서버를 띄운다. 시작 시 포트 번호를 `putStrLn`으로 출력하면 확인하기 편하다.

- [ ] **Step 2: 빌드 확인**

Run: `cabal build`
Expected: 성공

- [ ] **Step 3: DB 준비 확인**

Run: `docker compose up -d` (haskell 디렉토리에서, 이미 떠 있지 않다면)

- [ ] **Step 4: 서버 기동**

Run: `cabal run blog-hs` (백그라운드 또는 별도 터미널)
Expected: 포트 8080에서 대기 중이라는 메시지

- [ ] **Step 5: 수동 스모크 테스트 — 생성**

```bash
curl -i -X POST localhost:8080/posts \
  -H 'Content-Type: application/json' \
  -d '{"title":"제목","content":"내용"}'
```
Expected: `201 Created`, 바디에 `id`, `readCount: 1`, `title: "제목"`, `content: "내용"` 포함

- [ ] **Step 6: 수동 스모크 테스트 — 단건 조회**

```bash
curl -i localhost:8080/posts/1
```
Expected: `200 OK` (Step 5에서 만든 id로), 존재하지 않는 id(`localhost:8080/posts/999`)는 `404 Not Found`

- [ ] **Step 7: 수동 스모크 테스트 — 목록 조회**

```bash
curl -i "localhost:8080/posts?page=0&size=10"
```
Expected: `200 OK`, `content` 배열에 지금까지 만든 글들이 포함

- [ ] **Step 8: 검증 실패 케이스 확인**

```bash
curl -i -X POST localhost:8080/posts \
  -H 'Content-Type: application/json' \
  -d '{"title":"","content":"내용"}'
```
Expected: `400 Bad Request`, `{"error":"BlankTitle"}`

---

## 완료 후

7개 태스크가 모두 끝나면 Kotlin 버전의 REST API 계약(엔드포인트, 요청/응답 형태)과 도메인 검증 규칙을 그대로 가진 하스켈 버전이 완성된다. Kotlin 코드(`src/`)는 참고용으로 그대로 남아있다.
