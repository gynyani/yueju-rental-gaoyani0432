# -*- coding: utf-8 -*-
"""
在项目源码的关键位置插入"答辩口径"注释（只加注释，不动任何逻辑）。
输出：每段注释所在文件的起止行号 + 被注释代码的行号，用于生成"题号 -> 文件 -> 行号"映射表。
按文件真实换行符（LF / CRLF）工作，UTF-8 无 BOM 写回。
"""
import io
import os

ROOT = r"E:\hight  page\大作业"
JAVA = os.path.join(ROOT, "server", "src", "main", "java", "com", "yueju")
REPORT = []


def patch(rel, anchor, lines, mode="before", tag=""):
    path = os.path.join(ROOT, rel)
    raw = io.open(path, "rb").read()
    eol = "\r\n" if b"\r\n" in raw else "\n"
    text = raw.decode("utf-8")
    arr = text.split(eol)
    if lines[0].strip() in text:
        print("[跳过] %-24s 已存在：%s" % (os.path.basename(path), lines[0].strip()[:40]))
        return
    exact = [i for i, l in enumerate(arr) if l.strip() == anchor.strip()]
    if not exact:
        exact = [i for i, l in enumerate(arr) if l.strip().startswith(anchor.strip())]
    if len(exact) != 1:
        raise SystemExit("[失败] %s 锚点不唯一/未找到(%d)：%s" % (os.path.basename(path), len(exact), anchor[:50]))
    i = exact[0]
    base = arr[i]
    indent = base[:len(base) - len(base.lstrip(" "))]
    block = [indent + l for l in lines]
    if mode == "before":
        new = arr[:i] + block + arr[i:]
        start = i + 1
    else:
        new = arr[:i + 1] + block + arr[i + 1:]
        start = i + 2
    io.open(path, "wb").write(eol.join(new).encode("utf-8"))
    end = start + len(lines) - 1
    code = i + 1 + (len(lines) if mode == "before" else 0)
    REPORT.append((tag, os.path.basename(path), start, end, code))
    print("[OK] %-24s 注释 L%-4d-L%-4d -> 代码 L%-4d  %s" % (
        os.path.basename(path), start, end, code, lines[0].strip()[:40]))


# ===================== Q1 Redis =====================
patch("server/src/main/java/com/yueju/service/RedisCacheService.java",
      "public class RedisCacheService {", [
    "// 【答辩 Q1｜Redis 在这项目里到底干什么、挂了为什么还能跑】",
    "// 一句话：它只是“可选加速层”，专缓存城市列表、城市详情、首页聚合、轮播图这些读多写少的数据。",
    "// 关键设计：这里每个方法自己 try-catch，Redis 连不上就返回 null 或干脆不做事，上层拿到 null 自动去查数据库。",
    "//           所以 Redis 挂了业务照跑，代价只是每次都回源查库、慢 2.5 秒（配置里的 timeout）。",
    "// 另外两点撑住“挂了不影响”：登录态用 JWT 不查 Redis；Redis 里没有唯一数据源，也没拿它做分布式锁。",
], tag="Q1")

patch("server/src/main/java/com/yueju/service/RedisCacheService.java",
      "public <T> T get(String key, Class<T> type) {", [
    "// 【答辩 Q1】读缓存：命中就反序列化返回；未命中、或者 Redis 报错，都统一 return null。",
    "// 这个 null 不是 bug，是给上层的“降级信号”——调用方看到 null 就去查库，再 put 回填。",
], tag="Q1")

patch("server/src/main/java/com/yueju/service/RedisCacheService.java",
      "public void put(String key, Object value, long minutes) {", [
    "// 【答辩 Q1】写缓存失败只打 debug 日志、不往外抛：缓存没写进去顶多下次再查一遍库，",
    "// 不能因为“缓存写失败”让用户的正常请求失败，这就是把 Redis 当“加速层”而不是“依赖”。",
], tag="Q1")

patch("server/src/main/java/com/yueju/service/CityService.java",
      'Map<String, Object> cached = cache.get("cities:all"', [
    "// 【答辩 Q1｜缓存的标准用法，就这三行】先查缓存 → 命中直接返回；未命中（或 Redis 挂了）cached 为 null，",
    "// 往下走 cityMapper 查库、组装、最后 cache.put 回填，key 是 cities:all、有效期 30 分钟。",
    "// 整段没有“Redis 必须可用”的前提，所以缓存故障只是变慢，不会变成 500。",
], tag="Q1")

