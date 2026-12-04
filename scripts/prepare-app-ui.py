from pathlib import Path
import shutil

ROOT = Path(r"E:\hight  page\大作业")
WEB = ROOT / "web"
APP = ROOT / "android" / "app" / "src" / "main" / "assets" / "web"
UI = ROOT / "android" / "app-ui"

# 先同步桌面网页的最新业务代码，再叠加 APP 专用文案与样式。
APP.mkdir(parents=True, exist_ok=True)
for source in WEB.glob("*.html"):
    shutil.copy2(source, APP / source.name)
for folder in ("css", "js"):
    (APP / folder).mkdir(exist_ok=True)
    for source in (WEB / folder).glob(f"*.{folder}"):
        shutil.copy2(source, APP / folder / source.name)

shutil.copy2(UI / "welcome.html", APP / "welcome.html")
shutil.copy2(UI / "app-friendly.css", APP / "css" / "app-friendly.css")
shutil.copy2(UI / "app-friendly.js", APP / "js" / "app-friendly.js")

COMMON = [
    ("全国 36 城租房演示平台。房源、小区、经纪人与行情数据为课程演示数据；图片来自 Wikimedia Commons 与公开网络示意图，仅用于课程展示。",
     "全国 36 城租房服务，房源、小区、经纪人与行情信息集中整理，帮助你更安心地找到合适的家。"),
    ("全国 36 城租房演示平台。城市封面来自 Wikimedia Commons，房源图逐套独立编号。",
     "全国 36 城租房服务，每套房源都有独立照片，慢慢挑选适合自己的家。"),
    ("AI 选房顾问是《高级网页设计 I》大作业的 LLM 核心功能之一，调用链与提示词版本均可在后台与文档中复核。",
     "选房顾问会结合预算、通勤和居住偏好整理建议，帮助你更清楚地比较每一套房。"),
    ("多模态看房演示：Qwen3-Omni 主模型，Qwen3-VL 降级备选。网页与安卓 APP 共用同一套后端接口。",
     "上传房间照片，了解采光、家具与明显瑕疵，为实地看房提前做准备。"),
    ("AI 选房顾问", "选房顾问"),
    ("AI 选房", "帮你选房"),
    ("AI 合同审查", "合同检查"),
    ("合同风险审查", "合同风险检查"),
    ("合同审查", "合同检查"),
    ("AI 运营审计", "服务记录"),
    ("AI 运行审计", "服务记录"),
    ("AI 审计", "服务记录"),
    ("AI 调用", "分析次数"),
    ("AI 用量", "服务用量"),
    ("AI 能力", "实用工具"),
    ("AI 看房", "照片看房"),
    ("AI 顾问", "选房顾问"),
    ("让 AI 帮我选", "帮我挑一挑"),
    ("让 AI 比较同类房源", "比较同类房源"),
    ("用 AI 对比这套房", "对比这套房"),
    ("让 AI 帮你排优先级", "帮你排好优先级"),
    ("让 AI 帮你找替代方案", "帮你找替代方案"),
    ("让模型再看一遍图", "看看照片细节"),
    ("多模态看房", "照片看房"),
    ("多模态接口", "照片分析服务"),
    ("多模态模型", "照片分析服务"),
    ("多模态", "照片"),
    ("Qwen3-Omni", "照片分析"),
    ("Qwen3-VL", "备用分析"),
    ("DeepSeek-V4-Flash", "选房顾问"),
    ("大模型", "分析服务"),
    ("模型", "分析"),
    ("Agent Trace", "选房进度"),
    ("Agent", "选房顾问"),
    ("RAG · 15 个本地知识片段", "参考本地租房知识"),
    ("RAG", "知识参考"),
    ("SSE 流式", "逐步生成"),
    ("流式", "逐步"),
    ("MULTIMODAL · 照片分析", "ROOM PHOTO"),
    ("How it works", "推荐方式"),
    ("这套 选房顾问 的边界", "推荐是如何产生的"),
    ("这套 Agent 的边界", "推荐是如何产生的"),
    ("演示账号", "快捷登录"),
    ("演示项目说明", "用户服务说明"),
    ("课程演示项目", "悦居租房 · 找个喜欢的小家"),
    ("课程演示数据", "平台参考数据"),
    ("仅作课程演示", "租金仅供参考"),
    ("真机演示", "真机使用"),
    ("演示", ""),
    ("示例合同", "合同范本"),
    ("样例一", "照片一"),
    ("样例二", "照片二"),
    ("样例三", "照片三"),
    ("课程信息", "关于悦居"),
    ("高级网页设计 I", "全国租房服务"),
    ("Web 架构技术", "在线预约与收藏"),
    ("高亚妮 · 24001010432", "悦居 · 用心找家"),
    ("2026-2027 第 1 学期", "随时看房，慢慢选择"),
    ("HTML5 / CSS3 / 原生 JS · Spring Boot · MyBatis-Plus · MySQL · Redis · 照片分析", "认真找房，安心入住"),
    ("原生 HTML / CSS / JavaScript", "认真找房，安心入住"),
    ("照片只用于本次分析；后端记录分析、耗时与输入摘要，不保存原图。", "照片仅用于本次看房分析，不会保存原图，请放心上传。"),
    ("提交后会调用真实分析服务接口。首次响应可能需要 3-10 秒，逐步内容会逐段出现。", "提交后通常几秒就能得到推荐，请稍等片刻。"),
    ("大分析服务负责理解自然语言和写报告；房源评分、通勤分钟数、租金估算由确定性规则与真实数据计算。报告中的手机号与证件号会经过守卫脱敏，引用的房源必须出现在候选集合中。",
     "顾问负责理解你的需求并整理建议；房源评分、通勤时间和租金都根据平台数据计算。联系方式等隐私信息会被保护，推荐房源均来自当前候选列表。"),
    ("分析服务负责理解自然语言和写报告；房源评分、通勤分钟数、租金估算由确定性规则与真实数据计算。报告中的手机号与证件号会经过守卫脱敏，引用的房源必须出现在候选集合中。",
     "顾问负责理解你的需求并整理建议；房源评分、通勤时间和租金都根据平台数据计算。联系方式等隐私信息会被保护，推荐房源均来自当前候选列表。"),
    ("等待一次真实的推理", "填写条件后，这里会整理推荐结果"),
    ("等待一次真实的分析", "填写条件后，这里会整理推荐结果"),
    ("真实的分析", "选房条件"),
    ("推理", "分析"),
    ("查看 AI 服务记录", "查看服务记录"),
    ("AI 服务记录", "服务记录"),
    ("输入预算、通勤地点和入住时间，系统先筛选候选房源，再给出推荐理由和通勤说明；解析、召回、计算和生成过程会分步显示。",
     "说说你的预算、上班地点和入住时间，我会把合适的房源和推荐理由一起整理好。"),
    ("按区县、租金、户型、地铁和装修筛选。筛选条件会写入网址，复制给同学也能还原同一组结果；数据来自后端数据库，切换城市后只显示本城房源。",
     "按区域、租金、户型和地铁慢慢筛选，找到更贴合你生活习惯的那一间。"),
    ("一次上传，返回房间类型、采光、家具与明显瑕疵；结果只作看房参考，结构安全和费用条款仍需现场确认。网页与安卓 APP 共用同一个 照片分析 接口。",
     "上传照片就能了解采光、家具和明显瑕疵，为实地看房提前做准备。结果仅供参考，重要细节记得现场确认。"),
    ("密码使用 BCrypt 存储，登录态使用 JWT；后台接口会校验角色。", "登录信息仅用于同步你的收藏、预约和租房订单。"),
    ("注册接口会校验图形验证码；密码与验证码都不会以明文写入数据库。", "注册即可保存你的收藏、预约和租房需求。"),
    ("租客账号 · 登录态由 JWT 保持", "租客账号 · 收藏与预约都在这里"),
    ("密码使用 BCrypt 加密存储，修改后当前 token 仍可继续使用。", "修改密码后，请使用新密码重新登录。"),
    ("运行审计", "推荐有依据"),
    ("由文本解析", "根据描述判断"),
    ("输入需求后，这里会显示解析、召回、工具、知识参考、生成与守卫。", "输入需求后，这里会一步步展示挑选过程。"),
    ("接入 照片分析 照片分析服务：上传房间照片可识别采光、户型和明显缺陷；也可以输入预算与通勤地点，生成带理由的看房清单。网页和安卓 APP 使用同一个分析与同一套接口。",
     "上传房间照片，可以提前了解采光、户型和明显瑕疵；也可以输入预算与通勤地点，整理一份带推荐理由的看房清单。"),
    ("网页与安卓 APP 共用同一个 照片分析 接口。", "上传前请确认照片清晰、不包含他人隐私。"),
    ("AI", ""),
]

