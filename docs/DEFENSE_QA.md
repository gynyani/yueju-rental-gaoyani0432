# 悦居 · 答辩问答准备

> 姓名：高亚妮｜学号：24001010432｜时间：2026-11-25
> 用途：项目问答（课程评分项 5 分）。回答均对应本项目真实代码，不背通用八股。

---

## 一、基础与前端

### Q1：为什么不用 React / Vue？原生多页会不会显得“简单”？

**A**：课程考核的是 HTML、CSS、JavaScript 基础与页面设计能力，框架会掩盖布局、DOM、事件、异步这些细节。我用原生多页做了 22 个页面，反而能把每个页面的结构、筛选状态、响应式、可访问性讲清楚。复杂度放在业务、内容资料库、AI 与全国城市数据上，不放在框架上；页面多一些不是靠重复模板，而是小区、经纪人、资讯、行情、对比各有自己的信息结构。

### Q2：你的页面用了哪些布局方式？举一个具体例子。

**A**：导航用 Flex（水平排列 + `gap`），房源列表用 CSS Grid（`repeat(3, 1fr)`，1080px 以下 2 列、720px 以下 1 列），AI 页用 Grid 双栏（`1.05fr / .95fr`），后台用 `220px / 1fr` 的侧栏布局。详情页右侧订房卡用 `position: sticky`，滚动时保持可见。

### Q3：CSS 变量怎么用的？换肤/改色方便吗？

**A**：所有颜色、字体、圆角、阴影、缓动都定义在 `base.css :root`，页面只引用 `var(--teal)` 等。改主色只需改 `--teal` 一处，全站按钮、页脚、图表主色一起变。图表里少量 Canvas 颜色是硬编码的，因为 Canvas 取不到 CSS 变量，这是已知边界。

### Q4：讲一个你写的 JS 事件委托。

**A**：收藏按钮很多，不可能逐个绑定。`ui.js` 在 `document` 上监听 `click`，判断 `event.target.closest('[data-favorite]')`，取出房源 id 调 `toggleFavorite`。这样列表、详情、收藏页新增的卡片不用重新绑定，事件仍然有效。

### Q5：列表和详情怎么传参？

**A**：列表卡片链接是 `house.html?id=1`；详情页用 `new URLSearchParams(location.search).get('id')` 取 id，再请求 `/portal/houses/{id}`。这样详情可刷新、可分享、可被搜索引擎收录。列表页的筛选也写进 URL，刷新不丢状态。

### Q6：ES6+ 在项目里体现在哪？

**A**：`const/let`、箭头函数、模板字符串、解构、默认参数、可选链、`async/await`、`Promise`、`URLSearchParams`、`CustomEvent`、`requestAnimationFrame`。SSE 消费用 `fetch` + `ReadableStream` + `TextDecoder`，不是传统 `XMLHttpRequest`。

### Q7：AJAX 请求怎么封装的？错误怎么处理？

**A**：`js/api.js` 统一 `request(path, options)`：拼 base URL、带 JWT、解析 `{code,message,data}`；401 清 token 跳登录，400/500 抛 `Error(message)`，页面 `try/catch` 后用 `YJ.ui.toast` 展示。SSE 单独 `stream()`，请求头必须 `Accept: text/event-stream`。

### Q8：登录状态怎么保持？

**A**：登录成功后端签发 JWT，前端存 `localStorage`（token/user/role），每次请求带 `Authorization: Bearer`。后端 `AuthInterceptor` 解析 token、把 userId/role 放进 request attribute。刷新页面后 `ui.renderNavAuth()` 读本地状态，token 过期则 401 跳登录。

### Q9：密码怎么存的？验证码怎么做的？

**A**：密码用 BCrypt 哈希存 `admin/tenant_user.password`，登录时 `matches` 校验，不存明文。验证码是后端生成 4 位字符，画成 SVG（含旋转、干扰线、噪点），Base64 返回；`captchaId` 对应内存 Map，5 分钟过期、一次性使用。注册时同时校验 id + code。

### Q10：响应式和可访问性做了什么？

**A**：断点 1200/1080/820/720/640；手机端导航折叠、筛选抽屉、表格横向滚动。可访问性：图片 alt、按钮 aria-label、Tab `aria-selected`、错误 `aria-live`、`focus-visible` 2px 珊瑚外框、Esc 关弹窗、`prefers-reduced-motion` 关闭动画。

