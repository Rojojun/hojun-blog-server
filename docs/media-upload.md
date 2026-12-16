# 이미지 업로드

관리자 access token을 Bearer 헤더에 넣고 `POST /api/v1/admin/uploads/images`로 `multipart/form-data` 요청을 보낸다. 이미지 필드의 이름은 `file`이다.

성공하면 `201 Created`와 `url`, `width`, `height`를 반환한다. `url`은 글의 `coverImageUrl`에 저장하거나 본문 이미지 링크로 사용한다. 업로드한 파일은 주소를 아는 누구나 조회할 수 있다.

JPEG, PNG, GIF를 지원한다. 파일은 최대 10MB이며 한 변은 최대 8192픽셀, 전체는 최대 1600만 픽셀이다.

| 환경 변수 | 기본값 | 용도 |
| --- | --- | --- |
| `BLOG_MEDIA_DIRECTORY` | `./uploads` | 서버가 이미지를 저장하는 디렉터리. 컨테이너 배포에서는 영속 볼륨에 연결한다. |
| `BLOG_MEDIA_PUBLIC_BASE_URL` | `/api/v1/media` | 응답 URL에서 파일 키 앞에 붙는 경로. 프론트와 API 오리진이 다르면 `https://api.example.com/api/v1/media`처럼 절대 URL을 지정한다. |
