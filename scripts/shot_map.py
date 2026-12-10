import asyncio
from playwright.async_api import async_playwright

URL = "http://localhost:5173/house.html?id=1261"
OUT_MAP = r"E:\hight  page\大作业\report_work\map-check.png"
OUT_PANEL = r"E:\hight  page\大作业\report_work\map-panel.png"

async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(channel="msedge", headless=True)
        page = await browser.new_page(viewport={"width": 1440, "height": 1000}, device_scale_factor=2)
        errors = []
        page.on("pageerror", lambda e: errors.append(str(e)))
        await page.goto(URL, wait_until="networkidle")
        await page.wait_for_timeout(3000)
        info = await page.evaluate("""() => {
            const host = document.querySelector('#houseMap');
            const r = host.getBoundingClientRect();
            return {kind: host.className, note: (host.querySelector('.yj-map__fallback')||{}).textContent||'',
                    size: [Math.round(r.width), Math.round(r.height)],
                    amap: !!window.AMap, dots: host.querySelectorAll('.yj-amap-marker').length};
        }""")
        print(info)
        el = await page.query_selector("#houseMap")
        await el.scroll_into_view_if_needed()
        await page.wait_for_timeout(800)
        await el.screenshot(path=OUT_MAP)
        parent = await page.query_selector(".gao_house-map")
        if parent:
            await parent.screenshot(path=OUT_PANEL)
            print("panel shot ok")
        print("errors:", errors[:5])
        await browser.close()

asyncio.run(main())