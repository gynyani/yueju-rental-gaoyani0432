# 悦居 · JavaScript 效果与动画说明

> 姓名：高亚妮｜学号：24001010432｜时间：2026-11-27
> 课程要求：6 个左右实用 JS 交互 + 3 处左右动画；本项目实际实现 17 个交互、9 组动画。
> 说明：每个效果标注用途、触发方式、所在文件；动画标注触发条件、时长、缓动。

---

## 1. 交互效果总表

| # | 效果 | 触发 | 用途 | 文件 |
|---|---|---|---|---|
| 1 | 房源筛选 / 关键词搜索 | 点击标签、选择下拉、回车 | 区域/户型/租金/地铁/标签组合筛选；条件写入 URL | `houses.js` |
| 2 | 分页 | 点击页码/上一页/下一页 | 服务端分页，保持筛选条件 | `ui.js` `houses.js` |
| 3 | 收藏切换 | 点击心形按钮 | 游客存 localStorage；登录后调 API；跨页同步 | `ui.js` |
| 4 | 表单校验 + 图形验证码 | 提交登录/注册/预约/订单 | 原生约束 + JS 自定义提示；验证码刷新 | `auth.js` `house.js` |
| 5 | 房源画廊切换 | 点击缩略图 / 左右箭头 | 主图切换、计数、当前缩略图高亮 | `house.js` |
| 6 | 个人中心 Tab | 点击“订单/看房/评价/设置” | 切换面板，更新 `aria-selected`，按需加载 | `me.js` |
| 7 | 弹窗确认 | 点击删除/取消订单/退出 | Promise 化确认框；Esc、遮罩关闭 | `ui.js` |
| 8 | SSE 流式报告 | 点击“开始分析” | 逐步展示 Agent 轨迹，逐字输出报告 | `advisor.js` `api.js` |
| 9 | 合同条款展开 | 点击风险条 | `max-height` 展开原文、理由、建议 | `contract.js` |
| 10 | Canvas 图表 | 进入仪表盘 / 刷新 | 折线、环形、区域条形、AI 用量由接口真实数据绘制 | `admin.js` |
| 11 | 租金计算器 | 修改租期/押金规则 | 实时计算押金与总支出 | `house.js` |
| 12 | 后台搜索 / 分页 / CRUD | 输入、翻页、打开弹窗、保存、分类管理 | 10 类实体的列表、搜索、分页；房源、租客、分类为完整 CRUD，小区/经纪人/内容支持上下架与删除，订单/预约/评价/需求为状态流转与删除 | `admin.js` |
| 13 | 导航收缩 / 移动端菜单 | 滚动 >12px / 点击汉堡 | 76→62px，移动端展开菜单 | `ui.js` |
| 14 | 滚动揭示 / 数字滚动 | 进入视口 12% | 内容淡入上移；KPI 数字递增 | `ui.js` |
| 15 | 房源对比 | 点击卡片/详情“对比”、底部对比条 | 最多 4 套，写 `localStorage`；对比页逐项差异高亮 | `ui.js` `catalog.js` |
| 16 | 小区/经纪人/资讯筛选与分页 | 点击区域 chip、分类、搜索、翻页 | 三组列表共用分页组件；条件写入 URL，详情可返回 | `catalog.js` |
| 17 | 行情区域切换与 Canvas 走势 | 点击区域行 / 切换全市 | 区域指标、排行与 12 月走势重绘 | `catalog.js` |

---

## 2. 关键交互的实现说明

### 2.1 筛选与搜索（`houses.js`）

```js
function readUrl() {
  const q = new URLSearchParams(location.search);
  state.district = q.get('district') || '';
  state.roomCount = q.get('roomCount') || '';
  state.minRent = q.get('minRent') || '';
  state.maxRent = q.get('maxRent') || '';
  state.sort = q.get('sort') || 'latest';
  state.pageNum = Number(q.get('pageNum') || 1);
}

function writeUrl() {
  const params = new URLSearchParams();
  if (state.keyword) params.set('keyword', state.keyword);
  if (state.district) params.set('district', state.district);
  // ... roomCount / minRent / maxRent / metro / tag / sort / pageNum
  history.replaceState(null, '', 'houses.html?' + params.toString());
}
```