---

## 二、后端与数据库

### Q11：为什么用 MySQL？H2 还在吗？

**A**：当前默认就是 MySQL 8（库 `yueju_rental`，账号 `root/root`），并用 Redis 7 缓存城市、首页和城市详情，符合《Web 架构技术》的技术栈要求。H2 只作为“零安装备用”保留在 `application-h2.yml`，答辩演示和提交包都以 MySQL 为准；两者共用同一套 MyBatis-Plus Repository 和建表 SQL。

### Q12：数据库有多少表？随便挑一张讲字段。

**A**：20 张表。以新增的 `community` 为例：`name/district/area/address` 定位，`build_year/building_count/household_count` 描述社区规模，`green_rate/parking_rate/property_fee` 是居住质量，`developer/property_company` 是权属与服务，`avg_unit_price/rent_avg` 给价格锚点，`metro_line/station/distance` 与 `lat/lng` 给通勤，`status` 控制上下架。`house.community_id` 把房源挂到小区，详情页才能聚合“在租套数”。完整字段在 `docs/DATABASE.md`。

### Q13：为什么没建物理外键？

**A**：课程演示需要频繁重置/删除测试数据，物理 FK 会增加删除顺序依赖；我用逻辑外键 + Service 层校验 + 唯一约束保证一致性。生产环境会补 FK 和索引，这是明确的取舍，不是忘记。

### Q14：后台怎么保证未登录不能访问？

**A**：`WebConfig` 把 `/admin/**` 注册到 `AuthInterceptor`；拦截器解析 JWT，角色不是 `admin` 返回 403，没有 token 返回 401。我实测无 token 访问 `/admin/overview` 是 401。前端 `admin.js` 还有 `requireRole('admin')` 双保险。

### Q15：接口怎么算 RESTful？统一格式是什么？

**A**：资源用复数名词，查询 GET、新增 POST、修改 PUT、删除 DELETE；比如 `/admin/houses`、`/admin/houses/{id}`、`/admin/houses/status`。统一 `Result{code,message,data,timestamp}`，分页 `PageResult{total,pageNum,pageSize,pages,list}`。74 个端点都按这个格式，新增的 `/portal/communities|agents|articles|market|compare` 与 `/admin/communities|agents|articles` 也不例外。

### Q16：订单金额怎么防前端篡改？

**A**：前端只传 `houseId/startDate/months/remark`，后端按房源当前 `monthlyRent` 重算月租、押金、总额，生成订单号；不接收前端传来的金额。状态流转也只接受枚举值。

### Q17：开发中遇到最麻烦的 bug？

**A**：AI 审计表主键冲突。`spring.sql.init.mode=always` 每次启动重跑 `data.sql`，早期末尾固定 `ALTER TABLE ai_run ... RESTART WITH 1000000`，会和上一轮真实记录 id=1000000 撞主键，SSE 最后写审计时报错，前端显示“AI 服务暂时不可用”。我加了 `DatabaseSequenceInitializer`，启动后查每张表 `MAX(id)+1` 再 `RESTART WITH`，并删掉固定重置语句，问题解决。这个 bug 让我理解“种子数据”和“真实运行数据”必须共存。

### Q18：图表是真实的吗？

**A**：是。后台 `drawTrend/drawDonut` 读 `/admin/overview` 的 `orderTrend/statusDistribution`；区域分布与 AI 用量条形图读同一接口的 `districtDistribution/aiUsage`；新增的“区域行情快照”表读 `districtMarket`；热门房源榜读 `topHouses`。行情页与小区 12 月走势读 `market_stat` 的 96 条真实记录，不写死数组，也不用截图。Canvas 按 `devicePixelRatio` 缩放，避免高清屏模糊。

---

## 三、大模型

### Q19：为什么不做一个聊天框？四个 AI 功能怎么体现“复杂”？

**A**：聊天框只能证明“模型会说话”。四个功能都有真实业务输入、结构化输出、后处理、落库、失败兜底：
- 选房 Agent 六步工具链 + SSE + RAG + 匹配分；
- 合同审查规则 + 模型交叉校验 + 条款定位；
- 口碑洞察评价聚合 + 方面抽取 + 运营建议；
- 文案生成多风格标题 + 真实信息约束。
每个都能在页面上操作，且能在后台审计到 token/耗时。