patch("server/src/main/java/com/yueju/controller/PortalController.java",
      'Map<String, Object> cached = cache.get("home:" + city', [
    "// 【答辩 Q1｜首页缓存 5 分钟，能现场演示】第二次刷新会命中 if，返回时把 cache 字段标成 HIT；",
    "// 第一次（或 Redis 挂掉）走下面查库聚合，最后标 MISS 再 put。",
    "// 演示方法：连刷两次首页，看返回 JSON 里 cache 从 MISS 变 HIT。",
], tag="Q1")

patch("server/src/main/java/com/yueju/controller/AdminController.java",
      '@GetMapping("/cache/stats")', [
    "// 【答辩 Q1｜“你怎么证明缓存真在工作”——给老师看这个接口】",
    "// 返回 hit / miss / set / error 四个计数、hitRate 命中率、available（对 Redis 做 PING 的结果）。",
    "// 把 Redis 服务停掉再调一次：available 变 false、error 开始增长，而首页接口照样有数据。",
], tag="Q1")

# ===================== Q2 列表筛选 / 排序 / 分页 =====================
patch("server/src/main/java/com/yueju/controller/PortalController.java",
      '@GetMapping("/houses")', [
    "// 【答辩 Q2｜房源列表的总入口】",
    "// 这 15 个 @RequestParam 就是页面上全部筛选项：城市、关键词、区域、室数、租金下限/上限、地铁、标签、",
    "// 房型、小区、朝向、装修、电梯，再加 sort（排序方式）和 pageNum/pageSize（分页）。",
    "// 前端没选的那一项传过来就是 null，后端自然跳过，所以不用为每种筛选组合作 if-else。",
], tag="Q2")

patch("server/src/main/java/com/yueju/service/HouseService.java",
      "public PageResult<House> portalPage(", [
    "// 【答辩 Q2｜Service 在这里只做一件事：把 pageSize 卡在 24 以内】",
    "// 前端就算传 pageSize=99999，也不会一次把整张表捞出来拖垮数据库。",
    "// 真正的筛选、排序、分页 SQL 在 HouseRepository.searchPage 和 HouseSearchMapper 里。",
], tag="Q2")

patch("server/src/main/java/com/yueju/repository/HouseRepository.java",
      "public PageResult<House> searchPage(", [
    "// 【答辩 Q2｜分页的两个关键数字】",
    "// limit = 每页几条（前端 9 条，这里再卡 100 上限）；offset = (pageNum - 1) * pageSize，第 1 页 0、第 2 页 9。",
    "// 先 count 拿总数（前端据此算总页数），再 search 拿当页数据。",
    "// 两条 SQL 共用 HouseSearchMapper 里同一段 WHERE 常量，保证“总数”和“列表”口径一致，不会总数 20、列表 18。",
], tag="Q2")

patch("server/src/main/java/com/yueju/mapper/HouseSearchMapper.java",
      'String FILTERS = " WHERE h.status = #{status} "', [
    "// 【答辩 Q2｜筛选条件是怎么拼出来的】",
    "// 这段字符串会被下面 @Select 的 <script> 当动态 SQL 解析：每个 <if> 对应一个筛选项，参数为空就不拼进去。",
    "// 所有值都用 #{} 占位（PreparedStatement 参数绑定），不是字符串拼接，所以前端传 ' OR 1=1 也没用，天然防注入。",
    "// 为什么抽成常量：count 和 search 共用同一段条件，口径不一致会让页码和实际条数对不上。",
], tag="Q2")

patch("server/src/main/java/com/yueju/mapper/HouseSearchMapper.java",
      "+ FILTERS", [
    "// 【答辩 Q2｜排序为什么不用前端传的字段名】",
    "// 下面是 <choose> 白名单：只有 price_asc / price_desc / area_desc / newest / popular 五种合法值，",
    "// 其它任何字符串都落到 <otherwise> 用默认排序。如果写成 \"ORDER BY \" + sort，就是一个 ORDER BY 注入口子。",
    "// 每个分支后面都补了 h.id ASC，是为了翻页稳定：租金相同的房源不会在两页里重复或被跳过。",
], mode="after", tag="Q2")

patch("server/src/main/java/com/yueju/mapper/HouseSearchMapper.java",
      '+ " LIMIT #{limit} OFFSET #{offset}"', [
    "// 【答辩 Q2｜分页就这一句】MySQL 的 LIMIT 行数 OFFSET 偏移量，两个值由 HouseRepository 算好传进来；",
    "// 前端一页 9 条，翻到第 3 页就是 OFFSET 18。",
], tag="Q2")

