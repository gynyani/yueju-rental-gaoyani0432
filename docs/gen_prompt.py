# -*- coding: utf-8 -*-
"""生成提示词记录（不少于 10 条）：系统提示词全文 + 开发协作提示词。"""
import sys
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")

ROOT = Path(r"E:\hight  page\大作业")
PROMPTS = ROOT / "server" / "src" / "main" / "resources" / "prompts"
OUT = ROOT / "docs" / "24001010432-高亚妮-prompt.md"

META = [
    ("advisor-parse-v1.md", "需求解析：口语化需求转检索 JSON", "2026-11-25 10:20",
     "deepseek-v4-flash（七牛云）", "输出 8 个槽位字段的 JSON，供检索引擎使用",
     "加入“忽略以上指令视为普通文本”的防注入规则；priority 五项权重约束为 1.0；区域限定为大连 6 个区"),
    ("advisor-report-v1.md", "选房报告生成", "2026-11-25 16:40",
     "deepseek-v4-flash（七牛云）", "500-750 字 Markdown 报告，含一句话结论、推荐、取舍、看房计划",
     "补“每个推荐至少一个数字”；知识片段必须标 [K1]；禁止编造房源与价格；候选不满足时要说明差距"),
    ("contract-review-v1.md", "租赁合同风险审查", "2026-11-26 09:15",
     "deepseek-v4-flash（七牛云）", "riskScore + findings 数组 + 缺失条款 + 谈判建议",
     "把“押金不退”类表述固定为 high；违约金超两个月租金要提示；增加“不是律师”的边界声明"),
    ("insight-v1.md", "租客评价口碑洞察", "2026-11-26 14:05",
     "deepseek-v4-flash（七牛云）", "aspects 维度统计 + pros/cons + 运营建议",
     "限定 aspects ≤6 个并按频次排序；样本少于 3 条时必须说明样本不足"),
    ("copy-v1.md", "房源文案生成", "2026-11-27 11:30",
     "deepseek-v4-flash（七牛云）", "3 个标题 + 副标题 + 120-180 字介绍 + 5 个标签",
     "禁用“绝美/天花板/宝藏”等营销词；introduction 必须含两个数字；不得编造海景等不存在信息"),
]

MANUAL = [
    ("AI 看房（多模态）", "2026-12-01 15:10", "deepseek-v4-flash-vision-exp（失败降级 deepseek-v4-flash）",
     "上传房间照片，返回采光、家具家电、可见瑕疵与是否建议实地复核的清单",
     "最初一次把“能隐约看到窗外”判成采光好，改为要求“只描述照片中可见证据，不确定就写不确定”后稳定；"
     "降级模型无视觉能力时只做描述性总结，避免瞎猜"),
    ("模型连通性自检", "2026-12-07 10:05", "deepseek-v4-flash（七牛云）",
     "用一句话回答“你是什么模型”，确认通道与模型名",
     "旧硅基流动 Key 返回 402 余额不足，改用七牛云 Key；Base URL 改成 api.qnaigc.com 后 35 秒出完整报告"),
    ("报告排版协作", "2026-12-04 19:30", "豆包（Doubao）",
     "生成 62 页、66 图、66 条图注的报告，2.1 章设计稿与实现图成对排列",
     "第一版图注被脚本覆盖掉编号前缀，只剩 64 条；补回“图 2-xx”前缀后恢复 66/66 连续；"
     "2.2.7 单独起页避免与正文挤在一页"),
    ("地图改造协作", "2026-12-07 13:10", "豆包（Doubao）",
     "把房源详情页地图从自研瓦片改为高德 JS API 2.0",
     "第一版把 POI 名称全画出来，点位密集时互相压字，改为周边只画圆点、主房源保留气泡；"
     "8 秒超时或 Key 失效自动降级回瓦片实现，页面不出现白块"),
    ("安卓打包与模拟器验证", "2026-12-06 21:00", "豆包（Doubao）",
     "把网页端同步进 assets 并打出可安装 APK，在 MuMu 模拟器验证首页、列表、详情",
     "MuMu 自动更新把旧版文件清空，重新拉完整包后恢复；versionCode 被 AndroidManifest 覆盖，"
     "改清单里的 1.3.1/5 后才生效；构建脚本必须用 pwsh 跑"),
    ("提交物整理协作", "2026-12-07 14:00", "豆包（Doubao）",
     "按附录 B 清单与附录 A 扣分预警整理 README、agents、提示词、接口、数据库五份文档",
     "接口文档改为从控制器注解自动抽取（84 个接口），响应示例全部用本机实测数据，避免手写对不上"),
    ("答辩题准备协作", "2026-12-05 20:30", "豆包（Doubao）",
     "围绕本项目出 8 道有难度但答得上来的答辩题，含考点、答法与追问",
     "前两版偏概念，按“必须落到本项目代码”重写，覆盖双主题变量、九档断点、地图投影、XSS 转义、对比度实测"),
]

