#!/bin/sh
# 把本目录的配置发布到本机 Nacos，会覆盖控制台里改过的值
# 目录名 = Namespace，文件名 = Data ID
set -eu
cd "$(dirname "$0")"
API=http://127.0.0.1:8848/nacos/v3/admin

for file in */*.yaml; do
  namespace=$(dirname "$file")
  data_id=$(basename "$file")
  if ! curl -fsS "$API/core/namespace/list" | grep -q "\"namespace\":\"$namespace\""; then
    curl -fsS -o /dev/null "$API/core/namespace" -d "namespaceId=$namespace" -d "namespaceName=$namespace"
  fi
  curl -fsS "$API/cs/config" \
    -d "namespaceId=$namespace" -d "groupName=DEFAULT_GROUP" -d "dataId=$data_id" -d "type=yaml" \
    --data-urlencode "content@$file" | grep -q '"code":0'
  echo "已发布 $namespace / DEFAULT_GROUP / $data_id"
done
