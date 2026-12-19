#!/usr/bin/env bash
# emai-online 启动脚本（随部署 zip 一起发布）
#
# 用法：
#   ./start.sh                                  # 前台启动
#   JAVA_OPTS="-Xmx1g" ./start.sh               # 通过环境变量覆盖 JVM 参数
#   ./start.sh --spring.profiles.active=prod    # 透传 Spring Boot 参数
#   nohup ./start.sh > console.log 2>&1 &      # 后台运行；应用日志由 Log4j2 写入 ./log
#
# 说明：本脚本假定与 emai-online.jar 位于同一目录。

set -e

APP_NAME="emai-online"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAR_FILE="${SCRIPT_DIR}/${APP_NAME}.jar"

if [ ! -f "${JAR_FILE}" ]; then
    echo "[ERROR] 未找到 ${JAR_FILE}，请确认 start.sh 与 ${APP_NAME}.jar 位于同一目录。" >&2
    exit 1
fi

# 默认 JVM 参数，可通过环境变量 JAVA_OPTS 覆盖
JAVA_OPTS="${JAVA_OPTS:--Xms256m -Xmx512m}"

echo "[INFO] 启动 ${APP_NAME}: java ${JAVA_OPTS} -jar ${JAR_FILE} $*"
# 使用 exec 使 java 成为主进程，便于 systemd / 容器接收停止信号
exec java ${JAVA_OPTS} -jar "${JAR_FILE}" "$@"