# ===================== Q3 删除成功判断 =====================
patch("server/src/main/java/com/yueju/controller/AdminController.java",
      '@DeleteMapping("/houses/{id}")', [
    "// 【答辩 Q3｜删除成功的判断，从这一行开始讲】",
    "// 顺序是：拦截器先验 Token 拿到 adminId → Service 里先 findById 确认这条记录存在（不存在直接 404）",
    "// → 执行 DELETE → 再写一条 operation_log。所以能返回“房源已删除”，说明“库里有这行 + 这行已经没了 + 日志留痕”。",
], tag="Q3")

patch("server/src/main/java/com/yueju/service/HouseService.java",
      "public void delete(Long id, Long adminId, HttpServletRequest request) {", [
    "// 【答辩 Q3｜删除的业务判断：先查存在、再删、再记日志】",
    "// findById 查不到就抛 404，等于把“数据库 0 行受影响”这种失败提前拦在接口层，不用等 DELETE 执行完再判。",
    "// 查到了才删，删完写 operation_log——出问题能回溯“谁在什么时候删了哪套房”。",
], tag="Q3")

patch("server/src/main/java/com/yueju/repository/HouseRepository.java",
      "public void delete(Long id) {", [
    "// 【答辩 Q3｜数据库层面的“成功”是什么】",
    "// jdbc.update 执行 DELETE 会返回受影响行数：1 = 确实删掉一行，0 = 没有匹配记录。",
    "// 这里方法签名是 void、没往外传，所以“到底删没删到”由上层 HouseService.delete 的 findById 预检查保证。",
], tag="Q3")

patch("server/src/main/java/com/yueju/controller/AdminController.java",
      '@DeleteMapping("/banners/{id}")', [
    "// 【答辩 Q3｜这里可以主动交底一个改进点】",
    "// deleteById 的返回值就是受影响行数（1 = 删到了，0 = 没这行），当前简化实现没接。",
    "// 规范写法：int affected = bannerMapper.deleteById(id); if (affected == 0) throw new BusinessException(404, \"轮播图不存在\");",
], tag="Q3")

# ===================== Q4 JWT =====================
patch("server/src/main/java/com/yueju/util/JwtUtil.java",
      "public String createToken(Long id, String role, String name) {", [
    "// 【答辩 Q4｜Token 里到底装了什么】",
    "// sub = 用户 ID，claim role = tenant/admin，claim name = 昵称，iat 签发时间，exp = 现在 + 720 分钟，HS256 + 服务端密钥签名。",
    "// Token 里没有密码、服务端也不存 Session：所以服务重启、Redis 挂掉都不影响登录态，这就是“无状态”的好处。",
], tag="Q4")

patch("server/src/main/java/com/yueju/config/AuthInterceptor.java",
      "public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {", [
    "// 【答辩 Q4｜每个请求是怎么被验的，四步走完】",
    "// 1) 取请求头 Authorization，必须以 \"Bearer \" 开头，否则 401；",
    "// 2) jwtUtil.parse 验签 + 验过期，签名不对或过期都 401；",
    "// 3) 按路径前缀定角色：/admin 开头必须是 admin，其它受保护路径必须是 tenant，不符 403；",
    "// 4) 把 userId / role / name 塞进 request attribute，Controller 用 @RequestAttribute 取，永不相信前端传来的 id。",
], tag="Q4")

# ===================== Q5 文件上传 =====================
patch("server/src/main/java/com/yueju/service/UploadService.java",
      "public Map<String, Object> save(MultipartFile file) {", [
    "// 【答辩 Q5｜上传之后数据库里到底存什么】",
    "// 这里只做三件事：扩展名白名单（jpg/jpeg/png/gif/webp）、单张 8MB 限制、UUID 重命名后落盘，最后返回一个 URL。",
    "// 数据库存的就是这个 URL 字符串：house.cover_img(255)、house.gallery(1000，英文逗号分隔多图)、",
    "// banner.image_url、tenant_user.avatar。不存二进制、也不存磁盘绝对路径——以后换 OSS 只改这里返回的地址，表和前端都不用动。",
], tag="Q5")

patch("server/src/main/java/com/yueju/config/WebConfig.java",
      "public void addResourceHandlers(ResourceHandlerRegistry registry) {", [
    "// 【答辩 Q5｜为什么记录里存了 URL，页面就能再次显示这张图】",
    "// 把访问路径 /uploads/** 映射到磁盘上的 uploads 目录：浏览器请求 /api/uploads/xxx.jpg 时，",
    "// Spring 直接读盘把文件返回，不经过任何 Controller。所以“记录里有 URL + 磁盘上文件还在”就能一直显示。",
], tag="Q5")

print("\n===== 映射表数据（题号 | 文件 | 注释行 | 代码行）=====")
for tag, f, s, e, c in REPORT:
    print("%-4s %-24s 注释 L%d-L%d  代码 L%d" % (tag, f, s, e, c))