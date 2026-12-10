/*
 * 【文件说明】house-map.js
 * 职责：详情页地图：高德 JS API 定位与周边，无 Key 时降级为内置底图
 * 依赖：config.js（必须在本文件之前加载）
 * 被引用：house.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-07
 * house-map.js：房源位置地图。优先走高德 JS API 2.0（AMap.Map），
 * 在未配置 Key、脚本加载失败或超时的情况下自动降级为内置瓦片实现
 * （高德公开瓦片 + 自行实现的 Web 墨卡托投影），两条链路对外暴露同一个
 * YJ.map.create(el, opts)，页面与业务代码无需改动。
 */
(function () {
  const TILE = 256;
  const MIN_Z = 4;
  const MAX_Z = 18;
  const AMAP_VERSION = '2.0';
  const AMAP_PLUGINS = 'AMap.Scale';
  const AMAP_TIMEOUT = 8000;

  let amapLoading = null;

  // 宫格块地址（x, y, z）
  function tileUrl(x, y, z) {
    const n = 1 + ((x + y) % 4);
    return 'https://webrd0' + n + '.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x=' + x + '&y=' + y + '&z=' + z;
  }

  // 项目（lng, lat, z）
  function project(lng, lat, z) {
    const scale = TILE * Math.pow(2, z);
    const sin = Math.sin(lat * Math.PI / 180);
    return {
      x: (lng + 180) / 360 * scale,
      y: (0.5 - Math.log((1 + sin) / (1 - sin)) / (4 * Math.PI)) * scale
    };
  }

  // 投影坐标还原（x, y, z）
  function unproject(x, y, z) {
    const scale = TILE * Math.pow(2, z);
    const lng = x / scale * 360 - 180;
    const n = Math.PI - 2 * Math.PI * y / scale;
    return { lng, lat: 180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))) };
  }

  // 转义HTML（value）
  function escapeHtml(value) {
    return String(value == null ? '' : value).replace(/[&<>"']/g, ch =>
      ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[ch]);
  }

  // 配置数值（name）
  function configValue(name) {
    const conf = window.YJ_CONFIG || {};
    return String(conf[name] == null ? '' : conf[name]).trim();
  }

  /** 加载高德 JS API 2.0：同一个页面只加载一次，失败后允许下一次重试 */
  function loadAmap() {
    if (window.AMap && window.AMap.Map) return Promise.resolve(window.AMap);
    if (amapLoading) return amapLoading;

    const key = configValue('AMAP_KEY');
    if (!key) return Promise.reject(new Error('未配置高德 Key'));

    const security = configValue('AMAP_SECURITY_CODE');
    if (security) window._AMapSecurityConfig = { securityJsCode: security };

    amapLoading = new Promise((resolve, reject) => {
      let settled = false;
      const fail = message => {
        if (settled) return;
        settled = true;
        amapLoading = null;
        reject(new Error(message));
      };
      const script = document.createElement('script');
      script.async = true;
      script.src = 'https://webapi.amap.com/maps?v=' + AMAP_VERSION +
        '&key=' + encodeURIComponent(key) + '&plugin=' + encodeURIComponent(AMAP_PLUGINS);
      script.onload = () => {
        if (window.AMap && window.AMap.Map) {
          settled = true;
          resolve(window.AMap);
        } else {
          fail('高德脚本已返回但未挂载 AMap');
        }
      };
      script.onerror = () => fail('高德脚本加载失败');
      document.head.appendChild(script);
      setTimeout(() => fail('高德脚本加载超时'), AMAP_TIMEOUT);
    });
    return amapLoading;
  }

  // 通知（el, text）
  function notice(el, text) {
    const tip = document.createElement('div');
    tip.className = 'yj-map__fallback';
    tip.textContent = text;
    el.appendChild(tip);
  }

  // 标记点HTML（marker）
  function markerHtml(marker) {
    if (!marker.main) {
      // 周边 POI 只画圆点：点位密集，挂文字标签会互相压字，名称走 title 悬浮提示
      return '<div class="yj-amap-marker is-poi"' +
        (marker.type ? ' data-type="' + escapeHtml(marker.type) + '"' : '') + '>' +
        '<span class="yj-map__dot"></span></div>';
    }
    return '<div class="yj-amap-marker is-main">' +
      '<span class="yj-map__label">' + escapeHtml(marker.label) + '</span>' +
      '<span class="yj-map__dot"></span></div>';
  }

  /** 高德 JS API 2.0 实现 */
  function createAmap(AMap, el, opts) {
    el.classList.add('yj-map', 'is-amap');
    el.innerHTML = '';

    const map = new AMap.Map(el, {
      zoom: opts.zoom || 15,
      center: [opts.lng, opts.lat],
      viewMode: '2D',
      mapStyle: 'amap://styles/whitesmoke',
      resizeEnable: true,
      zooms: [MIN_Z, MAX_Z],
      showLabel: true
    });

    try {
      map.addControl(new AMap.Scale({ position: 'RB' }));
    } catch (error) {
      /* 比例尺插件不影响主流程 */
    }

    const markers = (opts.markers || []).map(marker => new AMap.Marker({
      position: [marker.lng, marker.lat],
      content: markerHtml(marker),
      anchor: 'center',
      zIndex: marker.main ? 120 : 100,
      title: marker.label || ''
    }));

    if (markers.length) {
      map.add(markers);
      if (markers.length > 1) {
        // 演示数据里周边 POI 分布到大连全市，自适应视野能一次看全；最大 14 级避免缩得太远
        map.setFitView(markers, false, [100, 70, 90, 110], 14);
      } else {
        map.setZoomAndCenter(opts.zoom || 15, [opts.lng, opts.lat]);
      }
    }

    return {
      kind: 'amap',
      map,
      render: () => map.resize()
    };
  }

  /** 内置瓦片实现（降级链路，逻辑与升级前一致） */
  function createTiles(el, opts) {
    const state = { lng: opts.lng, lat: opts.lat, z: opts.zoom || 15 };
    el.classList.add('yj-map');
    el.innerHTML = '<div class="yj-map__tiles"></div><div class="yj-map__markers"></div>' +
      '<div class="yj-map__zoom"><button type="button" data-z="1" aria-label="放大">+</button>' +
      '<button type="button" data-z="-1" aria-label="缩小">−</button>' +
      '<button type="button" data-z="0" aria-label="回到房源" title="回到房源">◎</button></div>' +
      '<div class="yj-map__copy">© 高德地图 · 位置为示意</div>';
    const tilesEl = el.querySelector('.yj-map__tiles');
    const markersEl = el.querySelector('.yj-map__markers');

    // 渲染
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
      markersEl.innerHTML = (opts.markers || []).map((m, i) => {
        const p = project(m.lng, m.lat, state.z);
        return '<div class="yj-map__marker' + (m.main ? ' is-main' : '') + '" data-type="' + escapeHtml(m.type || '') +
          '" style="left:' + Math.round(p.x - left) + 'px;top:' + Math.round(p.y - top) + 'px" data-i="' + i + '">' +
          '<span class="yj-map__dot"></span><span class="yj-map__label">' + escapeHtml(m.label) + '</span></div>';
      }).join('');
    }

    // 缩放在（delta, px, py）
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
    return { kind: 'tiles', render };
  }

  /**
   * @param {HTMLElement} el 容器
   * @param {{lng:number,lat:number,zoom?:number,markers:Array<{lng:number,lat:number,label:string,type?:string,main?:boolean}>}} opts
   */
  function create(el, opts) {
    const status = { kind: 'pending', render: () => {} };

    if (!configValue('AMAP_KEY')) {
      const api = createTiles(el, opts);
      notice(el, '未配置高德 Key，当前为内置底图');
      status.kind = api.kind;
      status.render = api.render;
      return status;
    }

    loadAmap()
      .then(AMap => {
        const api = createAmap(AMap, el, opts);
        status.kind = api.kind;
        status.map = api.map;
        status.render = api.render;
      })
      .catch(error => {
        const api = createTiles(el, opts);
        notice(el, '高德地图不可用，已降级为内置底图');
        status.kind = api.kind;
        status.render = api.render;
        if (window.console && console.warn) console.warn('[house-map]', error.message);
      });

    return status;
  }

  window.YJ = window.YJ || {};
  window.YJ.map = { create, loadAmap };
})();