JS = [
    ("需求结构化", "理解你的需求"),
    ("候选召回 · house_search", "筛选合适房源"),
    ("工具执行 · commute / rent_estimate", "计算通勤与租金"),
    ("本地知识召回 · TF-IDF", "参考租房知识"),
    ("报告生成 · 大模型流式", "整理推荐建议"),
    ("报告生成 · 分析服务逐步", "整理推荐建议"),
    ("安全守卫 · PII / 引用校验", "检查隐私与信息"),
    ("正在连接 Agent…", "正在整理选房建议…"),
    ("正在连接 选房顾问…", "正在整理选房建议…"),
    ("Agent 执行中", "正在为你挑选"),
    ("选房顾问 执行中", "正在为你挑选"),
    ("正在调用分析…", "正在比较房源…"),
    ("AI 服务暂时不可用", "选房服务暂时不可用"),
    ("服务 服务暂时不可用", "选房服务暂时不可用"),
    ("无法连接 AI 服务，请确认后端已启动", "暂时连不上服务，请确认后端已经启动"),
    ("AI 服务请求失败", "服务请求没有完成"),
    ("AI 服务异常", "服务暂时开小差"),
    ("分析读取中…", "正在仔细看照片…"),
    ("多模态接口调用失败", "照片分析暂时没有完成"),
    ("照片分析服务调用失败", "照片分析暂时没有完成"),
    ("分析置信度", "结果参考度"),
    ("规则 + 分析", "双重检查"),
    ("分析识别", "细致检查"),
    ("快捷登录账号已填入，点击登录即可", "账号已填入，点击登录即可"),
    ("快捷登录已填入，点击登录即可", "账号已填入，点击登录即可"),
    ("请先阅读并同意用户服务说明", "请先阅读并同意用户服务说明"),
]

