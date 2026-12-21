# M1 job closed-loop smoke script (ASCII only)
$ErrorActionPreference = 'Stop'
if (-not $env:SMOKE_PASSWORD) { throw 'SMOKE_PASSWORD 未设置：请通过环境变量传入测试账号密码' }
$base = 'http://localhost:8080/api/v1'

function Invoke-Json($method, $path, $token, $body) {
    $headers = @{}
    if ($token) { $headers['Authorization'] = "Bearer $token" }
    try {
        $r = Invoke-RestMethod -Method $method -Uri "$base$path" -Headers $headers `
            -ContentType 'application/json' -Body ($body | ConvertTo-Json -Depth 8) -TimeoutSec 30
        return $r
    } catch {
        $resp = $_.ErrorDetails.Message
        Write-Host "  [STEP FAIL] $method $path => $resp"
        return $null
    }
}

function Login($user, $pass) {
    $r = Invoke-Json 'Post' '/auth/login' $null @{ username = $user; password = $pass }
    if ($r -and $r.data) { return $r.data.accessToken } else { return $null }
}

Write-Host "== 1. login =="
$emp = Login 'corp01' 'password'
if (-not $emp) { $emp = Login 'corp01' $env:SMOKE_PASSWORD }
Write-Host "  corp01 token ok: $($emp.Length -gt 20)"
$stu = Login 'stu01' 'password'
if (-not $stu) { $stu = Login 'stu01' $env:SMOKE_PASSWORD }
Write-Host "  stu01 token ok: $($stu.Length -gt 20)"
$admin = Login 'admin' 'password'
if (-not $admin) { $admin = Login 'admin' $env:SMOKE_PASSWORD }
Write-Host "  admin token ok: $($admin.Length -gt 20)"

Write-Host "== 2. employer publish job (pay deposit) =="
$createReq = @{
    categoryId = 5
    jobName = 'SmokeDataEntry'
    workContent = 'customer data entry and verify'
    workLocation = 'corp office'
    workTimeDesc = 'weekend 09:00-12:00'
    recruitCount = 3
    salaryStandard = 20.00
    settlementType = 'HOURLY'
    requirements = 'fast typing'
    workIntensity = 'MEDIUM'
}
$job = Invoke-Json 'Post' '/jobs' $emp $createReq
if (-not $job -or -not $job.data) { Write-Host '  ABORT: publish job failed'; exit 1 }
$jobId = $job.data
Write-Host "  published, jobId=$jobId"

Write-Host "== 3. deposit balance & records =="
$bal = Invoke-Json 'Get' '/deposits/balance' $emp $null
Write-Host "  corp01 balance: $($bal.data); code=$($bal.code)"
$records = Invoke-Json 'Get' '/deposits/records' $emp $null
Write-Host "  records count: $($records.data.records.Count)"

Write-Host "== 4. admin audit job =="
$audit = Invoke-Json 'Post' "/jobs/$jobId/audit" $admin @{ action = 'APPROVE' }
Write-Host "  audit APPROVE code=$($audit.code) msg=$($audit.message)"

Write-Host "== 5. student apply =="
$stuSearch = Invoke-Json 'Get' "/jobs?keyword=SmokeDataEntry" $stu $null
$target = $stuSearch.data.records | Where-Object { $_.id -eq $jobId } | Select-Object -First 1
if ($target) { Write-Host "  student sees job: status=$($target.status) unit=$($target.unitName)" } else { Write-Host "  WARN: job not visible" }
$app = Invoke-Json 'Post' '/applications' $stu @{ jobId = $jobId; applyReason = 'smoke apply'; freeTime = 'weekend' }
if (-not $app -or -not $app.data) { Write-Host '  ABORT: apply failed'; exit 1 }
$appId = $app.data
Write-Host "  applied, appId=$appId code=$($app.code)"

Write-Host "== 6. employer review approve =="
$review = Invoke-Json 'Post' '/applications/review' $emp @{ applicationId = $appId; approved = $true }
Write-Host "  review approve code=$($review.code) msg=$($review.message)"
$appDetail = Invoke-Json 'Get' "/applications/$appId" $stu $null
Write-Host "  apply status=$($appDetail.data.status) deadline=$($appDetail.data.confirmDeadline)"

Write-Host "== 7. student confirm =="
$confirm = Invoke-Json 'Post' "/applications/$appId/confirm" $stu @{ confirmed = $true }
Write-Host "  confirm code=$($confirm.code) msg=$($confirm.message)"

Write-Host "== 8. student employment list =="
$emps = Invoke-Json 'Get' '/employments' $stu $null
$my = $emps.data.records | Where-Object { $_.jobId -eq $jobId } | Select-Object -First 1
if ($my) { Write-Host "  employment: id=$($my.id) status=$($my.status) job=$($my.jobName) salary=$($my.salaryStandard) unit=$($my.unitName)" } else { Write-Host "  NO employment for $jobId" }
$jobAfter = Invoke-Json 'Get' "/jobs/$jobId" $stu $null
Write-Host "  hiredCount after confirm: $($jobAfter.data.hiredCount)"

Write-Host "== 9. over-recruit guard =="
$stu2 = Login 'stu02' 'password'; if (-not $stu2) { $stu2 = Login 'stu02' $env:SMOKE_PASSWORD }
$stu3 = Login 'stu03' 'password'; if (-not $stu3) { $stu3 = Login 'stu03' $env:SMOKE_PASSWORD }
$a2 = Invoke-Json 'Post' '/applications' $stu2 @{ jobId = $jobId; applyReason = 'second' }
$a3 = Invoke-Json 'Post' '/applications' $stu3 @{ jobId = $jobId; applyReason = 'third' }
$app2 = $a2.data; $app3 = $a3.data
$a4 = Invoke-Json 'Post' '/applications' $stu2 @{ jobId = $jobId; applyReason = 'dup stu02' }
$r2 = Invoke-Json 'Post' '/applications/review' $emp @{ applicationId = $app2; approved = $true }
$r3 = Invoke-Json 'Post' '/applications/review' $emp @{ applicationId = $app3; approved = $true }
Write-Host "  dup-apply code=$($a4.code) (expect conflict/nonzero)"
Write-Host "  review2 code=$($r2.code) review3 code=$($r3.code)"
$j = Invoke-Json 'Get' "/jobs/$jobId" $stu $null
Write-Host "  hired=$($j.data.hiredCount)/recruit=$($j.data.recruitCount)"
# 4th approval should fail (slot full): stu02 already has app; use new applicant path not possible; skip

Write-Host "== 10. job favorite =="
$fav = Invoke-Json 'Post' '/jobs/favorites' $stu @{ jobId = $jobId }
Write-Host "  favorite code=$($fav.code) msg=$($fav.message)"
$myFav = Invoke-Json 'Get' '/jobs/favorites/my' $stu $null
Write-Host "  my favorites count: $($myFav.data.total)"

Write-Host "== DONE =="
