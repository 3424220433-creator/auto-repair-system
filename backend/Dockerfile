# 后端镜像：Maven 构建 + JRE 17 运行
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

RUN mkdir -p /root/.m2 && printf '%s\n' \
    '<settings><mirrors><mirror>' \
    '<id>aliyun</id><mirrorOf>central</mirrorOf>' \
    '<url>https://maven.aliyun.com/repository/public</url>' \
    '</mirror></mirrors></settings>' > /root/.m2/settings.xml

COPY pom.xml .
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"

RUN groupadd --system app && useradd --system --gid app app \
    && mkdir -p /app/data \
    && chown -R app:app /app

COPY --from=build /build/target/*.jar /app/app.jar

USER app
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
