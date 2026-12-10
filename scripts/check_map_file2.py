import asyncio
from playwright.async_api import async_playwright

URL = "file:///E:/hight%20%20page/%E5%A4%A7%E4%BD%9C%E4%B8%9A/web/house.html?id=1261&api=http://localhost:8080/api"
OUT = r"E:\hight  page\大作业\report_work\map-file.png"

async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(channel="msedge", headless=True,
                                          args=["--allow-file-access-from-files"])
        page = await browser.new_page(viewport={"width": 1440, "height": 1000})
        logs = []
        page.on("console", lambda m: logs.append(m.type + ":" + m.text[:120]))
        page.on("pageerror", lambda e: logs.append("err:" + str(e)[:120]))
        await page.goto(URL, wait_until="load")
        await page.wait_for_timeout(6000)
        info = await page.evaluate("""() => {
            const host = document.querySelector('#houseMap');
            if (!host) return {no: true};
            return {cls: host.className, note: (host.querySelector('.yj-map__fallback')||{}).textContent||'',
                    amap: !!(window.AMap && window.AMap.Map), tiles: host.querySelectorAll('.yj-map__tiles img').length,
                    dots: host.querySelectorAll('.yj-amap-marker').length};
        }""")
        print("file:// 结果:", info)
        print("\n".join(logs[:8]))
        el = await page.query_selector("#houseMap")
        if el:
            await el.scroll_into_view_if_needed()
            await page.wait_for_timeout(800)
            await el.screenshot(path=OUT)
        await browser.close()

asyncio.run(main())
