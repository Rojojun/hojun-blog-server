# 관리자 인증

관리자 로그인을 켜려면 서버에 아래 환경 변수를 설정한다.

| 변수 | 값 |
| --- | --- |
| `BLOG_ADMIN_EMAIL` | 관리자 이메일 |
| `BLOG_ADMIN_PASSWORD_HASH` | 관리자 비밀번호의 BCrypt 해시 |
| `BLOG_AUTH_SIGNING_KEY` | Base64로 인코딩한 무작위 32바이트 이상. 예를 들어 `openssl rand -base64 32`로 생성한다. |

변수를 설정하지 않아도 공개 조회는 동작하며 관리자 로그인은 거부된다.

- `POST /api/v1/auth/login`은 이메일과 비밀번호로 access token과 refresh token을 발급한다.
- `POST /api/v1/auth/refresh`는 refresh token을 사용해 토큰 쌍을 다시 발급한다. 사용한 refresh token은 폐기된다.
- `POST /api/v1/auth/logout`은 Bearer 토큰이 가리키는 세션을 종료한다. 해당 세션의 access token과 refresh token은 이후 사용할 수 없다.
- `/api/v1/admin/posts`의 모든 요청에는 관리자 access token을 Bearer 헤더로 보낸다. `/api/v1/posts`의 공개 조회에는 토큰을 보내지 않아도 된다.

Access token은 일반적으로 1시간, refresh token이 속한 세션은 로그인 시점부터 최대 7일 동안 유효하다. 세션은 단일 서버 프로세스의 메모리에 저장되어 서버 재시작 후에는 다시 로그인해야 한다.

관리자 게시글 생성은 기존 직접 발행 동작을 유지한다. 임시저장 및 자동저장 계약은 별도 작업으로 남아 있다.
