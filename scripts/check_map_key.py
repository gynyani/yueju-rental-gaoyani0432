import asyncio
from playwright.async_api import async_playwright

URL = "http://localhost:5173/house.html?id=1261"

async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(channel="msedge", headless=True)
        page = await browser.new_page(viewport={"width": 1280, "height": 900})
        logs = []
        page.on("console", lambda m: logs.append(m.type + ":" + m.text))

        async def patch_config(route):
            resp = await route.fetch()
            body = await resp.text()
            body = body.replace("AMAP_KEY: ''", "AMAP_KEY: 'dummy_invalid_key_for_test'")
            await route.fulfill(response=resp, body=body)

        await page.route("**/js/config.js", patch_config)
        await page.goto(URL, wait_until="networkidle")
        await page.wait_for_timeout(4000)
        info = await page.evaluate("""() => {
            const host = document.querySelector('#houseMap');
            return {
              note: (host.querySelector('.yj-map__fallback') || {}).textContent || '',
              tiles: host.querySelectorAll('.yj-map__tiles img').length,
              hasAmap: !!(window.AMap && window.AMap.Map),
              security: JSON.stringify(window._AMapSecurityConfig || null)
            };
        }""")
        print("带无效 Key 的降级结果:", info)
        print("日志:", [l for l in logs if 'house-map' in l or 'INVALID' in l][:5])
        await browser.close()

asyncio.run(main())