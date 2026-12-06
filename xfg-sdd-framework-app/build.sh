
#!/bin/bash
# ── xfg-sdd-framework-app 镜像本地构建脚本（参考 group-buy-market-app）──
# 用法：cd xfg-sdd-framework-app && ./build.sh [tag]
# 注意：需 JDK 17（export JAVA_HOME=...ms-17.../Contents/Home）
set -e

cd "$(dirname "$0")"

IMAGE_NAME="fuzhengwei/xfg-sdd-framework-app"
TAG="${1:-1.0-SNAPSHOT}"

# 1. 构建可执行 jar（根目录聚合构建，app 模块依赖全量模块）
mvn clean package -DskipTests

# 2. 普通镜像构建，随系统版本构建 amd/arm
docker build -t ${IMAGE_NAME}:${TAG} -f ./Dockerfile .

# 3. 兼容 amd、arm 构建镜像（推送远端时使用，取消注释）
# docker buildx build --load --platform linux/amd64,linux/arm64 -t ${IMAGE_NAME}:${TAG} -f ./Dockerfile . --push

echo ""
echo "✅ 镜像构建完成：${IMAGE_NAME}:${TAG}"
echo "🚀 运行：docker run -d -p 8091:8091 -e PARAMS='--spring.profiles.active=dev' ${IMAGE_NAME}:${TAG}"