- 触发：区域/户型/租金 chip 点击；地铁/标签 select 变更；关键词回车；排序变更。
- 行为：`writeUrl()` 同步地址栏，`load(1)` 重新请求 `/portal/houses`，渲染前先插入骨架卡。
- 价值：刷新、复制链接、从详情返回都保留筛选状态；不是“前端假过滤”。

### 2.2 分页（`ui.js` + `houses.js`）

```js
function pagination(total, pageNum, pageSize, onChange) {
  const pages = Math.max(1, Math.ceil(total / pageSize));
  // 生成上一页、页码、下一页；当前页禁用
}
```

- 触发：点击页码/上一页/下一页。
- 行为：`load(page)` 请求后端 `pageNum`，返回 `total/pages/list`；页码重新渲染。
- 价值：925 套房源按 9 条/页分成 103 页；后台表格按 10 条/页。

### 2.3 收藏（`ui.js`）

```js
async function toggleFavorite(id, button) {
  if (!YJ.api.token()) {
    const ids = guestFavs();
    const next = ids.includes(String(id)) ? ids.filter(x => x !== String(id)) : ids.concat(String(id));
    saveGuestFavs(next);
  } else {
    const fav = await YJ.api.request('/favorites', { method: 'POST', body: { houseId: id } });
    // 或 DELETE /favorites/{id}
  }
  document.dispatchEvent(new CustomEvent('yj:favorite', { detail: { id, favorite } }));
}
```

- 触发：点击卡片/详情页心形按钮。
- 行为：游客写入 `localStorage`；登录后调后端；`yj:favorite` 事件让列表/详情/收藏页同步。
- 价值：未登录也能体验收藏；登录后数据落到 `favorite` 表。

### 2.4 表单校验 + 验证码（`auth.js`、`house.js`）

- 登录：用户名非空、密码 ≥6；角色切换时按钮与提示同步。
- 注册：用户名 4–20 位字母/数字/下划线；密码 6–20；手机号 `1[3-9]\d{9}`；昵称 ≤20；验证码必填。
- 预约：称呼、手机号、日期、时段必填；日期最早明天。
- 订单：起租日、租期 1–24 个月；金额由后端重算。
- 验证码：`refreshCaptcha()` 调 `/auth/captcha`，把 `data:image/svg+xml;base64,...` 赋给 `<img>`；点击“换一张”重新获取，不清空其他字段。
- 错误提示：字段下方 12px 文案 + `aria-live="polite"`；不弹 `alert`。

### 2.5 房源画廊（`house.js`）

```js
function switchGallery(index) {
  const images = state.gallery;
  const next = (index + images.length) % images.length;
  $('#galleryMain').src = images[next];
  $('#galleryCount').textContent = (next + 1) + ' / ' + images.length;
  // 缩略图 active 类切换
}
```

- 触发：点击缩略图、左右箭头。
- 行为：循环切换，更新计数与当前缩略图；主图 `loading=eager`。
- 价值：详情页多图不跳页，保持上下文。

### 2.6 个人中心 Tab（`me.js`）

- 触发：点击“租房订单 / 看房预约 / 我的评价 / 账号设置”。
- 行为：隐藏其他面板，更新 Tab `aria-selected` 与下划线；订单/看房/评价分别调 `/orders/my`、`/viewings/my`、`/comments/my`。
- 价值：一个页面承载 4 类个人数据，减少跳转。

### 2.7 弹窗确认（`ui.js`）

```js
function confirmDialog({ title, message, confirmText, danger }) {
  return new Promise(resolve => {
    // 打开弹窗；确认 resolve(true)，取消/遮罩/Esc resolve(false)
  });
}
```

- 触发：删除房源、删除评价、取消订单、退出登录。
- 行为：Promise 化，调用方 `await`；危险操作按钮用 `--danger`；Esc 与遮罩可关闭。
- 价值：避免原生 `confirm()` 破坏视觉，也避免误删。

### 2.8 SSE 流式报告（`advisor.js` + `api.js`）

```js
const resp = await fetch(url, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', Accept: 'text/event-stream', Authorization: 'Bearer ' + token },
  body: JSON.stringify({ query, structured })
});
const reader = resp.body.getReader();
// 按 \n\n 分帧，解析 event/data
```

