import asyncio
from playwright.async_api import async_playwright

URL = "http://localhost:5173/house.html?id=1261"

async def main():
    async with async_playwright() as p:
        browser = await p.chromium.launch(channel="msedge", headless=True)
        page = await browser.new_page(viewport={"width": 1280, "height": 900})
        await page.goto(URL, wait_until="networkidle")
        await page.wait_for_timeout(2500)
        data = await page.evaluate("""() => {
            const host = document.querySelector('#houseMap');
            const out = [];
            host.querySelectorAll('.amap-marker').forEach(m => {
                const r = m.getBoundingClientRect();
                out.push({text: (m.textContent||'').trim().slice(0,24), left: Math.round(r.left - host.getBoundingClientRect().left), top: Math.round(r.top - host.getBoundingClientRect().top), w: Math.round(r.width), h: Math.round(r.height)});
            });
            return {markers: out, html: host.innerHTML.slice(0, 1200)};
        }""")
        for m in data["markers"]:
            print(m)
        print(data["html"])
        await browser.close()

asyncio.run(main())