# ── 多阶段构建：CI 中容器内完成 Maven 打包（无需宿主机预装 JDK）──
# 本地构建走 xfg-sdd-framework-app/Dockerfile（宿主机先 mvn package），
# 本文件供 GitHub Actions / 无本地 JDK 环境使用，从工程根目录构建：
#   docker build -t fuzhengwei/xfg-sdd-framework-app:1.0 -f ./Dockerfile .

# ── 阶段一：Maven 构建（JDK 17，对齐工程 java.version=17）──
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# 全量复制源码（多模块聚合构建，-pl app -am 只打 app 及其依赖模块）
COPY . .
RUN mvn -B clean package -DskipTests -pl xfg-sdd-framework-app -am

# ── 阶段二：运行镜像（JDK 17 JRE）──
FROM eclipse-temurin:17-jre

# 作者
LABEL maintainer="xiaofuge"

# 配置（JAVA_OPTS：JVM 参数；PARAMS：Spring 启动参数，如 --spring.profiles.active=prod）
ENV PARAMS=""

# 时区
ENV TZ=PRC
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 添加应用
COPY --from=builder /build/xfg-sdd-framework-app/target/xfg-sdd-framework-app.jar /xfg-sdd-framework-app.jar

# 默认激活 dev 配置（application.yml），监听 8091；生产部署经 PARAMS 覆盖
EXPOSE 8091
ENTRYPOINT ["sh","-c","java -jar $JAVA_OPTS /xfg-sdd-framework-app.jar $PARAMS"]
