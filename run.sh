#!/bin/bash

# GitHub Client 运行脚本

# 设置项目根目录
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Maven 本地仓库路径
M2_REPO="$HOME/.m2/repository"

# 依赖 JAR 包路径
JGIT_JAR="$M2_REPO/org/eclipse/jgit/org.eclipse.jgit/6.8.0.202311291450-r/org.eclipse.jgit-6.8.0.202311291450-r.jar"
JGIT_SSH_JAR="$M2_REPO/org/eclipse/jgit/org.eclipse.jgit.ssh.jsch/6.8.0.202311291450-r/org.eclipse.jgit.ssh.jsch-6.8.0.202311291450-r.jar"
SLF4J_API_JAR="$M2_REPO/org/slf4j/slf4j-api/2.0.9/slf4j-api-2.0.9.jar"
SLF4J_SIMPLE_JAR="$M2_REPO/org/slf4j/slf4j-simple/2.0.9/slf4j-simple-2.0.9.jar"

# 编译后的类文件目录
CLASSES_DIR="$PROJECT_DIR/target/classes"

# 构建 classpath
CLASSPATH="$CLASSES_DIR:$JGIT_JAR:$JGIT_SSH_JAR:$SLF4J_API_JAR:$SLF4J_SIMPLE_JAR"

# 检查必要的文件是否存在
check_file() {
    if [ ! -f "$1" ]; then
        echo "错误: 找不到文件 $1"
        exit 1
    fi
}

check_file "$JGIT_JAR"
check_file "$JGIT_SSH_JAR"
check_file "$SLF4J_API_JAR"
check_file "$SLF4J_SIMPLE_JAR"

if [ ! -d "$CLASSES_DIR" ]; then
    echo "错误: 找不到编译后的类文件目录 $CLASSES_DIR"
    echo "请先运行: mvn clean compile"
    exit 1
fi

echo "正在启动 GitHub Client..."
echo "Classpath: $CLASSPATH"
echo ""

# 运行主类
java -cp "$CLASSPATH" com.githubclient.Main
