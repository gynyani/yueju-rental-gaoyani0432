from pathlib import Path
import re

ROOT = Path(r"E:\hight  page\大作业")
WEB = ROOT / "web"

FOOTER = '''<footer class="gao_footer">
    <div class="gao_footer__inner">
      <div class="gao_footer__brand">
        <a class="gao_brand" href="index.html"><span class="gao_brand__name">悦居<span class="gao_brand__en">YUEJU · CHINA</span></span></a>
        <p>全国 36 城租房服务，把房源、小区、行情和看房安排集中整理好，陪你安心找到合适的家。</p>
      </div>
      <div class="gao_footer__col">
        <h4>找房</h4>
        <a href="houses.html">全部房源</a><a href="cities.html">按城市找</a><a href="communities.html">看看小区</a><a href="compare.html">房源对比</a>
      </div>
      <div class="gao_footer__col">
        <h4>生活工具</h4>
        <a href="ai-advisor.html">帮你选房</a><a href="ai-contract.html">合同检查</a><a href="ai-vision.html">照片看房</a><a href="demand.html">提交求租需求</a>
      </div>
      <div class="gao_footer__col">
        <h4>关于悦居</h4>
        <a href="articles.html">租房资讯</a><a href="market.html">租金行情</a><a href="favorites.html">我的收藏</a><span>认真找房，安心入住</span>
      </div>
    </div>
    <div class="gao_footer__bottom"><span>© <span data-year>2026</span> 悦居 YUEJU · 找个喜欢的小家</span><span>把小日子，住成喜欢的样子</span></div>
  </footer>'''

footer_count = 0
for path in WEB.glob("*.html"):
    text = path.read_text(encoding="utf-8")
    text, count = re.subn(r'<footer class="gao_footer">[\s\S]*?</footer>', FOOTER, text)
    footer_count += count
    # 界面标题保持产品化，源码顶部注释继续保留作者与学号。
    text = re.sub(r'\s*(?:\||·)?\s*高亚妮\s*24001010432', '', text)
    if path.name in {"login.html", "register.html"}:
        text = text.replace('assets/images/auth-visual.jpg', 'assets/images/footer-community.png')
        text = re.sub(r'alt="[^"]*"', 'alt="绿树与花园环绕的温馨住宅"', text, count=1)
    if path.name == "admin.html":
        text = text.replace('全国租房服务 · 2026-11-25<br>\n        Spring Boot 2.6 + MyBatis-Plus + MySQL + Redis',
                            '全国租房服务<br>\n        把每一次看房都安排妥帖')
        text = text.replace('每一次分析服务调用都落库，记录分析、token、耗时与状态。',
                            '集中查看各项服务的使用次数、响应时间与完成状态。')
        text = text.replace('最近 8 次 /ai 与 /admin/ai 调用', '最近 8 次服务记录')
        text = text.replace('知识参考 知识库', '租房知识参考')
        text = text.replace('大连租房 FAQ 被切分为向量化文本块，检索命中后会把来源写进报告。',
                            '选房建议会参考已整理的租房知识，让每一条建议更贴近日常找房需求。')
        text = text.replace('评价 → 结构化优缺点 + 运营建议', '从真实评价里整理优点、问题与改进建议')
    path.write_text(text, encoding="utf-8")

# 恢复早期批量文字替换误伤的内部标识；只改标识，不动接口字段和业务值。
identifier_fixes = {
    'STO知识参考E_KEY': 'STORAGE_KEY',
    'init选房顾问s': 'initAgents',
    'init选房顾问Detail': 'initAgentDetail',
    'render选房顾问': 'renderAgent',
    'load选房顾问s': 'loadAgents',
}
for path in (WEB / "js").glob("*.js"):
    text = path.read_text(encoding="utf-8")
    for old, new in identifier_fixes.items():
        text = text.replace(old, new)
    text = text.replace('选房 选房顾问', '选房顾问')
    text = text.replace('选房顾问 Profile', '经纪人档案')
    text = text.replace('Your 选房顾问', '专属经纪人')
    if path.name == 'admin.js':
        replacements = {
            'token 与平均延迟来自 ai_run 审计表': '按功能查看服务次数与平均响应时间',
            "runs + ' 次 / ' + money(tokens) + ' tk'": "runs + ' 次'",
            "'<span>' + money(tokens) + ' tokens</span>'": "'<span>服务用量 ' + money(tokens) + '</span>'",
            "'<p style=\"margin-top:8px;color:var(--moss);font-size:9px\">model: ' + esc((data.meta || {}).model || '—') + ' · ' + num((data.meta || {}).tokens) + ' tokens</p>'":
                "'<p style=\"margin-top:8px;color:var(--moss);font-size:9px\">结果已生成，请结合实际需求参考。</p>'",
            '未填写密码时默认使用 123456，服务端 BCrypt 加密': '未填写密码时默认使用 123456，登录后可自行修改',
            '将清除本地 JWT 并返回首页。': '退出后会返回首页，需要时重新登录即可。',
            "'<div class=\"gao_ai-knowledge__item\">知识块 <strong>' + num(meta.chunks) + '</strong> 个 · 来自 dalian-rental-faq.md</div>'":
                "'<div class=\"gao_ai-knowledge__item\">已整理租房知识 <strong>' + num(meta.chunks) + '</strong> 条，选房建议会参考相关内容</div>'",
        }
        for old, new in replacements.items():
            text = text.replace(old, new)
    path.write_text(text, encoding="utf-8")

print(f"Unified {footer_count} footers and finalized visible copy.")
