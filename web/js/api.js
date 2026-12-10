/*
 * 【文件说明】api.js
 * 职责：统一请求层：token 读写、自动补 Authorization、fetch 解包、SSE 流式请求、登录态广播、角色校验
 * 依赖：config.js（必须在本文件之前加载）
 * 被引用：所有页面
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * api.js：统一 fetch 封装、登录态、逐步生成读取
 */
(function () {
  const cfg = YJ.config;

  // token
  function token() {
    return localStorage.getItem(cfg.TOKEN_KEY) || '';
  }

  // 用户
  function user() {
    try {
      return JSON.parse(localStorage.getItem(cfg.USER_KEY) || 'null');
    } catch (e) {
      return null;
    }
  }

  // 角色
  function role() {
    return localStorage.getItem(cfg.ROLE_KEY) || 'guest';
  }

  // 保存鉴权（data）
  function saveAuth(data) {
    localStorage.setItem(cfg.TOKEN_KEY, data.token);
    localStorage.setItem(cfg.USER_KEY, JSON.stringify(data.user || { name: data.name }));
    localStorage.setItem(cfg.ROLE_KEY, data.role);
  }

  // 清除鉴权
  function clearAuth() {
    localStorage.removeItem(cfg.TOKEN_KEY);
    localStorage.removeItem(cfg.USER_KEY);
    localStorage.removeItem(cfg.ROLE_KEY);
  }

  // 【答辩 Q4｜前端怎么把 Token 带上】
  // 登录成功后 Token 存进 localStorage，这里每个请求自动补 Authorization: Bearer <token>，
  // 业务代码只写 YJ.api.get('/favorites')，不用每个页面自己拼请求头。
  function headers(extra, withAuth) {
    const h = Object.assign({ Accept: 'application/json' }, extra || {});
    if (withAuth !== false && token()) {
      h.Authorization = 'Bearer ' + token();
    }
    return h;
  }

  // 【部署演示模式】Netlify 等静态托管只能放前端，后端 Java 服务跑不起来。
  // 判断依据：当前不是 localhost / 127.0.0.1 打开，就认为是在线预览，
  // 此时所有 GET 请求改为读取 assets/demo 下的静态数据快照，页面照样有内容。
  const DEMO = !/^(localhost|127\.0\.0\.1|::1|)$/.test(location.hostname)
    || /[?&]demo=1/.test(location.search);   // 本地想看演示效果时，地址后加 ?demo=1
  let demoIndex = null;

  // 从静态快照取数据（path 已包含查询串）
  async function demoData(path) {
    if (!demoIndex) {
      try {
        const res = await fetch('assets/demo/index.json', { cache: 'no-store' });
        demoIndex = await res.json();
      } catch (e) {
        demoIndex = {};
      }
    }
    const key = String(path).replace(/^\/+/, '');
    let file = demoIndex[key];
    if (!file) {
      // 查询串不同（分页、筛选）时退一步，按接口路径匹配同一份快照
      const clean = key.split('?')[0];
      const hit = Object.keys(demoIndex).find(function (k) { return k.split('?')[0] === clean; });
      if (hit) file = demoIndex[hit];
    }
    if (!file) throw new Error('演示环境暂无该数据，本地运行后端可查看完整内容');
    const res = await fetch('assets/demo/' + file, { cache: 'no-store' });
    const payload = await res.json();
    return payload && typeof payload === 'object' && 'data' in payload ? payload.data : payload;
  }

  // 请求（path, options）
  async function request(path, options) {
    const opt = options || {};
    if (DEMO) {
      if ((opt.method || 'GET').toUpperCase() !== 'GET') {
        throw new Error('在线演示为只读版本：登录、收藏、下单等写操作请在本地启动后端后使用');
      }
      return demoData(path);
    }
    const init = {
      method: opt.method || 'GET',
      headers: headers(opt.headers, opt.auth),
      cache: 'no-store'
    };
    if (opt.body !== undefined) {
      if (opt.body instanceof FormData) {
        delete init.headers['Content-Type'];
        init.body = opt.body;
      } else {
        init.headers['Content-Type'] = 'application/json';
        init.body = JSON.stringify(opt.body);
      }
    }
    let response;
    try {
      response = await fetch(cfg.API_BASE + path, init);
    } catch (e) {
      throw new Error('无法连接后端服务，请确认 8080 端口已启动');
    }
    let payload = null;
    const text = await response.text();
    if (text) {
      try {
        payload = JSON.parse(text);
      } catch (e) {
        payload = { message: text };
      }
    }
    if (!response.ok) {
      const message = (payload && (payload.message || payload.error)) || ('请求失败（' + response.status + '）');
      const error = new Error(message);
      error.status = response.status;
      error.payload = payload;
      throw error;
    }
    if (payload && typeof payload.code === 'number' && payload.code !== 200) {
      throw new Error(payload.message || '接口返回异常');
    }
    return payload ? payload.data : null;
  }

  // 流式输出（path, body, handlers）
  async function stream(path, body, handlers) {
    if (DEMO) {
      throw new Error('在线演示为只读版本：AI 流式对话需要本地启动后端服务');
    }
    const h = headers({ 'Content-Type': 'application/json', Accept: 'text/event-stream' }, true);
    let response;
    try {
      response = await fetch(cfg.API_BASE + path, { method: 'POST', headers: h, body: JSON.stringify(body) });
    } catch (e) {
      throw new Error('无法连接  服务，请确认后端已启动');
    }
    if (!response.ok) {
      const text = await response.text();
      let message = ' 服务请求失败';
      try {
        const json = JSON.parse(text);
        message = json.message || message;
      } catch (e) { /* ignore */ }
      throw new Error(message);
    }
    if (!response.body) {
      const text = await response.text();
      handlers.onToken && handlers.onToken(text);
      handlers.onDone && handlers.onDone();
      return;
    }
    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';
    let event = 'message';
    let data = '';
    // 派发事件
    function dispatch() {
      if (!data) return;
      let payload = {};
      try { payload = JSON.parse(data); } catch (e) { payload = { t: data }; }
      if (event === 'step' && handlers.onStep) handlers.onStep(payload);
      if (event === 'token' && handlers.onToken) handlers.onToken(payload.t || '');
      if (event === 'result' && handlers.onResult) handlers.onResult(payload);
      if (event === 'error' && handlers.onError) handlers.onError(payload.message || ' 服务异常');
      if (event === 'done' && handlers.onDone) handlers.onDone();
      data = '';
    }
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split('\n');
      buffer = lines.pop();
      for (const raw of lines) {
        const line = raw.replace(/\r$/, '');
        if (line.startsWith('event:')) {
          event = line.slice(6).trim();
        } else if (line.startsWith('data:')) {
          data += line.slice(5).trim();
        } else if (line === '') {
          dispatch();
          event = 'message';
        }
      }
    }
    dispatch();
  }

  // 要求角色（expected）
  function requireRole(expected) {
    if (!token() || role() !== expected) {
      const target = expected === 'admin' ? 'login.html?role=admin' : 'login.html';
      const from = location.pathname.split('/').pop() + location.search;
      const sep = target.indexOf('?') >= 0 ? '&' : '?';
      location.replace(target + sep + 'from=' + encodeURIComponent(from));
      return false;
    }
    return true;
  }

  YJ.api = {
    get: (path, auth) => request(path, { auth }),
    post: (path, body, auth) => request(path, { method: 'POST', body, auth }),
    put: (path, body, auth) => request(path, { method: 'PUT', body, auth }),
    del: (path, auth) => request(path, { method: 'DELETE', auth }),
    upload: (path, formData) => request(path, { method: 'POST', body: formData }),
    stream,
    token,
    user,
    role,
    saveAuth,
    clearAuth,
    requireRole,
    request
  };
})();
