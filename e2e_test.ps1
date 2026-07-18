$headers = @{ 'Content-Type' = 'application/json' }

# 1. Try login first; register only if the user does not exist
$email = 'e2e_admin_final@hr.local'
$password = 'admin123'
$loginBody = "{`"email`":`"$email`",`"password`":`"$password`"}"

try {
    $login = Invoke-RestMethod -Uri 'http://localhost:3001/api/auth/login' -Method POST -Headers $headers -Body $loginBody
    $token = $login.data.token
    $userId = $login.data.user.id
    Write-Host "Login user: id=$userId"
} catch {
    Write-Host "Login failed, trying register..."
    $regBody = "{`"email`":`"$email`",`"password`":`"$password`",`"name`":`"E2E Admin Final`",`"role`":`"ADMIN`"}"
    try {
        $reg = Invoke-RestMethod -Uri 'http://localhost:3001/api/auth/register' -Method POST -Headers $headers -Body $regBody
        $token = $reg.data.token
        $userId = $reg.data.user.id
        Write-Host "Register user: id=$userId"
    } catch {
        Write-Error "Login and register both failed: $_"
        exit 1
    }
}

$authHeaders = @{ Authorization = "Bearer $token"; 'Content-Type' = 'application/json' }

# 2. Ensure RESULT_PUBLISH workflow definition exists
$existingDefs = Invoke-RestMethod -Uri 'http://localhost:3001/api/workflow-definitions?workflowType=RESULT_PUBLISH' -Method GET -Headers $authHeaders
$activeDef = $existingDefs.data | Where-Object { $_.active -eq $true } | Select-Object -First 1

if ($activeDef) {
    $defId = $activeDef.id
    Write-Host "Reuse existing definition: id=$defId"
} else {
    $defBody = '{"workflowType":"RESULT_PUBLISH","name":"Result Publish Approval","description":"Final E2E","active":true,"nodes":[{"nodeKey":"hr_review","nodeName":"HR Review","sequence":1,"assigneeType":"USER","assigneeValue":"' + $userId + '","requiredApprovals":1,"allowReject":true}]}'
    $def = Invoke-RestMethod -Uri 'http://localhost:3001/api/workflow-definitions' -Method POST -Headers $authHeaders -Body $defBody
    $defId = $def.data.id
    Write-Host "Definition created: id=$defId success=$($def.success)"
}

# 3. Create cycle
$cycle = Invoke-RestMethod -Uri 'http://localhost:3001/api/cycles' -Method POST -Headers $authHeaders -Body '{"name":"E2E-Final-Cycle","startDate":"2026-01-01","endDate":"2026-01-31","reviewStart":"2026-02-01","reviewEnd":"2026-02-15","description":"Final E2E test"}'
$cycleId = $cycle.data.id
Write-Host "Cycle created: id=$cycleId"

# 4. Transition status
Invoke-RestMethod -Uri "http://localhost:3001/api/cycles/$cycleId/status" -Method PATCH -Headers $authHeaders -Body '{"status":"ACTIVE"}' | Out-Null
Invoke-RestMethod -Uri "http://localhost:3001/api/cycles/$cycleId/status" -Method PATCH -Headers $authHeaders -Body '{"status":"REVIEWING"}' | Out-Null
$r3 = Invoke-RestMethod -Uri "http://localhost:3001/api/cycles/$cycleId/status" -Method PATCH -Headers $authHeaders -Body '{"status":"COMPLETED"}'
Write-Host "Submit approval: success=$($r3.success) msg=$($r3.message)"

# 5. Query pending task
$tasks = Invoke-RestMethod -Uri 'http://localhost:3001/api/my-workflow-tasks?status=PENDING' -Method GET -Headers $authHeaders
$taskId = ($tasks.data | Where-Object { $_.instance.businessKey -eq "cycle:$cycleId" } | Select-Object -First 1).id
Write-Host "Pending task ID: $taskId"

# 6. Approve task
$approve = Invoke-RestMethod -Uri "http://localhost:3001/api/workflow-tasks/$taskId/approve" -Method POST -Headers $authHeaders -Body '{"comment":"Final approve"}'
Write-Host "Approve result: taskStatus=$($approve.data.taskStatus) instanceStatus=$($approve.data.instanceStatus)"

# 7. Verify cycle status
$check = Invoke-RestMethod -Uri "http://localhost:3001/api/cycles/$cycleId" -Method GET -Headers $authHeaders
Write-Host "Cycle final status: $($check.data.status)"

# 8. Duplicate submit verification
try {
    $r4 = Invoke-RestMethod -Uri "http://localhost:3001/api/cycles/$cycleId/status" -Method PATCH -Headers $authHeaders -Body '{"status":"COMPLETED"}'
    Write-Host "Duplicate submit block: success=$($r4.success) (unexpected)"
} catch {
    $errResp = $_.Exception.Response
    $reader = New-Object System.IO.StreamReader($errResp.GetResponseStream())
    $reader.BaseStream.Position = 0
    $reader.DiscardBufferedData()
    $errBody = $reader.ReadToEnd() | ConvertFrom-Json
    Write-Host "Duplicate submit blocked: status=$($errResp.StatusCode.value__) error=$($errBody.error)"
}

# 9. Task detail DTO verification
$detail = Invoke-RestMethod -Uri "http://localhost:3001/api/workflow-tasks/$taskId" -Method GET -Headers $authHeaders
Write-Host "Task detail: task.id=$($detail.data.task.id) instance.status=$($detail.data.instance.status) nodes.count=$($detail.data.nodes.length)"
