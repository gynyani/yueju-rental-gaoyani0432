from pathlib import Path
import shutil

ROOT = Path(r"E:\hight  page\大作业")
WEB = ROOT / "web"
APP = ROOT / "android" / "app" / "src" / "main" / "assets" / "web"

# 复用已通过全页面与关键交互测试的 APP 页面和脚本，保持两种客户端叫法一致。
for source in APP.glob("*.html"):
    if source.name == "welcome.html":
        continue
    text = source.read_text(encoding="utf-8")
    text = text.replace('css/app-friendly.css', 'css/friendly-base.css">\n  <link rel="stylesheet" href="css/friendly.css')
    text = text.replace('js/app-friendly.js', 'js/friendly.js')
    (WEB / source.name).write_text(text, encoding="utf-8")

for source in (APP / "js").glob("*.js"):
    if source.name == "app-friendly.js":
        continue
    shutil.copy2(source, WEB / "js" / source.name)

shutil.copy2(ROOT / "android" / "app-ui" / "app-friendly.css", WEB / "css" / "friendly-base.css")
print("Web UI synced:", len(list(WEB.glob("*.html"))), "pages")
