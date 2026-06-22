# ============================================================
# Smart Mall Backend - 多模块 Maven 项目 Dockerfile
# 用法:
#   docker build --build-arg MODULE=admin -t smartmall-admin .
#   docker build --build-arg MODULE=user  -t smartmall-user  .
# ============================================================

# ===== Stage 1: Maven 编译 =====
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# 先复制 pom 文件，利用 Docker 缓存加速
COPY pom.xml .
COPY common/pom.xml common/
COPY model/pom.xml model/
COPY web/pom.xml web/
COPY web/web-admin/pom.xml web/web-admin/
COPY web/web-user/pom.xml web/web-user/
COPY web/web-ai/pom.xml web/web-ai/

# 下载依赖（该层可缓存）
RUN mvn dependency:go-offline -q 2>/dev/null || true

# 复制源码
COPY common/src common/src/
COPY model/src model/src/
COPY web/web-admin/src web/web-admin/src/
COPY web/web-user/src web/web-user/src/
COPY web/web-ai/src web/web-ai/src/

# 编译指定模块（MODULE=admin | user | ai）
ARG MODULE=admin
RUN mvn package -pl web/web-${MODULE} -am -DskipTests -q

# ===== Stage 2: JRE 运行 =====
FROM eclipse-temurin:17-jre-alpine
ARG MODULE=admin
WORKDIR /app

# 复制 jar
COPY --from=build /app/web/web-${MODULE}/target/*.jar app.jar

# 根据模块暴露端口
EXPOSE 8201 8202 8203

ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar /app/app.jar"]