for path in list(APP.glob("*.html")) + list((APP / "js").glob("*.js")):
    if path.name == "app-friendly.js":
        continue
    text = path.read_text(encoding="utf-8")
    for old, new in COMMON:
        text = text.replace(old, new)
    if path.suffix == ".js":
        for old, new in JS:
            text = text.replace(old, new)
    if path.name == "advisor.js":
        # 内部 running/done 状态保持原值，只把用户看到的步骤状态翻译成中文。
        text = text.replace("mode === 'running' ? 'var(--coral)'", "mode === 'running' ? 'var(--coral)'")
        text = text.replace("(isDone ? 'done' : isRunning ? 'running' : 'queued')", "(isDone ? '完成' : isRunning ? '进行中' : '等待中')")
        text = text.replace("node.querySelector('.yj-step__title span').textContent = 'done';", "node.querySelector('.yj-step__title span').textContent = '完成';")
        text = text.replace("nextNode.querySelector('.yj-step__title span').textContent = 'running';", "nextNode.querySelector('.yj-step__title span').textContent = '进行中';")
        text = text.replace("$('#advisorModel').textContent = info.model || '选房顾问';", "$('#advisorModel').textContent = '选房顾问';")
        text = text.replace("setStatus('分析未配置，将走本地降级', 'error');", "setStatus('当前使用本地推荐规则', 'error');")
        start = text.index("    const items = [", text.index("function renderMeta"))
        end = text.index("    ];", start) + len("    ];")
        text = text[:start] + "    const items = [\n      ['响应时间', (meta.latencyMs || 0) + 'ms'],\n      ['推荐房源', (result.candidates || []).length + ' 套']\n    ];" + text[end:]
    if path.name == "vision.js":
        text = text.replace("(payload.model || '照片分析') + (payload.latencyMs ? ' · ' + payload.latencyMs + 'ms' : '')", "'照片分析完成'")
        text = text.replace("      (payload.usage ? '<p class=\"yj-vision-note\">tokens：' + (payload.usage.totalTokens || 0) +\n        ' · 分析：' + esc(payload.model || '') + '</p>' : '');", "      '';")
        text = text.replace("        $('#visionModel').textContent = info.visionModel;", "        $('#visionModel').textContent = '照片分析';")
    if path.suffix == ".html" and path.name != "welcome.html":
        if 'css/app-friendly.css' not in text:
            text = text.replace("</head>", '  <link rel="stylesheet" href="css/app-friendly.css">\n</head>')
        if 'js/app-friendly.js' not in text:
            text = text.replace("</body>", '  <script src="js/app-friendly.js"></script>\n</body>')
    path.write_text(text, encoding="utf-8")

print(f"APP UI synced: {len(list(APP.glob('*.html')))} HTML pages")
