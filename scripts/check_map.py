import asyncio, sys
from playwright.async_api import async_playwright

URL = "http://localhost:5173/house.html?id=1261"
OUT = r"E:\hight  page\大作业\report_work\map-check.png"

async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(channel="msedge", headless=True)
        page = await browser.new_page(viewport={"width": 1280, "height": 900})
        errors = []
        page.on("pageerror", lambda e: errors.append(str(e)))
        page.on("console", lambda m: errors.append("console:" + m.type + ":" + m.text) if m.type == "error" else None)
        await page.goto(URL, wait_until="networkidle")
        await page.wait_for_timeout(2500)
        info = await page.evaluate("""() => {
            const host = document.querySelector('#houseMap');
            if (!host) return {found:false};
            const inner = host.firstElementChild;
            return {
              found: true,
              hostClass: inner ? inner.className : null,
              kind: (window.YJ && YJ.map) ? 'ok' : 'no-YJ',
              tiles: host.querySelectorAll('.yj-map__tiles img').length,
              markers: host.querySelectorAll('.yj-map__marker, .yj-amap-marker').length,
              note: (host.querySelector('.yj-map__fallback') || {}).textContent || '',
              hasAmap: !!window.AMap,
              size: [host.clientWidth, host.clientHeight]
            };
        }""")
        print(info)
        el = await page.query_selector("#houseMap")
        if el:
            await el.scroll_into_view_if_needed()
            await page.wait_for_timeout(600)
            await el.screenshot(path=OUT)
            print("shot:", OUT)
        print("errors:", errors[:6])
        await browser.close()

asyncio.run(main())