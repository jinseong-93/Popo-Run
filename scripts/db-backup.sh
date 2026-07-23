#!/usr/bin/env bash
#
# poporun DB 일일 백업 — mysqldump → gzip → S3(비공개 버킷) 업로드
#
# EC2에서 root 크론으로 실행한다 (AWS 자격증명이 담긴 /etc/popo-run.env를
# 읽어야 하므로 root 권한 필요). 설정·복원 절차는 docs/OPS_GUIDE.md 참고.
#
#   설치 위치 : /home/ubuntu/db-backup.sh (chmod +x)
#   크론 등록 : sudo crontab -e →  0 4 * * * /home/ubuntu/db-backup.sh >> /var/log/poporun-db-backup.log 2>&1
#   DB 자격증명: /root/.my.cnf ([client] user=poporun password=...)
#
set -euo pipefail

DB_NAME="poporun"
S3_BUCKET="poporun-db-backup"
S3_REGION="ap-northeast-2"
TIMESTAMP="$(date +%Y%m%d_%H%M)"
DUMP_FILE="/tmp/${DB_NAME}_${TIMESTAMP}.sql.gz"

# AWS 자격증명 로드 (Spring 앱과 동일한 env 파일 재사용 — AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY)
set -a
# shellcheck disable=SC1091
source /etc/popo-run.env
set +a

# 덤프 + 압축. --single-transaction 으로 InnoDB를 잠금 없이 일관 스냅샷.
# DB 접속 정보(user/password)는 /root/.my.cnf 에서 읽어 명령줄에 비밀번호를 노출하지 않는다.
mysqldump --single-transaction --quick --default-character-set=utf8mb4 "${DB_NAME}" | gzip > "${DUMP_FILE}"

# 비공개 백업 버킷에 업로드 (보관 주기는 버킷 라이프사이클 규칙이 처리)
aws s3 cp "${DUMP_FILE}" "s3://${S3_BUCKET}/${DB_NAME}_${TIMESTAMP}.sql.gz" --region "${S3_REGION}"

# 로컬 임시 덤프 삭제 (t2.micro 디스크 절약)
rm -f "${DUMP_FILE}"

echo "$(date '+%Y-%m-%d %H:%M:%S') backup ok -> s3://${S3_BUCKET}/${DB_NAME}_${TIMESTAMP}.sql.gz"