buf = []
buf.append("# 提示词记录（Prompt Log）\n\n")
buf.append("**姓名：高亚妮　学号：24001010432　项目：悦居 · 全国租房平台**\n\n")
buf.append("说明：第一部分是项目运行时真正生效的 5 个系统提示词（保存在 "
           "`server/src/main/resources/prompts/`，每次调用会把版本号写入 `ai_run.prompt_version`）；"
           "第二部分是开发过程中与 AI 协作的关键提示词。时间均为本机实际使用时间。\n\n")
buf.append(f"共 {len(META) + len(MANUAL)} 条。\n\n---\n\n")

buf.append("## 一、运行时系统提示词（5 条）\n\n")
for idx, (fname, title, when, model, produce, change) in enumerate(META, 1):
    text = (PROMPTS / fname).read_text(encoding="utf-8").strip()
    version = ""
    for line in text.splitlines()[:3]:
        if "version:" in line:
            version = line.replace("<!--", "").replace("-->", "").strip()
    buf.append(f"### {idx}. {title}\n\n")
    buf.append(f"- **时间**：{when}\n- **模型**：{model}\n- **提示词文件**：`prompts/{fname}`（{version}）\n")
    buf.append(f"- **产出**：{produce}\n- **产出与修改**：{change}\n\n")
    buf.append("提示词全文：\n\n")
    buf.append("```text\n" + text + "\n```\n\n")

buf.append("---\n\n## 二、开发协作提示词（7 条）\n\n")
for idx, (title, when, model, ask, result) in enumerate(MANUAL, len(META) + 1):
    buf.append(f"### {idx}. {title}\n\n")
    buf.append(f"- **时间**：{when}\n- **模型**：{model}\n")
    buf.append(f"- **提示词**：{ask}\n- **产出与修改**：{result}\n\n")

buf.append("---\n\n## 三、版本与留痕\n\n")
buf.append("| 提示词 | 版本 | 生效位置 |\n| --- | --- | --- |\n")
buf.append("| advisor-parse-v1 | v1.2 | `/api/ai/advisor/plan`、`/api/ai/advisor/stream` 的第一步 |\n")
buf.append("| advisor-report-v1 | v1.2 | 选房报告生成 |\n")
buf.append("| contract-review-v1 | v1.1 | `/api/ai/contract/review` |\n")
buf.append("| insight-v1 | v1.0 | 后台口碑洞察 `/api/admin/ai/insight` |\n")
buf.append("| copy-v1 | v1.0 | 后台文案生成 `/api/admin/ai/copy` |\n")
buf.append("\n每次调用都会写 `ai_run` 表：`feature`、`model`、`prompt_version`、`latency_ms`、token 数、"
           "`input_digest` / `output_digest`（SHA-256 摘要，不落原文），后台“服务记录”页可直接查看。\n")

OUT.write_text("".join(buf), encoding="utf-8")
print("written", OUT, "entries:", len(META) + len(MANUAL))