- 触发：点击“开始分析”。
- 行为：`step` 点亮轨迹，`token` 追加报告，`result` 渲染候选与知识，`done` 移除光标。
- 价值：30 秒左右的模型调用不再是“转圈等待”，用户能看到每一步在做什么。
- 易错点：请求头必须 `Accept: text/event-stream`；默认 `application/json` 会 406。

### 2.9 合同条款展开（`contract.js`）

- 触发：点击风险条标题。
- 行为：`max-height` 从 0 到内容高度（450ms）；箭头旋转 180°；再次点击收起。
- 价值：首屏只显示等级与标题，避免 6 条风险同时展开造成信息过载。

### 2.10 Canvas 图表（`admin.js`）

```js
function drawTrend(points) {
  const canvas = $('#trendCanvas');
  const ratio = window.devicePixelRatio || 1;
  canvas.width = Math.round(rect.width * ratio);
  canvas.height = Math.round(rect.height * ratio);
  ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
  // 网格、双折线（订单/预约）、日期标签
}

function drawDonut(items) {
  // 环形图：订单状态占比；中心显示总数
}
```

- 触发：进入仪表盘、点击刷新、窗口 resize。
- 数据：`/admin/overview` 的 `orderTrend/statusDistribution/districtDistribution/aiUsage`；其中趋势与状态环用 Canvas 绘制，区域与 AI 用量复用同一份接口数据渲染为 CSS 条形图。
- 价值：不引第三方图表库，Canvas 原生绘制；DPR 适配高分屏；颜色使用设计令牌。

### 2.11 租金计算器（`house.js`）

- 触发：修改租期（1–24 个月）、押金规则（押一付一/押一付三）。
- 行为：`monthlyRent * months + deposit` 实时显示；不请求后端。
- 价值：看房前先算清“第一次要带多少钱”。

### 2.12 后台搜索 / 分页 / CRUD（`admin.js`）

- 触发：搜索框回车、状态筛选、翻页、新增/编辑/删除、上下架。
- 行为：每个模块维护 `pageNum/pageSize/keyword/status`；表格渲染 + 分页；弹窗表单提交 `POST/PUT`；删除前 `confirmDialog`。
- 价值：10 类实体（房源、小区、经纪人、内容、租客、订单、预约、评价、需求、分类）均有真实列表、搜索、分页；房源、租客、分类为完整增删改查，小区/经纪人/内容可上下架，订单/预约/评价/需求按业务语义做状态流转与删除。

### 2.13 导航收缩 / 移动端菜单（`ui.js`）

- 触发：`scroll` 事件（passive）；移动端汉堡点击。
- 行为：滚动 >12px 给 `.gao_nav` 加 `.is-compact`；汉堡切换 `.is-open`。
- 价值：首屏后让出 14px 高度，移动端不挤占内容。

### 2.14 滚动揭示 / 数字滚动（`ui.js`）

- 触发：`IntersectionObserver`，元素进入视口 12%。
- 行为：`.reveal` 加 `.is-visible`；KPI 数字用 `requestAnimationFrame` 从 0 递增到目标值。
- 价值：首屏与数据区有节奏，不是一次性“刷”出来。

### 2.15 房源对比（`ui.js` + `catalog.js`）

- 触发：卡片/详情点击“对比”，底部对比条点击“开始对比/清空”。
- 行为：`COMPARE_KEY='yj_compare_v1'` 存本地数组，最多 4 套；`houseCard` 渲染时读取状态，按钮显示“加入/已选”；`compare.html?ids=` 拉 `/portal/compare`，表头为房源，行是租金、面积、户型、朝向、装修、电梯、小区、建成年代等，值不同时给浅色底。
- 价值：把“收藏”升级为“决策”，不登录也能试用；对比结果可分享 URL。

### 2.16 小区 / 经纪人 / 资讯筛选与分页（`catalog.js`）

