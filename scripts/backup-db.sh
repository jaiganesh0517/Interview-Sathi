set -euo pipefail

cd "$(dirname "$0")/.."            
BACKUP_DIR="${BACKUP_DIR:-$HOME/backups}"
KEEP_DAYS="${KEEP_DAYS:-7}"

mkdir -p "$BACKUP_DIR"
FILE="$BACKUP_DIR/interview_sathi_$(date +%Y-%m-%d_%H%M).sql.gz"
trap 'rm -f "$FILE.tmp"' EXIT

docker compose exec -T db pg_dump -U postgres --no-owner interview_sathi | gzip > "$FILE.tmp"
mv "$FILE.tmp" "$FILE"

find "$BACKUP_DIR" -name 'interview_sathi_*.sql.gz' -mtime +"$KEEP_DAYS" -delete
echo "$(date -u +%FT%TZ) backup written: $FILE ($(du -h "$FILE" | cut -f1))"
