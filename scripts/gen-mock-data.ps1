# scripts/mock-data.sql 생성기
#
# 갈맷길 코스의 실제 트랙 좌표(GET /courses)를 잘라 러닝 기록 mock 데이터를 만든다.
# 좌표가 진짜라 프론트 상세 화면의 지도가 실제 갈맷길 위에 그려진다.
#
# 사용법:  powershell -File scripts/gen-mock-data.ps1
# 결과물:  scripts/mock-data.sql  (실행 방법은 그 파일 상단 주석 참고)

$ErrorActionPreference = "Stop"

$API = "https://popo-run.ddns.net/courses"
$OUT = Join-Path $PSScriptRoot "mock-data.sql"
$POINTS_PER_RUN = 40   # 기록 1건당 저장할 좌표 수 (실제 앱은 수백~수천 점이지만 mock은 지도가 그려질 정도면 충분)

# 기록 명세 — sectionId, 트랙에서 사용할 구간(시작%, 끝%), 페이스(초/km), 며칠 전
# sectionId가 빈 문자열이면 자유 러닝(코스 무관)으로 section_id = NULL
$SPECS = @(
  @{ s = "8-2"; from = 0.00; to = 1.00; pace = 350; days =  2 },
  @{ s = "1-1"; from = 0.00; to = 1.00; pace = 370; days =  5 },
  @{ s = "2-2"; from = 0.00; to = 0.50; pace = 390; days =  9 },
  @{ s = "";    from = 0.20; to = 0.55; pace = 360; days = 12; src = "2-1" },
  @{ s = "3-1"; from = 0.00; to = 1.00; pace = 380; days = 16 },
  @{ s = "6-1"; from = 0.00; to = 1.00; pace = 340; days = 20 },
  @{ s = "4-2"; from = 0.00; to = 0.60; pace = 405; days = 25 },
  @{ s = "5-1"; from = 0.00; to = 1.00; pace = 375; days = 31 },
  @{ s = "7-2"; from = 0.50; to = 1.00; pace = 420; days = 38 },
  @{ s = "1-1"; from = 0.00; to = 0.40; pace = 365; days = 45 },
  @{ s = "8-2"; from = 0.00; to = 1.00; pace = 335; days = 52 },
  @{ s = "2-2"; from = 0.00; to = 1.00; pace = 385; days = 58 }
)

$FAVORITES = @("1-1", "2-2", "5-1", "8-2")

# ── 좌표 두 점 사이 거리(m) ────────────────────────────────
function Get-Distance($lat1, $lng1, $lat2, $lng2) {
  $R = 6371000.0
  $p1 = $lat1 * [Math]::PI / 180
  $p2 = $lat2 * [Math]::PI / 180
  $dp = ($lat2 - $lat1) * [Math]::PI / 180
  $dl = ($lng2 - $lng1) * [Math]::PI / 180
  $a = [Math]::Sin($dp / 2) * [Math]::Sin($dp / 2) +
       [Math]::Cos($p1) * [Math]::Cos($p2) * [Math]::Sin($dl / 2) * [Math]::Sin($dl / 2)
  return $R * 2 * [Math]::Atan2([Math]::Sqrt($a), [Math]::Sqrt(1 - $a))
}

Write-Host "코스 데이터를 받는 중..."
$courses = (curl.exe -s $API | ConvertFrom-Json).data
Write-Host ("코스 {0}개 수신" -f $courses.Count)

$lines = New-Object System.Collections.Generic.List[string]

$lines.Add("-- ============================================================")
$lines.Add("-- Popo-Run mock 데이터 (프론트 화면 개발용)")
$lines.Add("--")
$lines.Add("-- 대상: users.kakao_id = -1 (테스트 계정, POST /auth/test-login으로 로그인)")
$lines.Add("-- 내용: 러닝 기록 " + $SPECS.Count + "건 + 즐겨찾기 " + $FAVORITES.Count + "건")
$lines.Add("--")
$lines.Add("-- 좌표는 갈맷길 코스의 실제 트랙에서 잘라낸 것이라 지도에 제대로 그려진다.")
$lines.Add("-- 날짜는 실행 시점 기준 상대값(NOW() - N일)이라 언제 넣어도 '최근 기록'이 된다.")
$lines.Add("--")
$lines.Add("-- 실행:")
$lines.Add("--   scp -i {키} scripts/mock-data.sql ubuntu@{서버}:~/")
$lines.Add("--   ssh -i {키} ubuntu@{서버} 'mysql -upoporun -p --default-character-set=utf8mb4 poporun < ~/mock-data.sql'")
$lines.Add("--")
$lines.Add("-- ⚠️ --default-character-set=utf8mb4 를 빼면 한글 닉네임이 깨진다.")
$lines.Add("--")
$lines.Add("-- 되돌리기(맨 아래 주석 참고): 테스트 계정의 기록/즐겨찾기만 지우면 된다.")
$lines.Add("--")
$lines.Add("-- ⚠️ 이 파일은 scripts/gen-mock-data.ps1이 생성한다. 직접 고치지 말 것.")
$lines.Add("-- ============================================================")
$lines.Add("")
$lines.Add("-- 테스트 계정이 없으면 먼저 만든다 (POST /auth/test-login이 만드는 것과 같은 계정)")
$lines.Add("INSERT INTO users (kakao_id, nickname, role, last_login_at, created_at)")
$lines.Add("SELECT -1, '테스트러너', 'USER', NOW(), NOW()")
$lines.Add("WHERE NOT EXISTS (SELECT 1 FROM users WHERE kakao_id = -1);")
$lines.Add("")
$lines.Add("SET @uid = (SELECT id FROM users WHERE kakao_id = -1);")
$lines.Add("")
$lines.Add("-- 재실행 시 중복되지 않도록 기존 mock을 먼저 정리")
$lines.Add("DELETE FROM running_record WHERE user_id = @uid;")
$lines.Add("DELETE FROM course_favorite WHERE user_id = @uid;")
$lines.Add("")

