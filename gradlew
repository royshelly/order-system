#!/bin/sh
#
# Gradle startup script for UN*X
#
APP_NAME="Gradle"
APP_BASE_NAME=$(basename "$0")
DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'
CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

die() {
    echo
    echo "$*"
    echo
    exit 1
} >&2

APP_HOME=$(cd "$(dirname "$0")" && pwd -P) || die "Failed to determine app home"

# Resolve JAVA_HOME
if [ -n "$JAVA_HOME" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD=$(which java 2>/dev/null) || die "ERROR: JAVA_HOME is not set and 'java' was not found."
fi

exec "$JAVACMD" \
    -classpath "$CLASSPATH" \
    org.gradle.wrapper.GradleWrapperMain \
    "$@"
