# Source from the checkout root on Codex Linux.
export JAVA_HOME=/workspace/tools/jdk-25.0.2+10
export ANDROID_HOME=/workspace/tools/android
export GRADLE_USER_HOME=/workspace/tools/gradle
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
if [[ -n ${HTTPS_PROXY:-} ]]; then
  proxy_opts=$(python3 -c 'import os,urllib.parse
p=urllib.parse.urlsplit(os.environ["HTTPS_PROXY"])
print(" ".join(f"-D{s}.proxyHost={p.hostname} -D{s}.proxyPort={p.port or 80}" for s in ("https","http")))')
  export JAVA_OPTS="${JAVA_OPTS:-} $proxy_opts -Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts"
fi
export ANDROID_USER_HOME=/workspace/tools/android-user
export XDG_CONFIG_HOME=/workspace/tools/config
if [[ -x /workspace/tools/rtk-1.4.0/rtk ]]; then
  export PATH="$PATH:/workspace/tools/rtk-1.4.0"
fi