$idx = 0
foreach ($spec in $SPECS) {
  $idx++
  $srcId = if ($spec.ContainsKey("src")) { $spec.src } else { $spec.s }
  $course = $courses | Where-Object { $_.sectionId -eq $srcId }
  if ($null -eq $course) { throw "코스를 찾을 수 없음: $srcId" }

  $track = $course.track
  $start = [int]([Math]::Floor($track.Count * $spec.from))
  $end   = [int]([Math]::Floor($track.Count * $spec.to)) - 1
  if ($end -le $start) { throw "구간이 비었음: $srcId" }

  # 구간을 POINTS_PER_RUN 개로 균등 샘플링
  $slice = @()
  $step = ($end - $start) / [double]($POINTS_PER_RUN - 1)
  for ($i = 0; $i -lt $POINTS_PER_RUN; $i++) {
    $slice += $track[[int]([Math]::Round($start + $step * $i))]
  }

  # 거리: 샘플링된 좌표가 아니라 원본 구간 전체로 계산해야 실제 거리에 가깝다
  $meters = 0.0
  for ($i = $start; $i -lt $end; $i++) {
    $meters += Get-Distance $track[$i].lat $track[$i].lng $track[$i+1].lat $track[$i+1].lng
  }
  $distance = [int][Math]::Round($meters)
  $duration = [int][Math]::Round($distance / 1000.0 * $spec.pace)

  $coords = ($slice | ForEach-Object { '{"lat":' + $_.lat + ',"lng":' + $_.lng + '}' }) -join ","
  $trackJson = "[" + $coords + "]"

  $sectionSql = if ([string]::IsNullOrEmpty($spec.s)) { "NULL" } else { "'" + $spec.s + "'" }
  $label = if ([string]::IsNullOrEmpty($spec.s)) { "자유 러닝" } else { $spec.s + " 구간" }

  # 종료 시각 = 시작 + 운동시간 + 잠깐의 휴식(전체의 8%)
  $elapsed = [int][Math]::Round($duration * 1.08)

  $lines.Add(("-- {0}. {1} · {2:N2}km · {3}분 · {4}일 전" -f $idx, $label, ($distance/1000.0), [int][Math]::Round($duration/60.0), $spec.days))
  $lines.Add("INSERT INTO running_record (user_id, section_id, started_at, ended_at, distance_meters, duration_seconds, point_count, track_json, created_at) VALUES")
  $lines.Add(("  (@uid, {0}, DATE_SUB(NOW(), INTERVAL {1} DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL {1} DAY), INTERVAL {2} SECOND), {3}, {4}, {5}, '{6}', DATE_SUB(NOW(), INTERVAL {1} DAY));" -f `
      $sectionSql, $spec.days, $elapsed, $distance, $duration, $slice.Count, $trackJson))
  $lines.Add("")

  Write-Host ("  {0,2}. {1,-10} {2,6:N2}km  {3,3}분  ({4}일 전)" -f $idx, $label, ($distance/1000.0), [int][Math]::Round($duration/60.0), $spec.days)
}

$lines.Add("-- 즐겨찾기")
foreach ($f in $FAVORITES) {
  $lines.Add("INSERT INTO course_favorite (user_id, section_id, created_at) VALUES (@uid, '$f', NOW());")
}
$lines.Add("")
$lines.Add("SELECT CONCAT('러닝 기록 ', (SELECT COUNT(*) FROM running_record WHERE user_id = @uid),")
$lines.Add("              '건 / 즐겨찾기 ', (SELECT COUNT(*) FROM course_favorite WHERE user_id = @uid),")
$lines.Add("              '건 생성 (user_id=', @uid, ')') AS result;")
$lines.Add("")
$lines.Add("-- ── 되돌리기 ────────────────────────────────────────────────")
$lines.Add("-- SET @uid = (SELECT id FROM users WHERE kakao_id = -1);")
$lines.Add("-- DELETE FROM running_record WHERE user_id = @uid;")
$lines.Add("-- DELETE FROM course_favorite WHERE user_id = @uid;")

Set-Content -Path $OUT -Value $lines -Encoding utf8
Write-Host ""
Write-Host ("생성 완료: {0} ({1:N0} bytes)" -f $OUT, (Get-Item $OUT).Length)
