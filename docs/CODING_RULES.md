# 悦居 · 编码规范（Coding Rules）

> 姓名：高亚妮｜学号：24001010432｜时间：2026-11-25
> 课程评分项“项目规范与命名”落点：本文件 + `.editorconfig` + 所有源码文件头 + 统一命名。

---

## 1. 文件与目录

- 目录、文件全部使用英文短名，单词之间用 `-`：`ai-advisor.html`、`house-detail`、`admin.css`。
- 页面文件放 `web/` 根；样式放 `web/css/`；脚本放 `web/js/`；图片放 `web/assets/images/`。
- 后端按层分包：`controller / service / repository / model / dto / config / common / util / ai`。
- 资源文件放 `server/src/main/resources/`：`db/`、`prompts/`、`knowledge/`。
- 不提交 `target/`、`data/`、`logs/`、`uploads/`、`.env`、IDE 配置。

## 2. 文件头

所有手写源码文件（Java / JS / CSS / HTML / SQL / MD / PS1 / MJS）头部包含：

```text
姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
```

- Java 使用块注释，CSS/JS 使用块注释，HTML 使用 `<!-- -->`，SQL 使用 `--`。
- 文件头第二行写该文件职责，例如 `base.css：设计变量、重置、排版`。
- 不把文件头塞进压缩后的第三方库；本项目没有第三方前端库。

## 3. HTML

- 每个页面必须有 `<!DOCTYPE html>`、`lang="zh-CN"`、`<meta charset="UTF-8">`、viewport。
- 语义标签优先：`header/nav/main/section/article/footer`；不整页 `div`。
- 图片必须 `alt`；装饰图 `alt=""`；按钮用 `<button type="button">`，提交用 `type="submit"`。
- 表单控件必须有 `label for` 或 `aria-label`；必填加 `required`。
- `id` 用 camelCase；`data-*` 用 kebab-case（`data-example`、`data-login-role`）。

## 4. CSS

- 设计令牌统一在 `base.css :root`；页面不写死颜色，除非是一次性图表色。
- 布局/结构类前缀 `gao_`：`gao_nav`、`gao_hero`、`gao_candidate`。
- 通用组件前缀 `yj-`：`.yj-btn`、`.yj-card`、`.yj-field`、`.yj-badge`。
- 命名采用 `block__element--modifier`：`.gao_candidate__score`、`.yj-btn--primary`。
- 属性顺序：定位 → 盒模型 → 排版 → 视觉 → 动画；不追求机械字母序。
- 媒体查询按桌面→平板→手机；断点固定 `1200/1080/820/720/640`。
- 动画必须写清 `transition/animation` 时长与缓动；统一 `--ease`。
- 禁止 `!important`，除非覆盖第三方（本项目无第三方）。

## 5. JavaScript

- 每个页面一个 IIFE，挂到 `window.YJ` 命名空间；不污染全局。
- 变量/函数 camelCase；常量 UPPER_SNAKE；构造函数 PascalCase。
- DOM 查询统一 `const $ = selector => document.querySelector(selector)`；重复查询缓存。
- 事件用 `addEventListener`；不在 HTML 写 `onclick`。
- 异步统一 `async/await`；请求走 `YJ.api.request`，不散落 `fetch`。
- 用户输入渲染前必须 `YJ.ui.escapeHtml`；URL 参数用 `URLSearchParams`。
- 金额、日期、评分分别用 `YJ.ui.money/formatDate/stars`，不各写一套。
- 错误用 `try/catch` + `YJ.ui.toast`，不吞异常；控制台不输出敏感信息。

## 6. Java

- 包名 `com.yueju.<layer>`；类名 PascalCase；方法/变量 camelCase；常量 UPPER_SNAKE。
- Controller 只做参数接收、校验、调用 Service、返回 `Result`；不写 SQL。
- Repository 只做数据访问；复杂查询用 `NamedParameterJdbcTemplate`，禁止字符串拼 SQL。
- Service 承担业务规则（金额重算、状态校验、权限判断）。
- DTO 使用 Bean Validation 注解；实体不直接暴露密码字段给前端。
- 异常统一 `BusinessException` + `GlobalExceptionHandler`；不把堆栈返回前端。
- 所有新增/修改/删除写 `operation_log`；AI 调用写 `ai_run`。

## 7. 数据库命名

- 表名 snake_case 单数：`house`、`rent_order`、`viewing_appointment`。
- 字段 snake_case：`monthly_rent`、`create_time`、`is_show`。
- 主键统一 `id`；外键 `user_id/house_id/type_id`；布尔用 `status/is_show/featured`。
- 枚举值在文档中写字典，不靠“魔法数字”。
- 种子数据用 `MERGE INTO ... KEY(id)`，保证重复启动幂等。

## 8. 接口规范

- 统一 `Result<T>`：`code/message/data/timestamp`。
- 分页统一 `PageResult<T>`：`total/pageNum/pageSize/pages/list`。
- REST 风格：查询 GET、新增 POST、修改 PUT、删除 DELETE；路径用复数资源名。
- 鉴权：`Authorization: Bearer <JWT>`；后台接口统一 `/admin/**` 拦截。
- 错误码：200/400/401/403/500；不自定义 200 内的“业务失败”。

## 9. Git 提交（课程要求 3 次以上）

建议使用 Conventional Commits：

```text
feat: 初始化悦居项目骨架与种子数据
feat(web): 完成首页/列表/详情与设计系统
feat(ai): 接入 DeepSeek 选房 Agent 与 SSE
fix(web): 修正 SSE Accept 头导致的 406
docs: 补齐设计规范、接口与数据库文档
test: 完成浏览器与接口验收
```

- 一次提交只做一类事；不把 `target/`、`data/`、`.env` 提交。
- 提交信息中文或英文均可，但同一仓库保持一致；本项目使用中文 + 类型前缀。

## 10. 代码审查清单

- [ ] 文件头有姓名/学号/时间
- [ ] 页面有 viewport / title / favicon
- [ ] 颜色来自 `:root` 令牌
- [ ] 新接口有 `Result` 包装与错误处理
- [ ] 新表有 schema + 种子 + 文档
- [ ] 新 AI 功能有 prompt 版本 + `ai_run` 落库
- [ ] 浏览器控制台无报错
- [ ] README/API/DB 文档同步

---

> 规范的目的不是“好看”，而是让另一个人能在 10 分钟内找到某个页面的样式、某个接口的 SQL、某次 AI 调用的提示词版本。