- 触发：区域 chip、分类 chip、搜索框、排序、翻页。
- 行为：三组列表共用 `pagination()` 与 `bindPager()`；条件写 URL（`district/keyword/category/sort/pageNum`），返回列表时状态不丢；资讯首屏额外渲染一篇封面特稿，其余走列表。
- 价值：同一套分页心智覆盖三种内容，代码复用而不牺牲各自的信息重心。

### 2.17 行情区域切换与 Canvas 走势（`catalog.js`）

- 触发：点击区域排行行、切换全市/区域。
- 行为：`drawMarketTrend()` 按 devicePixelRatio 设置画布，柱为挂牌量、线为套均租金；区域切换后指标、排行高亮、走势一起重绘；`drawTrend()` 复用在小区详情 12 月租金。
- 价值：不引入图表库也能讲清“数据如何变成图形”，并保证 retina 下不糊。

---

## 3. 动画清单（课程要求 3 处，实际 9 组）

| # | 动画 | 触发 | 时长 | 缓动 | 文件 |
|---|---|---|---|---|---|
| A1 | 导航收缩 | 滚动 >12px | 350ms | `cubic-bezier(.2,.7,.2,1)` | `layout.css:15` |
| A2 | Hero 标题/副标题淡入上移 | 首屏加载 | 900ms，副标题延迟 180ms | 同上 | `layout.css:265/336` |
| A3 | 海景缓推 | 首屏常驻 | 18s alternate infinite | `ease-in-out` | `layout.css:236` |
| A4 | 滚动揭示 | 进入视口 12% | 700ms | `cubic-bezier(.2,.7,.2,1)` | `base.css:212` |
| A5 | 骨架微光 | 列表/后台加载 | 1.4s infinite | `ease-in-out` | `components.css:630` |
| A6 | 卡片悬浮 | hover 房源卡/按钮 | 300–350ms | 同上 | `components.css:395` |
| A7 | 弹窗进入 | 打开确认框 | 350ms | 同上 | `admin.css:243` / `components.css` |
| A8 | SSE 光标 | 流式输出 | 1.2s infinite | `steps(2)` | `components.css:1222` |
| A9 | 风险条展开 | 点击条款 | 450ms | 同上 | `components.css:1153` |

**约束**

- 同一屏最多两个主动画；列表逐个延迟 ≤60ms。
- 不用无限旋转 spinner 作为主要反馈，优先骨架屏。
- `prefers-reduced-motion: reduce` 下全部降为 0.01ms；见 `base.css`。
- 所有动画不改变布局尺寸（导航高度与折叠面板除外），避免抖动。

---

## 4. 验收方式

1. 打开 `houses.html`，选择“沙河口区 + 2000–3500”，观察 URL 变为 `?district=...&minRent=...`，列表刷新且出现骨架屏。
2. 点击任意卡片心形，未登录时收藏数变化；登录后刷新页面仍保留。
3. 打开 `house.html?id=1`，点击缩略图/箭头，主图与计数变化；修改租期，总价实时变化。
4. 打开 `ai-advisor.html`，点击“星海广场附近，一居，预算 2500”，观察 6 步轨迹依次点亮、报告逐字输出。
5. 打开 `admin.html`，切换模块，观察侧栏高亮与面板淡入；修改窗口宽度，图表按 DPR 重绘。
6. 打开 `me.html`，切换 4 个 Tab；点击“取消订单”，确认框出现，Esc 可关闭。
7. 打开 `communities.html`，点“高新园区”，观察 URL、计数与卡片同步；进入任一小区，12 月亮线图绘制；返回后筛选仍在。
8. 打开 `agents.html` 与 `articles.html`，分别切换区域/分类，翻到第 2 页；打开详情，确认面包屑可返回对应列表。
9. 打开 `market.html`，点击区域行，指标与走势重绘；打开 `compare.html?ids=1,2,3`，差异行有底色。
10. 打开 `admin.html?panel=communities`，搜索“桃源”，上下架一条小区，确认列表刷新。
11. 浏览器控制台应无 JS 报错；网络面板中 `/portal/houses`、`/portal/communities`、`/portal/market`、`/admin/overview` 等请求返回 200。

---

> JS 效果不是“炫技清单”，而是把租房流程中的不确定性逐个消除：筛选要有 URL、收藏要有回显、提交要有校验、AI 要能看到过程、后台要有确认。
