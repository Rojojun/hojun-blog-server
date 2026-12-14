FROM amazoncorretto:21 AS build
WORKDIR /build
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle/ gradle/
COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.gradle java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain --no-daemon --max-workers=2 bootJar

FROM amazoncorretto:21-alpine
WORKDIR /app
ENV BLOG_DB_SCHEMA=blog \
    BLOG_MEDIA_DIRECTORY=/app/static \
    BLOG_PROFILE_FILE=/app/config/profile.json \
    BLOG_SKILLS_FILE=/app/config/skills.json \
    BLOG_CLAP_COOKIE_SECURE=true
COPY --from=build /build/build/libs/*.jar /app/blog.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/blog.jar"]
