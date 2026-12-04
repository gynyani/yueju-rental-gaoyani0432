/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-03
 * house-map.js：原生 JS 瓦片地图，底图为高德公开瓦片（GCJ-02 Web 墨卡托），
 * 支持拖拽、滚轮/按钮缩放、触摸拖动、房源与周边 POI 标注；不依赖高德 JS API 与外部 CDN。
 */
(function () {
  const TILE = 256;
  const MIN_Z = 4;
  const MAX_Z = 18;

  function tileUrl(x, y, z) {
    const n = 1 + ((x + y) % 4);
    return 'https://webrd0' + n + '.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x=' + x + '&y=' + y + '&z=' + z;
  }

  function project(lng, lat, z) {
    const scale = TILE * Math.pow(2, z);
    const sin = Math.sin(lat * Math.PI / 180);
    return {
      x: (lng + 180) / 360 * scale,
      y: (0.5 - Math.log((1 + sin) / (1 - sin)) / (4 * Math.PI)) * scale
    };
  }

  function unproject(x, y, z) {
    const scale = TILE * Math.pow(2, z);
    const lng = x / scale * 360 - 180;
    const n = Math.PI - 2 * Math.PI * y / scale;
    return { lng, lat: 180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))) };
  }

  function escapeHtml(value) {
    return String(value == null ? '' : value).replace(/[&<>"']/g, ch =>
      ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[ch]);
  }

  /**
   * @param {HTMLElement} el 容器
   * @param {{lng:number,lat:number,zoom?:number,markers:Array<{lng:number,lat:number,label:string,type?:string,main?:boolean}>}} opts
   */
  function create(el, opts) {
    const state = { lng: opts.lng, lat: opts.lat, z: opts.zoom || 15 };
    el.classList.add('yj-map');
    el.innerHTML = '<div class="yj-map__tiles"></div><div class="yj-map__markers"></div>' +
      '<div class="yj-map__zoom"><button type="button" data-z="1" aria-label="放大">+</button>' +
      '<button type="button" data-z="-1" aria-label="缩小">−</button>' +
      '<button type="button" data-z="0" aria-label="回到房源" title="回到房源">◎</button></div>' +
      '<div class="yj-map__copy">© 高德地图 · 位置为示意</div>';
    const tilesEl = el.querySelector('.yj-map__tiles');
    const markersEl = el.querySelector('.yj-map__markers');

    function render() {
      const w = el.clientWidth;
      const h = el.clientHeight;
      const c = project(state.lng, state.lat, state.z);
      const left = c.x - w / 2;
      const top = c.y - h / 2;
      const max = Math.pow(2, state.z);
      const html = [];
      for (let tx = Math.floor(left / TILE); tx <= Math.floor((left + w) / TILE); tx++) {
        for (let ty = Math.floor(top / TILE); ty <= Math.floor((top + h) / TILE); ty++) {
          if (ty < 0 || ty >= max) continue;
          const wx = ((tx % max) + max) % max;
          html.push('<img alt="" draggable="false" src="' + tileUrl(wx, ty, state.z) + '" style="left:' +
            Math.round(tx * TILE - left) + 'px;top:' + Math.round(ty * TILE - top) + 'px">');
        }
      }
      tilesEl.innerHTML = html.join('');
      markersEl.innerHTML = opts.markers.map((m, i) => {
        const p = project(m.lng, m.lat, state.z);
        return '<div class="yj-map__marker' + (m.main ? ' is-main' : '') + '" data-type="' + escapeHtml(m.type || '') +
          '" style="left:' + Math.round(p.x - left) + 'px;top:' + Math.round(p.y - top) + 'px" data-i="' + i + '">' +
          '<span class="yj-map__dot"></span><span class="yj-map__label">' + escapeHtml(m.label) + '</span></div>';
      }).join('');
    }

    function zoomAt(delta, px, py) {
      const nz = Math.max(MIN_Z, Math.min(MAX_Z, state.z + delta));
      if (nz === state.z) return;
      const w = el.clientWidth;
      const h = el.clientHeight;
      px = px == null ? w / 2 : px;
      py = py == null ? h / 2 : py;
      const c = project(state.lng, state.lat, state.z);
      const anchor = unproject(c.x - w / 2 + px, c.y - h / 2 + py, state.z);
      const a2 = project(anchor.lng, anchor.lat, nz);
      const center = unproject(a2.x - px + w / 2, a2.y - py + h / 2, nz);
      state.z = nz;
      state.lng = center.lng;
      state.lat = center.lat;
      render();
    }

    let drag = null;
    el.addEventListener('pointerdown', event => {
      if (event.target.closest('.yj-map__zoom')) return;
      const c = project(state.lng, state.lat, state.z);
      drag = { x: event.clientX, y: event.clientY, cx: c.x, cy: c.y };
      el.setPointerCapture(event.pointerId);
      el.classList.add('is-dragging');
    });
    el.addEventListener('pointermove', event => {
      if (!drag) return;
      const p = unproject(drag.cx - (event.clientX - drag.x), drag.cy - (event.clientY - drag.y), state.z);
      state.lng = p.lng;
      state.lat = p.lat;
      render();
    });
    const end = () => { drag = null; el.classList.remove('is-dragging'); };
    el.addEventListener('pointerup', end);
    el.addEventListener('pointercancel', end);
    el.addEventListener('wheel', event => {
      event.preventDefault();
      const rect = el.getBoundingClientRect();
      zoomAt(event.deltaY < 0 ? 1 : -1, event.clientX - rect.left, event.clientY - rect.top);
    }, { passive: false });
    el.querySelector('.yj-map__zoom').addEventListener('click', event => {
      const btn = event.target.closest('[data-z]');
      if (!btn) return;
      const dz = Number(btn.dataset.z);
      if (dz === 0) {
        state.lng = opts.lng;
        state.lat = opts.lat;
        state.z = opts.zoom || 15;
        render();
      } else {
        zoomAt(dz);
      }
    });
    if (window.ResizeObserver) new ResizeObserver(render).observe(el);
    render();
    return { render };
  }

  window.YJ = window.YJ || {};
  window.YJ.map = { create };
})();
