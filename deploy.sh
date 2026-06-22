#!/bin/bash
# ============================================================
# Smart Mall 服务器端部署脚本（放在 /opt/smart-mall/deploy.sh）
# 用法: ./deploy.sh
# ============================================================

set -e

cd "$(dirname "$0")"

echo ">>> git pull..."
git pull origin main

echo ">>> docker compose up -d..."
docker compose up -d --remove-orphans

echo ">>> 清理旧镜像..."
docker image prune -f

echo ">>> 部署完成 ✓"
docker compose ps
