/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * api.js：统一 fetch 封装、登录态、SSE 流式读取
 */
(function () {
  const cfg = YJ.config;

  function token() {
    return localStorage.getItem(cfg.TOKEN_KEY) || '';
  }

  function user() {
    try {
      return JSON.parse(localStorage.getItem(cfg.USER_KEY) || 'null');
    } catch (e) {
      return null;
    }
  }

  function role() {
    return localStorage.getItem(cfg.ROLE_KEY) || 'guest';
  }

  function saveAuth(data) {
    localStorage.setItem(cfg.TOKEN_KEY, data.token);
    localStorage.setItem(cfg.USER_KEY, JSON.stringify(data.user || { name: data.name }));
    localStorage.setItem(cfg.ROLE_KEY, data.role);
  }

  function clearAuth() {
    localStorage.removeItem(cfg.TOKEN_KEY);
    localStorage.removeItem(cfg.USER_KEY);
    localStorage.removeItem(cfg.ROLE_KEY);
  }

  function headers(extra, withAuth) {
    const h = Object.assign({ Accept: 'application/json' }, extra || {});
    if (withAuth !== false && token()) {
      h.Authorization = 'Bearer ' + token();
    }
    return h;
  }

  async function request(path, options) {
    const opt = options || {};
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

  async function stream(path, body, handlers) {
    const h = headers({ 'Content-Type': 'application/json', Accept: 'text/event-stream' }, true);
    let response;
    try {
      response = await fetch(cfg.API_BASE + path, { method: 'POST', headers: h, body: JSON.stringify(body) });
    } catch (e) {
      throw new Error('无法连接 AI 服务，请确认后端已启动');
    }
    if (!response.ok) {
      const text = await response.text();
      let message = 'AI 服务请求失败';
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
    function dispatch() {
      if (!data) return;
      let payload = {};
      try { payload = JSON.parse(data); } catch (e) { payload = { t: data }; }
      if (event === 'step' && handlers.onStep) handlers.onStep(payload);
      if (event === 'token' && handlers.onToken) handlers.onToken(payload.t || '');
      if (event === 'result' && handlers.onResult) handlers.onResult(payload);
      if (event === 'error' && handlers.onError) handlers.onError(payload.message || 'AI 服务异常');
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
