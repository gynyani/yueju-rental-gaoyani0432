# 姓名：高亚妮 | 学号：24001010432
# 封面图去重回填：小区 / 资讯封面在各自列表内唯一，并避开房源已用封面。
# 用法：powershell -ExecutionPolicy Bypass -File scripts/rebalance-covers.ps1
# 仅 UPDATE cover_img，不改动标题、租金、图集等其他字段；可重复执行。

$ErrorActionPreference = "Stop"
$root = Resolve-Path (Join-Path $PSScriptRoot "..")
$web  = Join-Path $root "web"
$img  = Join-Path $web "assets/images"

$mysql = if ($env:YUEJU_MYSQL) { $env:YUEJU_MYSQL } else { "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" }
$db    = if ($env:YUEJU_DB_NAME) { $env:YUEJU_DB_NAME } else { "yueju_rental" }
$user  = if ($env:YUEJU_DB_USERNAME) { $env:YUEJU_DB_USERNAME } else { "root" }
$pass  = if ($env:YUEJU_DB_PASSWORD) { $env:YUEJU_DB_PASSWORD } else { "root" }

function Pool($dir, $filter) {
    $dirUrl = $dir.Replace('\', '/')
    Get-ChildItem (Join-Path $img $dir) -File -Filter $filter -ErrorAction SilentlyContinue |
        ForEach-Object { "assets/images/$dirUrl/$($_.Name)" }
}

# 小区图池：rooms2 实景客厅 + stay/living + stay/kitchen（与房源 cover-* / house-* 不重叠）
$communityPool = @(Pool "rooms2" "*.jpg") + @(Pool "stay\living" "*.jpg") + @(Pool "stay\kitchen" "*.jpg")
# 资讯图池：listings/listing-*.jpg，再剔除房源已占用的部分
$articlePoolAll = @(Pool "listings" "listing-*.jpg")

if ($communityPool.Count -lt 190) { throw "小区图池不足：$($communityPool.Count)" }

# 取出房源已用封面，避免资讯图与房源撞图
$usedHouse = & $mysql "-u$user" "-p$pass" -N -e "USE $db; SELECT DISTINCT cover_img FROM house WHERE cover_img IS NOT NULL AND cover_img<>'';" 2>$null
$articlePool = @($articlePoolAll | Where-Object { $usedHouse -notcontains $_ })
if ($articlePool.Count -lt 50) { throw "资讯可用图池不足：$($articlePool.Count)" }

# 待回填的小区（按 id 稳定排序，保证分配可复现）
$communityIds = & $mysql "-u$user" "-p$pass" -N -e "USE $db; SELECT id FROM community ORDER BY id ASC;" 2>$null
# 待回填的资讯：仍在使用 district-* 占位图的记录
$articleIds = & $mysql "-u$user" "-p$pass" -N -e "USE $db; SELECT id FROM article WHERE cover_img LIKE 'assets/images/district-%' ORDER BY id ASC;" 2>$null

$sql = New-Object System.Collections.Generic.List[string]
$sql.Add("SET NAMES utf8mb4;")

$i = 0
foreach ($cid in $communityIds) {
    $cover = $communityPool[$i % $communityPool.Count]
    $sql.Add("UPDATE community SET cover_img = '$cover' WHERE id = $cid;")
    $i++
}

$j = 0
foreach ($aid in $articleIds) {
    $cover = $articlePool[$j % $articlePool.Count]
    $sql.Add("UPDATE article SET cover_img = '$cover' WHERE id = $aid;")
    $j++
}

$batch = $sql -join "`n"
$batch | & $mysql "-u$user" "-p$pass" --default-character-set=utf8mb4 $db

Write-Output "[rebalance] 小区回填 $($communityIds.Count) 条，资讯回填 $($articleIds.Count) 条"

# 复核：各板块内部是否还有重复封面
$dupCommunity = & $mysql "-u$user" "-p$pass" -N -e "SELECT COUNT(*) FROM (SELECT cover_img FROM community GROUP BY cover_img HAVING COUNT(*)>1) t;" 2>$null
$dupArticle   = & $mysql "-u$user" "-p$pass" -N -e "SELECT COUNT(*) FROM (SELECT cover_img FROM article GROUP BY cover_img HAVING COUNT(*)>1) t;" 2>$null
Write-Output "[rebalance] community_dup=$dupCommunity article_dup=$dupArticle"
