# Imagen para compilar y probar la app Android de MiAgenda sin Android Studio.
# JDK 25 (el que pide gradle/gradle-daemon-jvm.properties) + Android SDK command-line tools.
#
#   docker build -t miagenda-android docker/android
#   docker run --rm -v "$PWD/MiAgenda:/proyecto" miagenda-android ./gradlew testDebugUnitTest assembleDebug
FROM eclipse-temurin:25-jdk

ARG CMDLINE_TOOLS_VERSION=13114758

ENV ANDROID_HOME=/opt/android-sdk \
    ANDROID_SDK_ROOT=/opt/android-sdk
ENV PATH="${PATH}:${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools"

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl unzip git \
    && rm -rf /var/lib/apt/lists/*

# Android SDK command-line tools (sdkmanager)
RUN mkdir -p "${ANDROID_HOME}/cmdline-tools" \
    && curl -fsSL -o /tmp/tools.zip \
       "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_VERSION}_latest.zip" \
    && unzip -q /tmp/tools.zip -d /tmp \
    && mv /tmp/cmdline-tools "${ANDROID_HOME}/cmdline-tools/latest" \
    && rm /tmp/tools.zip

# Aceptar licencias: así Gradle descarga solo la plataforma y las build-tools
# que pida el proyecto (compileSdk = 37) la primera vez que compila.
RUN yes | sdkmanager --licenses > /dev/null \
    && sdkmanager "platform-tools"

WORKDIR /proyecto
