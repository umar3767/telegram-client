#!/bin/bash
set -e
# shellcheck source=set-env.sh
source "$(pwd)/scripts/set-env.sh"

while [[ ! -f $KEYSTORE_FILE ]]; do
  read -e -r -p "Enter a path to keystore settings file: " KEYSTORE_FILE
done
while [[ ! ($APP_ID =~ ^[a-z.]+$) ]]; do
  read -r -p "Enter package identifier: " APP_ID
done
while [[ ! ($APP_NAME =~ ^.+$) ]]; do
  read -r -p "Enter app name: " APP_NAME
done
while [[ ! ($APP_DOWNLOAD_URL =~ ^https?://.+$) ]]; do
  read -r -p "Enter download url: " APP_DOWNLOAD_URL
done
while [[ ! ($APP_SOURCES_URL =~ ^https?://.+$) ]]; do
  read -r -p "Enter sources url ($(git config --get remote.origin.url): " APP_SOURCES_URL
done


cat <<EOF > local.properties
sdk.dir=$ANDROID_SDK_ROOT
org.gradle.workers.max=$CPU_COUNT
keystore.file=$KEYSTORE_FILE
app.id=$APP_ID
app.name=$APP_NAME
app.download_url=$APP_DOWNLOAD_URL
app.sources_url=$APP_SOURCES_URL
EOF
