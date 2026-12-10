/*
 * 【文件说明】demand.js
 * 职责：求租需求登记：表单校验与本地提示
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：demand.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * demand.js：发布租房需求、读取我的需求列表与状态展示
 */
(function () {
  const list = document.getElementById('demandList');
  const summary = document.getElementById('demandSummary');
  const form = document.getElementById('demandForm');
  const submit = document.getElementById('demandSubmit');

  // 状态徽标（status）
  function statusBadge(status) {
    const map = { 1: ['待匹配', 'warning'], 2: ['已匹配', 'success'], 3: ['已关闭', 'sand'] };
    const item = map[Number(status)] || map[1];
    return '<span class="yj-badge yj-badge--' + item[1] + '">' + item[0] + '</span>';
  }

  // 预填
  function prefill() {
    const user = YJ.api.user();
    if (user) {
      document.getElementById('demandContact').value = user.nickname || user.name || '';
      document.getElementById('demandPhone').value = user.phone || '';
    }
    const date = new Date();
    date.setDate(date.getDate() + 14);
    document.getElementById('demandMoveIn').value = date.toISOString().slice(0, 10);
  }

  // 渲染（items）
  function render(items) {
    if (!items.length) {
      list.innerHTML = YJ.ui.emptyState('还没有发布需求', '把区域、预算和入住时间写清楚，后台会把它放进匹配池。', '');
      return;
    }
    list.innerHTML = items.map(item => {
      const budget = (item.budgetMin || 0) + ' - ' + (item.budgetMax || '不限') + ' 元/月';
      return '<article class="gao_demand-item">' +
        '<div class="gao_demand-item__head"><div><h3>' + YJ.ui.escapeHtml(item.district) + ' · ' +
        YJ.ui.escapeHtml(item.layout || '户型不限') + '</h3><div class="gao_demand-item__meta">' +
        '<span class="yj-badge">' + YJ.ui.escapeHtml(item.demandType || '整租') + '</span>' +
        '<span class="yj-badge yj-badge--coral">' + YJ.ui.money(item.budgetMin) + ' - ' + (item.budgetMax ? YJ.ui.money(item.budgetMax) : '不限') + ' 元/月</span>' +
        '<span class="yj-badge">' + (item.moveInDate ? YJ.ui.formatDate(item.moveInDate) + ' 入住' : '入住时间待定') + '</span></div></div>' +
        statusBadge(item.status) + '</div>' +
        '<div class="gao_demand-item__remark">' + YJ.ui.escapeHtml(item.remark || '暂未填写补充说明') + '</div>' +
        '<div class="between" style="margin-top:10px;color:var(--moss);font-size:10px">' +
        '<span>联系人：' + YJ.ui.escapeHtml(item.contact) + ' · ' + YJ.ui.escapeHtml(item.phone) + '</span>' +
        '<span>' + YJ.ui.formatDate(item.createTime, true) + '</span></div></article>';
    }).join('');
  }

  // 加载
  async function load() {
    if (!YJ.api.token() || YJ.api.role() !== 'tenant') {
      summary.textContent = '请先登录租客账号查看自己发布的需求';
      list.innerHTML = YJ.ui.emptyState('还没有登录', '登录后可以发布需求，并在后台匹配池里跟踪状态。',
        '<a class="yj-btn yj-btn--coral" href="login.html">去登录</a>');
      return;
    }
    list.innerHTML = '<div class="yj-skeleton" style="height:140px"></div><div class="yj-skeleton" style="height:140px"></div>';
    try {
      const items = await YJ.api.get('/demands/my');
      summary.textContent = '共 ' + items.length + ' 条需求，状态由后台更新';
      render(items || []);
    } catch (e) {
      list.innerHTML = YJ.ui.emptyState('需求列表加载失败', e.message, '<button class="yj-btn" onclick="location.reload()">重试</button>');
      summary.textContent = '加载失败';
    }
  }

  form.addEventListener('submit', async event => {
    event.preventDefault();
    if (!YJ.api.token() || YJ.api.role() !== 'tenant') {
      YJ.ui.toast('请先登录租客账号再发布需求', 'error');
      setTimeout(() => { location.href = 'login.html?from=demand.html'; }, 700);
      return;
    }
    const district = document.getElementById('demandDistrict').value;
    const contact = document.getElementById('demandContact').value.trim();
    const phone = document.getElementById('demandPhone').value.trim();
    const min = document.getElementById('demandMin').value;
    const max = document.getElementById('demandMax').value;
    if (!district || !contact || !/^1[3-9]\d{9}$/.test(phone)) {
      YJ.ui.toast('请填完整区域、联系人和 11 位手机号', 'error');
      return;
    }
    if (min && max && Number(min) > Number(max)) {
      YJ.ui.toast('预算下限不能高于上限', 'error');
      return;
    }
    submit.classList.add('is-loading');
    submit.innerHTML = '<span class="yj-spinner"></span> 发布中';
    try {
      await YJ.api.post('/demands', {
        demandType: document.getElementById('demandType').value,
        district,
        layout: document.getElementById('demandLayout').value,
        budgetMin: min ? Number(min) : null,
        budgetMax: max ? Number(max) : null,
        moveInDate: document.getElementById('demandMoveIn').value || null,
        contact,
        phone,
        remark: document.getElementById('demandRemark').value.trim()
      });
      YJ.ui.toast('需求已发布，后台会在匹配池中看到');
      document.getElementById('demandRemark').value = '';
      await load();
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
    } finally {
      submit.classList.remove('is-loading');
      submit.textContent = '发布需求';
    }
  });

  document.getElementById('demandRefresh').addEventListener('click', load);
  prefill();
  load();
})();