### Q20：选房 Agent 的六步具体做什么？

**A**：`parse` 解析槽位；`search` 召回候选；`tools` 算通勤/租金与匹配分；`rag` 检索本地 FAQ Top3；`report` 流式生成报告；`guard` PII 脱敏与引用审计。前端 `step` 事件逐步点亮，`token` 逐字输出，`result` 补候选卡，`done` 移除光标。

### Q21：RAG 怎么做的？为什么不用向量库？

**A**：课程环境不引入额外服务，所以用 TF-IDF：中文 2-gram 切分，15 个 FAQ chunk，按关键词/词频打分取 Top3。报告里只允许引用命中的 `[K1]` 等编号。向量库当然更好，但当前数据量小，TF-IDF 足够且可解释、零依赖。

### Q22：模型编造房源怎么办？

**A**：提示词硬性规定“只能引用候选房源”；报告输入只给候选 JSON 与知识片段；候选卡只来自 `result.candidates`，不解析报告正文里的链接；`guard` 步骤把候选 id 写进审计。即使模型写了不存在的房源，前端也不会生成卡片。更严格的引用校验可以作为后续改进。

### Q23：合同审查怎么防止“模型瞎判”？

**A**：规则引擎先做关键词/条款预筛，模型只做逐条复核；合并时按 `clauseIndex/type` 去重，保留 `source=rule/llm/rule+llm`。提示词不允许编造法条编号，不确定的用 low 并提示线下核实。页面明确“非法律意见”。

### Q24：SSE 和普通接口有什么区别？遇到过什么问题？

**A**：SSE 是服务端单向流，适合逐字报告；普通接口一次性返回。实现上 `SseEmitter` 180 秒超时、单次模型请求 75 秒超时、线程池隔离。遇到的问题：前端 `api.js` 默认带 `Accept: application/json`，而控制器 `produces=text/event-stream`，Spring 返回 406 `HttpMediaTypeNotAcceptable`；显式改成 `text/event-stream` 后浏览器实测成功。

### Q25：模型挂了怎么办？

**A**：选房/合同有确定性模板降级，洞察/文案有本地模板；结果标 `meta.fallback=true`，`ai_run` 写 `fallback/error`。页面仍可演示，不会白屏。未配置 key 时 `ai/info` 显示 `mode=fallback`。

### Q26：AI 安全做了什么？

**A**：输入长度限制、注入短语拦截（忽略指令/系统提示词/越狱）、PII 脱敏（手机号/身份证/邮箱）、JSON 修复、引用白名单、合同免责声明、提示词文件不回传前端。每次调用写 `ai_run`，可审计。

### Q27：提示词怎么管理的？

**A**：5 个 md 文件放 `resources/prompts/`，文件头写版本；`PromptLibrary` 启动加载并解析 `<!-- version -->`；每次调用把 `prompt_version` 写 `ai_run`。迭代记录 12 条在 `docs/PROMPTS.md`，包括温度、token 上限、JSON 修复、安全守卫。

---

## 四、设计与课程要求

### Q28：怎么证明是原创原型，不是还原？

**A**：`design/DESIGN_SPEC.md` 定义了门户口径的色彩、字体、栅格、组件、页面信息架构；`design/mockups/final-*.png` 是当前实现的 1440px 桌面与 390px 移动端截图；`design/design-board.html` 把它们组织成设计板。设计来源是租房信息架构与自建视觉系统，不是某个网站的截图；报告里明确写了“参考信息架构、不复制实现与内容”。

### Q29：6 个 JS 效果、3 个动画怎么对应？

**A**：JS 实际 17 个：筛选、分页、收藏、表单校验、验证码、画廊、Tab、确认弹窗、SSE、合同展开、Canvas 图表、租金计算器、后台 CRUD、导航/揭示、房源对比、小区/经纪人/资讯筛选、行情区域切换。动画 7 组：导航收缩 350ms、卡片 hover 180ms、滚动揭示 700ms、弹窗 350ms、骨架 1.4s、流式光标 1.2s、风险条 450ms。`docs/JS_EFFECTS.md` 有触发、时长、缓动。

