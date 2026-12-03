#!/bin/sh

#
# Copyright 2015 the original author or authors.
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#

##############################################################################
##
##  Gradle start script for UN*X
##
##############################################################################

# Attempt to set APP_BASE_NAME
# Standard name for all systems
APP_BASE_NAME=`basename "$0"`

# Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM flags to this script.
DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'

WARN_JAVA_HOME=

# Use the maximum available, or set manually to a specific version
# for deterministic builds
# JAVA_HOME=

# Any additional JAVA options
# JAVA_OPTS=

# Any additional Gradle options
# GRADLE_OPTS=

# Maximum heap size
# MAX_HEAP=

# Minimum stack size
# MIN_STACK=

CLASS="org.gradle.wrapper.GradleWrapperMain"

# Collect all arguments
APP_ARGS=""
for ARG in "$@"
do
    APP_ARGS="$APP_ARGS \"$ARG\""
done

# Collect arguments for the java command
JAVA_EXEC_ARGS=""

# Determine the Java command to use to start the JVM.
if [ -n "$JAVA_HOME" ] ; then
    if [ -x "$JAVA_HOME/bin/java" ] ; then
        JAVA_EXE="$JAVA_HOME/bin/java"
    else
        echo "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME"
        echo "Please set the JAVA_HOME variable in your environment to match the"
        echo "location of your Java installation."
        exit 1
    fi
else
    JAVA_EXE="java"
    which java > /dev/null 2>&1 || {
        echo "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH."
        echo "Please set the JAVA_HOME variable in your environment to match the"
        echo "location of your Java installation."
        exit 1
    }
fi

# Increase the maximum file descriptors that can be opened by this process.
MAX_FD_LIMIT=`ulimit -H -n`
if [ $? -eq 0 ] ; then
    if [ "$MAX_FD" = "maximum" -o "$MAX_FD" = "max" ] ; then
        MAX_FD="$MAX_FD_LIMIT"
    fi
    ulimit -n $MAX_FD > /dev/null 2>&1
    if [ $? -ne 0 ] ; then
        echo "WARN: Failed to set ulimit to $MAX_FD. Continuing with current value."
    fi
fi

# For Darwin, add options to specify how the application appears in the dock
case "`uname`" in
  Darwin* )
    if [ -n "$JAVA_OPTS" ] ; then
        JAVA_OPTS="$JAVA_OPTS -Xdock:name=$APP_BASE_NAME"
    else
        JAVA_OPTS="-Xdock:name=$APP_BASE_NAME"
    fi
    ;;
esac

# For Linux, check if we need to explicitly set java.awt.headless to true
case "`uname`" in
  Linux* )
    JAVA_OPTS="$JAVA_OPTS -Djava.awt.headless=true"
    ;;
esac

# For cygwin, modify paths before launching
if [ "$CYGWIN" = "true" -o "$MSYS" = "true" ] ; then
    if [ -n "$JAVA_HOME" ] ; then
        JAVA_HOME=`cygpath --mixed "$JAVA_HOME"`
    fi
    CLASSPATH=`cygpath --mixed --path "$CLASSPATH"`
fi

# Determine the directory relative path
# where this script is located
#
APP_HOME=`dirname "$0"`
APP_HOME=`cd "$APP_HOME" > /dev/null && pwd`

CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

# Run the wrapper directly
# Split the arguments so they are properly received by the program
eval exec '"$JAVA_EXE"' $DEFAULT_JVM_OPTS $JAVA_OPTS '"-Dorg.gradle.appname=$APP_BASE_NAME"' -classpath '"$CLASSPATH"' $CLASS $APP_ARGS
