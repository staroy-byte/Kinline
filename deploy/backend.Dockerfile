# 多阶段构建：在容器里编译后端，本机无需安装 Java / Maven
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY backend/ .
# 依赖缓存在 BuildKit 缓存里，重新构建不必再下载
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -P prod -DskipTests package -pl ruoyi-admin -am

FROM bellsoft/liberica-openjdk-rocky:17.0.16-cds
RUN mkdir -p /ruoyi/server/logs /ruoyi/server/temp
WORKDIR /ruoyi/server
ENV SERVER_PORT=8080 LANG=C.UTF-8 LC_ALL=C.UTF-8 JAVA_OPTS="-Xms512m -Xmx1g"
EXPOSE 8080
COPY --from=build /src/ruoyi-admin/target/ruoyi-admin.jar ./app.jar
SHELL ["/bin/bash", "-c"]
ENTRYPOINT java -Djava.security.egd=file:/dev/./urandom -Dserver.port=${SERVER_PORT} \
           -XX:+HeapDumpOnOutOfMemoryError -XX:+UseZGC ${JAVA_OPTS} -jar app.jar
