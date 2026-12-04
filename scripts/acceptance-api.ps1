# 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
# 接口冒烟：41 项；默认 http://localhost:8080/api，可用 $env:YJ_API_BASE 覆盖（如 http://localhost:8081/api）。
$ErrorActionPreference = 'Stop'
$base = if ($env:YJ_API_BASE) { $env:YJ_API_BASE.TrimEnd('/') } else { 'http://localhost:8080/api' }
$admin = (Invoke-RestMethod -Method Post -Uri "$base/auth/login" -ContentType 'application/json' -Body '{"username":"admin","password":"123456","role":"admin"}').data.token
$tenant = (Invoke-RestMethod -Method Post -Uri "$base/auth/login" -ContentType 'application/json' -Body '{"username":"zhangsan","password":"123456","role":"tenant"}').data.token

# 用 HttpClient 发请求，兼容 PowerShell 7 与 Windows PowerShell 5.1（5.1 没有 -SkipHttpErrorCheck）
Add-Type -AssemblyName System.Net.Http
$httpClient = [System.Net.Http.HttpClient]::new()
function Invoke-Api {
  param([string]$Method, [string]$Url, [hashtable]$Headers, [string]$Body)
  $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($Method), $Url)
  foreach ($key in $Headers.Keys) {
    $request.Headers.TryAddWithoutValidation($key, $Headers[$key]) | Out-Null
  }
  if ($Body) {
    $request.Content = [System.Net.Http.StringContent]::new($Body, [Text.Encoding]::UTF8, 'application/json')
  }
  $response = $httpClient.SendAsync($request).GetAwaiter().GetResult()
  $content = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
  [pscustomobject]@{ StatusCode = [int]$response.StatusCode; Content = $content }
}
$checks = @(
  @{n='门户首页';m='GET';u='/portal/home';exp=200},
  @{n='房源列表';m='GET';u='/portal/houses?pageNum=1&pageSize=6';exp=200},
  @{n='房源排序 rentAsc';m='GET';u='/portal/houses?sort=rentAsc&pageSize=3';exp=200},
  @{n='房源详情';m='GET';u='/portal/houses/1';exp=200},
  @{n='筛选元数据';m='GET';u='/portal/meta';exp=200},
  @{n='AI 状态';m='GET';u='/ai/info';exp=200},
  @{n='管理员登录';m='POST';u='/auth/login';b='{"username":"admin","password":"123456","role":"admin"}';exp=200},
  @{n='租客登录';m='POST';u='/auth/login';b='{"username":"zhangsan","password":"123456","role":"tenant"}';exp=200},
  @{n='错误密码';m='POST';u='/auth/login';b='{"username":"zhangsan","password":"bad","role":"tenant"}';exp=400},
  @{n='重复注册';m='POST';u='/auth/register';b='{"username":"zhangsan","password":"123456","nickname":"重复"}';exp=400},
  @{n='无 token 访问订单';m='GET';u='/orders/my';exp=401},
  @{n='租客越权后台';m='GET';u='/admin/overview';t=$tenant;exp=403},
  @{n='个人概览';m='GET';u='/users/overview';t=$tenant;exp=200},
  @{n='我的订单';m='GET';u='/orders/my';t=$tenant;exp=200},
  @{n='我的预约';m='GET';u='/viewings/my';t=$tenant;exp=200},
  @{n='我的评价';m='GET';u='/comments/my';t=$tenant;exp=200},
  @{n='我的收藏';m='GET';u='/favorites';t=$tenant;exp=200},
  @{n='我的需求';m='GET';u='/demands/my';t=$tenant;exp=200},
  @{n='后台概览';m='GET';u='/admin/overview';t=$admin;exp=200},
  @{n='后台房源';m='GET';u='/admin/houses';t=$admin;exp=200},
  @{n='后台用户';m='GET';u='/admin/users';t=$admin;exp=200},
  @{n='后台订单';m='GET';u='/admin/orders';t=$admin;exp=200},
  @{n='后台预约';m='GET';u='/admin/viewings';t=$admin;exp=200},
  @{n='后台评价';m='GET';u='/admin/comments';t=$admin;exp=200},
  @{n='后台需求';m='GET';u='/admin/demands';t=$admin;exp=200},
  @{n='后台日志';m='GET';u='/admin/logs';t=$admin;exp=200},
  @{n='AI 审计';m='GET';u='/admin/ai-runs';t=$admin;exp=200},
  @{n='AI 元数据';m='GET';u='/admin/ai-meta';t=$admin;exp=200},
  @{n='小区列表';m='GET';u='/portal/communities?pageSize=3';exp=200},
  @{n='小区详情';m='GET';u='/portal/communities/1';exp=200},
  @{n='经纪人列表';m='GET';u='/portal/agents?pageSize=3';exp=200},
  @{n='经纪人详情';m='GET';u='/portal/agents/30';exp=200},
  @{n='资讯列表';m='GET';u='/portal/articles?pageSize=3';exp=200},
  @{n='资讯分类';m='GET';u='/portal/article-categories';exp=200},
  @{n='租房行情';m='GET';u='/portal/market';exp=200},
  @{n='房源对比';m='GET';u='/portal/compare?ids=1,2,3';exp=200},
  @{n='后台小区';m='GET';u='/admin/communities?pageSize=3';t=$admin;exp=200},
  @{n='后台经纪人';m='GET';u='/admin/agents?pageSize=3';t=$admin;exp=200},
  @{n='后台资讯';m='GET';u='/admin/articles?pageSize=3';t=$admin;exp=200},
  @{n='文案缺字段校验';m='POST';u='/admin/ai/copy';t=$admin;b='{"houseId":1}';exp=400},
  @{n='SQL 注入尝试';m='GET';u=('/portal/houses?keyword=' + [uri]::EscapeDataString("' OR 1=1--"));exp=200}
)
$pass = 0; $fail = 0
foreach ($c in $checks) {
  $headers = @{}
  if ($c.t) { $headers['Authorization'] = 'Bearer ' + $c.t }
  try {
    $resp = Invoke-Api -Method $c.m -Url ($base + $c.u) -Headers $headers -Body $c.b
    $code = [int]$resp.StatusCode
    if ($code -eq $c.exp) { $pass++; Write-Output ('PASS {0} -> {1}' -f $c.n, $code) }
    else { $fail++; Write-Output ('FAIL {0} -> {1} (expect {2})' -f $c.n, $code, $c.exp) }
    if ($c.n -eq '房源排序 rentAsc') {
      $data = $resp.Content | ConvertFrom-Json
      $rents = $data.data.list | ForEach-Object { $_.monthlyRent }
      Write-Output ('  rents: ' + ($rents -join ', '))
    }
    if ($c.n -eq 'SQL 注入尝试') {
      $data = $resp.Content | ConvertFrom-Json
      Write-Output ('  total: ' + $data.data.total)
    }
    if ($c.n -eq '后台概览') {
      $data = $resp.Content | ConvertFrom-Json
      Write-Output ('  kpi: houses={0} orders={1} users={2} aiRuns={3}' -f $data.data.kpi.houseTotal, $data.data.kpi.orderTotal, $data.data.kpi.userTotal, $data.data.kpi.aiRuns)
    }
  } catch {
    $fail++; Write-Output ('FAIL {0} -> exception {1}' -f $c.n, $_.Exception.Message)
  }
}
Write-Output ('SUMMARY pass={0} fail={1} total={2}' -f $pass, $fail, $checks.Count)


