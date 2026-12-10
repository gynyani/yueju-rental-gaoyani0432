import asyncio
from playwright.async_api import async_playwright

URL = "http://localhost:5173/house.html?id=1261"

async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(channel="msedge", headless=True)
        page = await browser.new_page(viewport={"width": 1440, "height": 1000})
        await page.goto(URL, wait_until="networkidle")
        await page.wait_for_timeout(3000)
        data = await page.evaluate("""() => {
            const host = document.querySelector('#houseMap');
            const hb = host.getBoundingClientRect();
            const list = [];
            host.querySelectorAll('.amap-marker').forEach(m => {
                const r = m.getBoundingClientRect();
                list.push({t:(m.textContent||'').trim().slice(0,10),
                           x: Math.round(r.left - hb.left + r.width/2), y: Math.round(r.top - hb.top + r.height/2)});
            });
            return {size:[Math.round(hb.width), Math.round(hb.height)], list};
        }""")
        print(data)
        await browser.close()

asyncio.run(main())