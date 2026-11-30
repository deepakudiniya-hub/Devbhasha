#!/usr/bin/env bash
# Iterates through all .jks and .keystore files in the project,
# prints their path, alias, and SHA1 fingerprint using keytool,
# and checks for the Play Console upload certificate SHA1 match:
# 98:38:9D:72:26:13:68:52:CD:E1:E8:46:7A:9D:D9:B0:7B:BD:18:42

set -uo pipefail

EXPECTED_SHA1="98:38:9D:72:26:13:68:52:CD:E1:E8:46:7A:9D:D9:B0:7B:BD:18:42"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "Scanning project for .jks and .keystore files..."
echo "Expected SHA1: ${EXPECTED_SHA1}"
echo "------------------------------------------------------------"

mapfile -t KEYSTORE_FILES < <(
  find "${ROOT_DIR}" \
    -path "${ROOT_DIR}/.gradle" -prune -o \
    -path "${ROOT_DIR}/node_modules" -prune -o \
    -path "${ROOT_DIR}/functions/node_modules" -prune -o \
    -type f \( -name "*.jks" -o -name "*.keystore" \) -print | sort
)

if [ "${#KEYSTORE_FILES[@]}" -eq 0 ]; then
  echo "No .jks or .keystore files found in the project."
  exit 1
fi

MATCH_FOUND=0
MATCHED_PATH=""
MATCHED_ALIAS=""

for ks in "${KEYSTORE_FILES[@]}"; do
  rel_path="${ks#${ROOT_DIR}/}"
  # Try configured environment store password(s) first, then default 'android' password (never prints passwords)
  PASSWORDS=()
  [ -n "${STORE_PASSWORD:-}" ] && PASSWORDS+=("${STORE_PASSWORD}")
  [ -n "${DEVBHASHA_KEYSTORE_PASSWORD:-}" ] && PASSWORDS+=("${DEVBHASHA_KEYSTORE_PASSWORD}")
  PASSWORDS+=("android" "")

  KEYTOOL_OUT=""
  for pwd in "${PASSWORDS[@]}"; do
    if out=$(keytool -list -v -keystore "${ks}" -storepass "${pwd}" 2>/dev/null); then
      KEYTOOL_OUT="${out}"
      break
    fi
  done

  if [ -z "${KEYTOOL_OUT}" ]; then
    echo "Path : ${rel_path}"
    echo "Alias: <unable to read - set STORE_PASSWORD or DEVBHASHA_KEYSTORE_PASSWORD>"
    echo "SHA1 : <unavailable>"
    echo "------------------------------------------------------------"
    continue
  fi

  current_alias=""
  while IFS= read -r line; do
    if [[ "${line}" =~ ^[[:space:]]*Alias[[:space:]]name:[[:space:]]*(.+)$ ]]; then
      current_alias="${BASH_REMATCH[1]}"
    elif [[ "${line}" =~ ^[[:space:]]*SHA1:[[:space:]]*([0-9A-Fa-f:]+)$ ]]; then
      sha1="${BASH_REMATCH[1]^^}"
      echo "Path : ${rel_path}"
      echo "Alias: ${current_alias:-<unknown>}"
      echo "SHA1 : ${sha1}"
      if [ "${sha1}" = "${EXPECTED_SHA1}" ]; then
        echo "Match: YES (Matches expected Play Console upload key)"
        MATCH_FOUND=1
        MATCHED_PATH="${rel_path}"
        MATCHED_ALIAS="${current_alias}"
      else
        echo "Match: NO"
      fi
      echo "------------------------------------------------------------"
    fi
  done <<< "${KEYTOOL_OUT}"
done

if [ "${MATCH_FOUND}" -eq 1 ]; then
  echo "SUCCESS: Matching keystore found at '${MATCHED_PATH}' (alias: '${MATCHED_ALIAS}')."
  exit 0
else
  echo "RESULT: No keystore in the project matched SHA1 ${EXPECTED_SHA1}."
  exit 1
fi