### Q30：后台管理了哪些实体？每个都有增删改查吗？

**A**：后台 11 个面板：仪表盘 + 10 类业务实体（房源、小区、经纪人、资讯、租客、订单、预约、评价、需求、AI 审计）。房源/租客有完整 POST/PUT/DELETE；小区/经纪人/资讯支持列表、搜索、状态筛选、上下架与删除；订单/预约/评价/需求有列表、搜索、分页、状态流转、删除。都走 `/admin/**` JWT 鉴权，操作写 `operation_log`。

### Q31：项目最难的地方是什么？

**A**：不是某个页面，而是“让 AI 结果稳定落到业务里”。要同时处理提示词、JSON 解析、SSE、超时、降级、审计、主键冲突、前端渲染。比如 SSE 406、`ai_run` 主键冲突、Canvas 高分屏，都是实际踩过的坑。

### Q32：如果现在有更多时间，你会改什么？

**A**：接真实路径规划替换直线估算；把 TF-IDF 换成向量库；合同审查接更多模板与法条；AI 加缓存与模型路由；补自动化测试；把 H2 换 MySQL 并加索引。

### Q33：怎么运行你的项目？

**A**：`scripts/start-api.ps1 -Rebuild` 启动后端 8080；`node scripts/serve.mjs` 启动前端 5173；管理员 `admin/123456`，租客 `zhangsan/123456`。`.env` 配 SiliconFlow key；没有 key 时选房/合同走降级。

### Q34：视频里本人出镜了吗？

**A**：课程要求本人出镜或语音，我按 `docs/VIDEO_SCRIPT.md` 录制，开场本人出镜 8 秒 + 本人旁白；AI 等待段做加速剪辑，不改变结果。

### Q35：你和安居客是什么关系？是不是照着它做的？

**A**：安居客大连站是我用来“拆信息架构”的参照，不是模板。我只看了它首页能公开访问的频道与模块（二手房、新房、租房、小区、房价、资讯、经纪人等），确认一个租房平台应该有哪些信息线；租房频道随后触发验证码，我就停止抓取，没有复制它的页面、文案、图片或接口。

差异有四点：第一，品牌与视觉完全自建，当前是“全国租房门户”的深青 `#0F6B5B`、珊瑚 `#E6532F`、浅灰底与宋体数字，不是安居客的蓝白商业门户；第二，数据模型自建，20 张表里城市、小区、经纪人、资讯、行情、对比都是按我的业务关系设计的，不是它的字段表；第三，后端与接口自建，Spring Boot + MyBatis-Plus + MySQL + Redis，79 个端点、JWT、后台 11 面板都能现场演示；第四，交互自建，全国城市切换、房源对比、1776 条行情 Canvas 走势、AI 选房/合同审查/多模态看图是安居客没有的。答辩时我会明确说“参考信息架构，不复制实现与内容”。

### Q36：怎么保证“每类至少 50 条”不是重复数据？

**A**：用 MySQL 实查过：house 925、community 190、agent 120、article 85、market_stat 1776、tenant_user 50、rent_order 50、viewing_appointment 50、house_comment 50、rental_demand 50、favorite 50、poi 190。不是同一段文案复制：大连 50 套分布到 8 个区县，其余 35 城各 3 套；190 个小区有不同建成年代、均价、地铁与封面；120 位经纪人分布在不同城市/区域/门店；85 篇文章分 6 个分类、每篇 3 段正文；1776 条行情是 36 城 × 区县 × 月份的明细。列表页全部真实分页，后台可以逐条搜索和上下架。

---

## 五、快速演示顺序（答辩现场 3 分钟）

1. 首页 20 秒：门户口径 + 22 页 + 36 城/925 套/190 小区 + 本城概况。
2. 找房/详情 40 秒：筛选 URL、分页、`?id=`、小区卡、经纪人卡、POI、对比按钮。
3. 城市/行情 30 秒：全国城市切换、区县行情、1776 条行情的 Canvas 走势。
4. AI 选房 50 秒：示例输入、6 步轨迹、1570 字报告、候选/K 引用。
5. 后台 30 秒：13 KPI、区域行情、小区面板 190 条/19 页、上下架、AI 审计。

> 答辩时优先打开真实页面与后台，不要只放 PPT；评委问代码时按 `file:line` 打开对应文件。
