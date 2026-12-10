/*
 * 【文件说明】contract.js
 * 职责：AI 合同检查：POST /ai/contract/review，输出风险条款与建议
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：ai-contract.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * contract.js：合同文本载入、风险审查、仪表盘与折叠条款
 */
(function () {
  const $ = selector => document.querySelector(selector);
  const textarea = $('#contractText');
  const count = $('#contractCount');
  const submit = $('#reviewSubmit');
  const fileLabel = $('#contractFile');
  let filename = 'sample-contract.txt';

  const SAMPLE = `房屋租赁合同（节选）
第一条 租赁期限：自2026年12月1日起至2027年11月30日止。
第二条 租金：每月人民币2800元，押金为两个月租金5600元。租赁期满后，押金在30个工作日内退还，若房屋有损坏可全部扣除。
第三条 维修：房屋及附属设施的一切维修费用由乙方承担，包括水管爆裂、电路故障等。
第四条 提前退租：乙方提前退租的，押金不退，并需支付一个月租金作为违约金。
第五条 转租：乙方不得转租，否则甲方有权立即收回房屋且不退押金。
第六条 物业与取暖：物业费、取暖费均由乙方承担。
第七条 争议解决：双方协商不成，由甲方所在地法院管辖。`;

  // 更新数量
  function updateCount() {
    count.textContent = textarea.value.trim().length + ' 字';
  }

  // 加载示例（silent）
  function loadSample(silent) {
    textarea.value = SAMPLE;
    filename = 'sample-contract.txt';
    fileLabel.textContent = filename;
    updateCount();
    if (!silent) YJ.ui.toast('合同范本已载入，可以直接审查');
  }

  // 设置加载态（loading）
  function setLoading(loading) {
    submit.classList.toggle('is-loading', loading);
    submit.innerHTML = loading ? '<span class="yj-spinner"></span> 审查中' : '再次审查 <span>→</span>';
  }

  // 仪表图（score）
  function gauge(score) {
    const value = Math.max(8, Math.min(96, Number(score || 0)));
    const angle = value * 3.6;
    $('#riskGauge').style.background = 'conic-gradient(var(--coral) 0deg, var(--coral) ' + angle +
      'deg, var(--line-soft) ' + angle + 'deg)';
    $('#riskScore').textContent = value;
  }

  // 风险等级（level, score）
  function riskLevel(level, score) {
    if (level === 'high' || score >= 70) return ['高风险合同', 'yj-badge--danger'];
    if (level === 'medium' || score >= 40) return ['中等风险', 'yj-badge--warning'];
    return ['风险可控', 'yj-badge--success'];
  }

  // 渲染检查结论（findings）
  function renderFindings(findings) {
    const list = $('#findingList');
    if (!findings || !findings.length) {
      list.innerHTML = YJ.ui.emptyState('没有识别到明显风险', '这不代表合同绝对安全，建议仍然核对权属与费用条款。', '');
      return;
    }
    list.innerHTML = findings.map((finding, index) =>
      '<div class="yj-accordion' + (index === 0 ? ' is-open' : '') + '">' +
      '<button class="yj-accordion__head" type="button" data-acc-head>' +
      '<div class="yj-accordion__title"><span class="yj-accordion__index">' + (index + 1) + '</span>' +
      '<div><h4>' + YJ.ui.escapeHtml(finding.title || finding.type || '条款风险') + '</h4>' +
      '<div class="flex gap-8" style="margin-top:3px">' + YJ.ui.levelBadge(finding.level) +
      '<span class="yj-badge">第 ' + (finding.clauseIndex || 1) + ' 条</span>' +
      '<span class="yj-badge">' + (finding.source === 'rule' ? '规则命中' : finding.source === 'rule+llm' ? '双重检查' : '细致检查') + '</span></div></div></div>' +
      '<svg viewBox="0 0 24 24" fill="none"><path d="m6 9 6 6 6-6" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg></button>' +
      '<div class="yj-accordion__body"><div class="yj-accordion__inner">' +
      '<div class="yj-accordion__quote">“' + YJ.ui.escapeHtml(finding.quote || '') + '”</div>' +
      '<p><strong>为什么有风险：</strong>' + YJ.ui.escapeHtml(finding.reason || '') + '</p>' +
      '<p style="color:var(--teal)"><strong>建议怎么改：</strong>' + YJ.ui.escapeHtml(finding.suggestion || '') + '</p>' +
      '</div></div></div>'
    ).join('');
    list.querySelectorAll('[data-acc-head]').forEach(head => {
      head.addEventListener('click', () => head.closest('.yj-accordion').classList.toggle('is-open'));
    });
  }

  // 渲染（result）
  function render(result) {
    gauge(result.riskScore);
    const level = riskLevel(result.riskLevel, result.riskScore);
    $('#riskLevel').innerHTML = level[0] + ' <span class="yj-badge ' + level[1] + '" style="margin-left:6px">' +
      (result.riskScore >= 70 ? 'HIGH' : result.riskScore >= 40 ? 'MEDIUM' : 'LOW') + '</span>';
    $('#riskSummary').textContent = result.summary || '审查完成，请逐条查看风险条款。';
    $('#riskFindings').textContent = (result.findings || []).length + ' 处风险';
    $('#findingCount').textContent = (result.findings || []).length + ' 条 · 点击展开';
    renderFindings(result.findings || []);
    const missing = result.missingClauses || [];
    $('#missingClauses').innerHTML = missing.length
      ? '<span style="color:var(--moss);font-size:11px;width:100%">合同里没有明确写到的内容：</span>' +
        missing.map(item => '<span class="yj-badge yj-badge--warning">缺 ' + YJ.ui.escapeHtml(item) + '</span>').join('')
      : '';
    if (result.negotiationTips && result.negotiationTips.length) {
      $('#negotiationTips').innerHTML = result.negotiationTips.map(tip => '<li>' + YJ.ui.escapeHtml(tip) + '</li>').join('');
    }
    if (result.knowledge && result.knowledge.length) {
      $('#contractKnowledge').innerHTML = result.knowledge.map(item =>
        '<span class="yj-badge" title="' + YJ.ui.escapeHtml(item.excerpt || '') + '">' +
        YJ.ui.escapeHtml(item.id || 'K') + ' · ' + YJ.ui.escapeHtml(item.section || '') + '</span>'
      ).join('');
    }
    YJ.ui.toast('审查完成，已识别 ' + (result.findings || []).length + ' 处风险');
  }

  // 评价
  async function review() {
    const text = textarea.value.trim();
    if (text.length < 80) {
      YJ.ui.toast('合同内容太短，至少粘贴 80 个字', 'error');
      textarea.focus();
      return;
    }
    setLoading(true);
    try {
      const result = await YJ.api.post('/ai/contract/review', { text, filename });
      render(result);
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
    } finally {
      setLoading(false);
    }
  }

  textarea.addEventListener('input', updateCount);
  $('#loadSample').addEventListener('click', () => loadSample());
  submit.addEventListener('click', review);
  $('#contractFileInput').addEventListener('change', async event => {
    const file = event.target.files && event.target.files[0];
    if (!file) return;
    if (!/\.(txt|md)$/i.test(file.name)) {
      YJ.ui.toast('当前只解析 .txt / .md 文本文件', 'error');
      return;
    }
    try {
      textarea.value = await file.text();
      filename = file.name;
      fileLabel.textContent = filename;
      updateCount();
      YJ.ui.toast('已载入 ' + file.name);
    } catch (e) {
      YJ.ui.toast('文件读取失败，请重试', 'error');
    }
  });

  loadSample(true);
  updateCount();
})();
