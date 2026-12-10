/*
 * 【文件说明】advisor.js
 * 职责：AI 选房顾问：POST /ai/advisor/stream，SSE 逐字渲染回答
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：ai-advisor.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * advisor.js：逐步生成 帮你选房、选房顾问 轨迹、候选卡片与 Markdown 报告
 */
(function () {
  const $ = selector => document.querySelector(selector);
  const form = $('#advisorForm');
  const query = $('#advisorQuery');
  const submit = $('#advisorSubmit');
  const reportEl = $('#advisorReport');
  const traceEl = $('#advisorTrace');
  const statusEl = $('#advisorStatus');
  const STEP_KEYS = ['parse', 'recall', 'tools', 'rag', 'compose', 'guard'];
  const STEP_TITLES = {
    parse: '理解你的需求',
    recall: '筛选合适房源',
    tools: '计算通勤与租金',
    rag: '参考租房知识',
    compose: '整理推荐建议',
    guard: '检查隐私与信息'
  };
  let reportText = '';
  let running = false;

  // 设置状态（text, mode）
  function setStatus(text, mode) {
    if (!statusEl) return;
    const color = mode === 'running' ? 'var(--coral)' : mode === 'error' ? 'var(--danger)' : 'var(--success)';
    statusEl.innerHTML = '<i style="background:' + color + '"></i> ' + YJ.ui.escapeHtml(text);
    statusEl.style.color = color;
  }

  // 渲染追踪（doneKeys, idle）
  function renderTrace(doneKeys, idle) {
    const done = doneKeys || [];
    traceEl.innerHTML = STEP_KEYS.map((key, index) => {
      const isDone = done.includes(key);
      const isRunning = !idle && !isDone && done.length === index;
      return '<div class="yj-step' + (isDone ? ' is-done' : isRunning ? ' is-running' : '') + '" data-step="' + key + '">' +
        '<div class="yj-step__title">' + (index + 1) + '. ' + STEP_TITLES[key] + ' <span>' + (isDone ? '完成' : isRunning ? '进行中' : '等待中') + '</span></div>' +
        '<div class="yj-step__detail">' + (isDone ? '已完成' : isRunning ? '执行中…' : '等待上一步') + '</div>' +
        '<div class="yj-step__bar"><i style="width:' + (isDone ? '100' : isRunning ? '35' : '0') + '%"></i></div></div>';
    }).join('');
    const count = $('#traceCount');
    if (count) count.textContent = done.length + ' / ' + STEP_KEYS.length;
  }

  // 完成步骤（payload）
  function completeStep(payload) {
    const node = traceEl.querySelector('[data-step="' + payload.key + '"]');
    if (!node) return;
    node.classList.remove('is-running');
    node.classList.add('is-done');
    node.querySelector('.yj-step__title span').textContent = '完成';
    node.querySelector('.yj-step__detail').textContent = (payload.detail || '已完成') + (payload.ms ? ' · ' + payload.ms + 'ms' : '');
    node.querySelector('.yj-step__bar i').style.width = '100%';
    const done = Array.from(traceEl.querySelectorAll('.yj-step.is-done')).length;
    const count = $('#traceCount');
    if (count) count.textContent = done + ' / ' + STEP_KEYS.length;
    const next = STEP_KEYS[done];
    if (next) {
      const nextNode = traceEl.querySelector('[data-step="' + next + '"]');
      if (nextNode && !nextNode.classList.contains('is-done')) {
        nextNode.classList.add('is-running');
        nextNode.querySelector('.yj-step__title span').textContent = '进行中';
        nextNode.querySelector('.yj-step__detail').textContent = '执行中…';
        nextNode.querySelector('.yj-step__bar i').style.width = '35%';
      }
    }
  }

  // Markdown转成HTML（text）
  function markdownToHtml(text) {
    const lines = String(text || '').split('\n');
    let html = '';
    let listOpen = false;
    // 内联（value）
    function inline(value) {
      return YJ.ui.escapeHtml(value)
        .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
        .replace(/`([^`]+)`/g, '<span style="background:var(--paper);padding:1px 4px;border-radius:4px">$1</span>');
    }
    // 关闭列表
    function closeList() {
      if (listOpen) {
        html += '</ul>';
        listOpen = false;
      }
    }
    for (const raw of lines) {
      const line = raw.trim();
      if (!line) {
        closeList();
        continue;
      }
      if (line.startsWith('### ')) {
        closeList();
        html += '<h4 style="margin:16px 0 6px;font-size:15px">' + inline(line.slice(4)) + '</h4>';
      } else if (line.startsWith('## ')) {
        closeList();
        html += '<h2 style="margin:22px 0 8px;font-size:19px">' + inline(line.slice(3)) + '</h2>';
      } else if (line.startsWith('# ')) {
        closeList();
        html += '<h2 style="margin:22px 0 8px;font-size:20px">' + inline(line.slice(2)) + '</h2>';
      } else if (/^[-*]\s+/.test(line)) {
        if (!listOpen) {
          html += '<ul style="margin:6px 0 10px;padding-left:18px">';
          listOpen = true;
        }
        html += '<li style="margin:4px 0">' + inline(line.replace(/^[-*]\s+/, '')) + '</li>';
      } else if (/^\d+\.\s+/.test(line)) {
        if (!listOpen) {
          html += '<ul style="margin:6px 0 10px;padding-left:18px">';
          listOpen = true;
        }
        html += '<li style="margin:4px 0">' + inline(line) + '</li>';
      } else {
        closeList();
        html += '<p style="margin:8px 0">' + inline(line) + '</p>';
      }
    }
    closeList();
    return html;
  }

  // 结构化
  function structured() {
    const data = {};
    const district = $('#advDistrict').value;
    if (district) data.districts = [district];
    const layout = $('#advLayout').value;
    if (layout) data.roomCount = Number(layout);
    const min = $('#advBudgetMin').value;
    const max = $('#advBudgetMax').value;
    if (min) data.budgetMin = Number(min);
    if (max) data.budgetMax = Number(max);
    const target = $('#advCommute').value;
    if (target) data.commuteTarget = target;
    const minutes = $('#advMinutes').value;
    if (minutes) data.maxCommuteMinutes = Number(minutes);
    const tags = Array.from(document.querySelectorAll('[data-adv-tags] .yj-chip.is-active')).map(btn => btn.dataset.tag);
    if (tags.length) data.tags = tags;
    return data;
  }

  // 渲染元信息（result）
  function renderMeta(result) {
    const meta = result.meta || {};
    const items = [
      ['响应时间', (meta.latencyMs || 0) + 'ms'],
      ['推荐房源', (result.candidates || []).length + ' 套']
    ];
    $('#advisorMeta').innerHTML = items.map(item =>
      '<span class="yj-badge">' + item[0] + ' · ' + YJ.ui.escapeHtml(String(item[1])) + '</span>'
    ).join('');
  }

  // 渲染候选（list）
  function renderCandidates(list) {
    const box = $('#advisorCandidates');
    if (!box) return;
    if (!list || !list.length) {
      box.innerHTML = '';
      return;
    }
    box.innerHTML = '<div class="between" style="margin:4px 0 2px"><h4 style="font-family:var(--sans);font-size:12px;color:var(--moss)">候选房源 · 按匹配分排序</h4><span class="yj-badge">' + list.length + ' 套</span></div>' +
      list.map(item => {
        const commute = item.commute && item.commute.minutes ? item.commute.minutes + ' 分钟' : '—';
        return '<a class="gao_candidate" href="' + YJ.ui.escapeHtml(item.url || ('house.html?id=' + item.id)) + '">' +
          YJ.ui.coverHtml(item.coverImg, item.title) +
          '<div><h4>' + YJ.ui.escapeHtml(item.title) + '</h4><p>' + YJ.ui.escapeHtml(item.district) + ' · ' +
          YJ.ui.escapeHtml(item.layout) + ' · ' + YJ.ui.money(item.monthlyRent) + ' 元/月 · 通勤 ' + commute + '</p></div>' +
          '<div class="gao_candidate__score">' + Math.round(item.score) + '<small> 分</small></div></a>';
      }).join('');
  }

  // 渲染知识库（list）
  function renderKnowledge(list) {
    const box = $('#advisorKnowledge');
    if (!box) return;
    if (!list || !list.length) {
      box.innerHTML = '';
      return;
    }
    box.innerHTML = '<div class="between" style="margin-bottom:6px"><span style="color:var(--moss);font-size:10px">本地知识引用</span><span class="yj-badge">知识参考</span></div>' +
      list.map(item => '<span class="yj-badge" title="' + YJ.ui.escapeHtml(item.excerpt || '') + '">' + YJ.ui.escapeHtml(item.id || '') + ' · ' + YJ.ui.escapeHtml(item.section || '') + '</span>').join('');
  }

  // 重置报告
  function resetReport() {
    reportText = '';
    reportEl.innerHTML = '<div class="gao_report-body" id="streamBody"></div><div class="gao_ai-placeholder" id="reportWait"><p style="color:var(--moss);font-size:12px">正在整理选房建议…</p></div>';
  }

  // 追加token（token）
  function appendToken(token) {
    const wait = document.getElementById('reportWait');
    if (wait) wait.remove();
    const body = document.getElementById('streamBody');
    if (!body) return;
    reportText += token;
    body.textContent = reportText;
    body.scrollTop = body.scrollHeight;
    if (!body.querySelector('.cursor')) {
      const cursor = document.createElement('i');
      cursor.className = 'cursor';
      body.appendChild(cursor);
    }
  }

  // 运行
  async function run() {
    if (running) return;
    const text = query.value.trim();
    if (text.length < 4) {
      YJ.ui.toast('再多说一点，比如区域、预算或通勤地点', 'error');
      return;
    }
    running = true;
    submit.classList.add('is-loading');
    submit.innerHTML = '<span class="yj-spinner"></span> 分析中';
    setStatus('正在为你挑选', 'running');
    resetReport();
    renderTrace([]);
    $('#advisorCandidates').innerHTML = '';
    $('#advisorKnowledge').innerHTML = '';
    $('#advisorMeta').innerHTML = '<span>正在比较房源…</span>';
    try {
      await YJ.api.stream('/ai/advisor/stream', { query: text, structured: structured() }, {
        onStep: payload => completeStep(payload),
        onToken: token => appendToken(token),
        onResult: result => {
          reportText = result.report || reportText;
          const body = document.getElementById('streamBody');
          if (body) body.innerHTML = markdownToHtml(reportText);
          renderMeta(result);
          renderCandidates(result.candidates || []);
          renderKnowledge(result.knowledge || []);
          if (result.steps) {
            const done = (result.steps || []).map(step => step.key);
            const doneNow = STEP_KEYS.filter(key => done.includes(key));
            if (doneNow.length) {
              // 以服务端返回的步骤为准补齐轨迹
              renderTrace(doneNow);
              doneNow.forEach(key => {
                const node = traceEl.querySelector('[data-step="' + key + '"]');
                const remote = (result.steps || []).find(step => step.key === key);
                if (node && remote) {
                  node.querySelector('.yj-step__detail').textContent = (remote.detail || '已完成') + (remote.ms ? ' · ' + remote.ms + 'ms' : '');
                }
              });
            }
          }
        },
        onError: message => {
          setStatus('执行失败', 'error');
          YJ.ui.toast(message, 'error');
          reportEl.innerHTML = YJ.ui.emptyState('这次分析没有完成', message, '<button class="yj-btn" type="button" onclick="location.reload()">重新尝试</button>');
        },
        onDone: () => {
          setStatus('报告已生成', 'done');
          const cursor = document.querySelector('#streamBody .cursor');
          if (cursor) cursor.remove();
        }
      });
    } catch (e) {
      setStatus('执行失败', 'error');
      YJ.ui.toast(e.message, 'error');
      reportEl.innerHTML = YJ.ui.emptyState(' 服务暂时不可用', e.message, '<a class="yj-btn" href="houses.html">先去看房</a>');
    } finally {
      running = false;
      submit.classList.remove('is-loading');
      submit.innerHTML = '重新生成 <span>→</span>';
    }
  }

  form.addEventListener('submit', event => {
    event.preventDefault();
    run();
  });

  document.querySelectorAll('[data-example]').forEach(chip => {
    chip.addEventListener('click', () => {
      query.value = chip.dataset.example;
      run();
    });
  });

  document.querySelectorAll('[data-adv-tags] .yj-chip').forEach(chip => {
    chip.addEventListener('click', () => chip.classList.toggle('is-active'));
  });

  $('#advisorClear').addEventListener('click', () => {
    query.value = '';
    $('#advDistrict').value = '';
    $('#advLayout').value = '2';
    $('#advBudgetMin').value = '';
    $('#advBudgetMax').value = '';
    $('#advMinutes').value = '30';
    document.querySelectorAll('[data-adv-tags] .yj-chip').forEach(chip => chip.classList.remove('is-active'));
    renderTrace([], true);
    reportEl.innerHTML = '<div class="gao_ai-placeholder"><h3>报告会写在这里</h3><p>先描述区域、预算和通勤地点，选房顾问 会给出结论与取舍。</p></div>';
    $('#advisorMeta').innerHTML = '<span>填写条件后，这里会整理推荐结果</span>';
    $('#advisorCandidates').innerHTML = '';
    $('#advisorKnowledge').innerHTML = '';
  });

  $('#copyReport').addEventListener('click', async () => {
    if (!reportText) {
      YJ.ui.toast('还没有可复制的报告', 'error');
      return;
    }
    try {
      await navigator.clipboard.writeText(reportText);
      YJ.ui.toast('报告已复制到剪贴板');
    } catch (e) {
      const area = document.createElement('textarea');
      area.value = reportText;
      document.body.appendChild(area);
      area.select();
      document.execCommand('copy');
      area.remove();
      YJ.ui.toast('报告已复制到剪贴板');
    }
  });

  // 读取分析与知识库状态，失败时不影响页面使用
  YJ.api.get('/ai/info').then(info => {
    if (!info) return;
    $('#advisorModel').textContent = '选房顾问';
    if (!info.ready) {
      setStatus('当前使用本地推荐规则', 'error');
    }
  }).catch(() => {});

  renderTrace([], true);
})();
