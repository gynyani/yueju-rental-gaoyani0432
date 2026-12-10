/*
 * 【文件说明】house.js
 * 职责：房源详情逻辑：取 /portal/houses/{id}，渲染图集、配套、预约、收藏、对比
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：house.html
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * house.js：详情按 id 加载、图集（封面 + 厨卫卧与家电配套图）、配套实景、地图、租金测算、预约与租房申请
 */
(function () {
  const id = Number(new URLSearchParams(location.search).get('id') || 1);
  const page = {
    house: null,
    comments: [],
    gallery: [],
    galleryIndex: 0
  };

  const $ = selector => document.querySelector(selector);

  // 明天
  function tomorrow() {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return d.toISOString().slice(0, 10);
  }

  // 渲染元信息（house）
  function renderMeta(house) {
    const items = [
      ['bed', '户型', house.layout],
      ['area', '面积', (house.area || 0) + ' ㎡'],
      ['building', '楼层', (house.floor || '—') + ' / ' + (house.totalFloor || '—') + ' 层'],
      ['compass', '朝向', house.orientation || '—'],
      ['leaf', '装修', house.decoration || '—'],
      ['elevator', '电梯', house.elevator === 1 ? '有电梯' : '无电梯'],
      ['train', '地铁', (house.metroLine || '—') + ' · ' + (house.metroStation || '') + '（' + (house.metroDistance || 0) + ' 米）'],
      ['calendar', '可入住', house.availableDate ? String(house.availableDate).slice(0, 10) : '随时'],
      ['clock', '浏览热度', (house.viewCount || 0) + ' 次']
    ];
    $('#detailMeta').innerHTML = items.map(item =>
      '<div class="gao_detail-meta__item">' + YJ.ui.icon(item[0]) + '<div><span>' + item[1] + '</span><strong>' +
      YJ.ui.escapeHtml(item[2] || '—') + '</strong></div></div>'
    ).join('');
  }

  const SHOT_LABELS = { kitchen: '厨房', bath: '卫生间', bedroom: '卧室', laundry: '洗衣机', fridge: '冰箱' };

  // 截图角标标签文字（src, index, house）
  function shotLabel(src, index, house) {
    const m = /details\/([a-z]+)\//.exec(src);
    if (m && SHOT_LABELS[m[1]]) return SHOT_LABELS[m[1]];
    if (index === 0) return String(house.layout || '').includes('合租') ? '卧室' : '客厅';
    return '图片 ' + (index + 1);
  }

  // 渲染截图（house）
  function renderShots(house) {
    const shots = page.gallery.map((src, index) => ({ src, index, label: shotLabel(src, index, house) }))
      .filter(item => /details\//.test(item.src));
    $('#roomShots').hidden = !shots.length;
    $('#roomShotGrid').innerHTML = shots.map(item =>
      '<button class="yj-room-shot" type="button" data-gallery="' + item.index + '">' +
      '<img src="' + YJ.ui.escapeHtml(item.src) + '" alt="' + YJ.ui.escapeHtml(house.title + ' ' + item.label) + '" loading="lazy">' +
      '<span>' + item.label + '</span></button>'
    ).join('');
    $('#roomShotGrid').onclick = event => {
      const btn = event.target.closest('[data-gallery]');
      if (!btn) return;
      switchGallery(Number(btn.dataset.gallery));
      document.querySelector('.gao_gallery').scrollIntoView({ behavior: 'smooth', block: 'center' });
    };
  }

  // 渲染图集（house）
  function renderGallery(house) {
    const gallery = (house.gallery || house.coverImg || '').split(',').map(s => s.trim()).filter(Boolean);
    page.gallery = gallery;
    $('.gao_gallery__main').classList.toggle('is-empty', !gallery.length);
    if (!gallery.length) {
      $('#galleryMain').removeAttribute('src');
      $('#galleryCount').textContent = '暂无图片';
      $('#galleryLabel').textContent = '暂无封面图';
      $('#galleryThumbs').innerHTML = '';
      $('#galleryPrev').hidden = $('#galleryNext').hidden = true;
      renderShots(house);
      return;
    }
    page.galleryIndex = 0;
    $('#galleryMain').src = page.gallery[0];
    $('#galleryMain').alt = house.title + ' 主图';
    $('#galleryCount').textContent = '1 / ' + page.gallery.length;
    $('#galleryLabel').textContent = shotLabel(page.gallery[0], 0, house);
    $('#galleryThumbs').innerHTML = page.gallery.map((src, index) =>
      '<button class="gao_gallery__thumb' + (index === 0 ? ' is-active' : '') + '" type="button" data-gallery="' + index + '">' +
      '<img src="' + YJ.ui.escapeHtml(src) + '" alt="' + YJ.ui.escapeHtml(house.title + ' ' + shotLabel(src, index, house)) + '" loading="lazy">' +
      '<span class="gao_gallery__tag">' + shotLabel(src, index, house) + '</span></button>'
    ).join('');
    $('#galleryPrev').hidden = $('#galleryNext').hidden = page.gallery.length < 2;
    $('#galleryPrev').onclick = () => switchGallery(page.galleryIndex - 1);
    $('#galleryNext').onclick = () => switchGallery(page.galleryIndex + 1);
    renderShots(house);
    $('#galleryThumbs').onclick = event => {
      const btn = event.target.closest('[data-gallery]');
      if (!btn) return;
      switchGallery(Number(btn.dataset.gallery));
    };
  }

  // 切换图集（index）
  function switchGallery(index) {
    if (!page.gallery.length) return;
    const main = $('#galleryMain');
    page.galleryIndex = (index + page.gallery.length) % page.gallery.length;
    main.classList.add('is-switching');
    setTimeout(() => {
      main.src = page.gallery[page.galleryIndex];
      main.classList.remove('is-switching');
    }, 220);
    $('#galleryCount').textContent = (page.galleryIndex + 1) + ' / ' + page.gallery.length;
    $('#galleryLabel').textContent = shotLabel(page.gallery[page.galleryIndex], page.galleryIndex, page.house || {});
    document.querySelectorAll('.gao_gallery__thumb').forEach((thumb, i) => {
      thumb.classList.toggle('is-active', i === page.galleryIndex);
    });
  }

  // 渲染配套（house）
  function renderFacilities(house) {
    const tags = YJ.ui.splitTags(house.tags);
    const highlights = String(house.highlights || '');
    const list = [
      { icon: 'wifi', label: '宽带', on: true },
      { icon: 'ac', label: '空调', on: true },
      { icon: 'washer', label: '洗衣机', on: true },
      { icon: 'kitchen', label: '冰箱', on: String(house.gallery || '').includes('details/fridge/') || highlights.includes('家电') },
      { icon: 'kitchen', label: '可做饭', on: tags.includes('可做饭') || highlights.includes('厨房') },
      { icon: 'balcony', label: '阳台 / 露台', on: highlights.includes('阳台') || highlights.includes('露台') || tags.includes('露台') },
      { icon: 'elevator', label: '电梯', on: house.elevator === 1 },
      { icon: 'car', label: '停车位', on: tags.includes('车位') || highlights.includes('停车') },
      { icon: 'bath', label: '独立卫浴', on: String(house.layout || '').includes('1卫') || String(house.gallery || '').includes('details/bath/') }
    ];
    $('#facilityGrid').innerHTML = list.map(item =>
      '<div class="gao_facility' + (item.on ? '' : ' is-off') + '">' + YJ.ui.icon(item.icon) + '<span>' + item.label + '</span></div>'
    ).join('');
    $('#facilityCount').textContent = list.filter(item => item.on).length + ' 项可用';
  }

  // 押金月份（rule）
  function depositMonths(rule) {
    if (!rule) return 1;
    if (rule.includes('押二')) return 2;
    if (rule.includes('押一付三')) return 1;
    if (rule.includes('押一付一')) return 1;
    return 1;
  }

  // 渲染计算
  function renderCalc() {
    if (!page.house) return;
    const rent = Number(page.house.monthlyRent || 0);
    const months = Number($('#calcMonths').value || 12);
    const deposit = Number($('#calcDeposit').value || 1);
    const service = Number(page.house.serviceFee || 0);
    const total = rent * (deposit + 1) + service;
    $('#calcTotal').textContent = '¥ ' + YJ.ui.money(total);
    $('#calcDetail').textContent = '押金 ' + YJ.ui.money(rent * deposit) + ' + 首月租金 ' + YJ.ui.money(rent) + '，租期 ' + months + ' 个月';
  }

  // 渲染评论列表（comments, avgScore）
  function renderComments(comments, avgScore) {
    $('#reviewAvg').textContent = comments.length ? '平均 ' + (avgScore || 0) + ' 分 · ' + comments.length + ' 条' : '暂无公开评价';
    $('#reviewList').innerHTML = comments.length ? comments.map(comment =>
      '<div class="gao_review"><div class="gao_review__head"><div class="gao_review__user"><span class="gao_review__avatar">' +
      YJ.ui.escapeHtml((comment.nickname || '租客').slice(0, 1)) + '</span><span>' + YJ.ui.escapeHtml(comment.nickname || '匿名租客') +
      '</span></div>' + YJ.ui.stars(comment.score) + '</div><p>' + YJ.ui.escapeHtml(comment.content) + '</p><div class="gao_review__meta">' +
      YJ.ui.formatDate(comment.createTime) + ' · 已核验租约评价</div></div>'
    ).join('') : '<div class="yj-empty" style="padding:28px">' + YJ.ui.icon('comment') + '<h3>还没有公开评价</h3><p>住过的人还没有留下文字，先去看看房。</p></div>';
  }

  // 渲染地点（house, nearby）
  function renderPoi(house, nearby) {
    const street = house.communityName || house.street || house.district || '房源所在地';
    $('#mapLabel').textContent = street + ' · 悦居房源';
    const groups = nearby && Object.keys(nearby).length ? nearby : {
      '交通': [{ name: house.metroStation || '地铁站', remark: house.metroLine || '', distance: Number(house.metroDistance || 0) / 1000 }]
    };
    renderMap(house, groups, street);
    $('#poiGroups').innerHTML = Object.keys(groups).map(type =>
      '<div class="gao_poi-group"><h4>' + YJ.ui.escapeHtml(type) + '</h4><ul>' +
      (groups[type] || []).map(item => '<li><strong>' + YJ.ui.escapeHtml(item.name) + '</strong>' +
        '<span>' + Number(item.distance || 0).toFixed(1) + ' km</span>' +
        '<small style="display:block;color:var(--moss);font-size:10px">' + YJ.ui.escapeHtml(item.remark || '') + '</small></li>').join('') +
      '</ul></div>'
    ).join('');
  }

  // 渲染映射（house, groups, street）
  function renderMap(house, groups, street) {
    const host = $('#houseMap');
    const lat = Number(house.lat);
    const lng = Number(house.lng);
    if (!host || !YJ.map || !Number.isFinite(lat) || !Number.isFinite(lng) || !lat || !lng) return;
    const markers = [{ lng, lat, label: street, main: true }];
    Object.keys(groups).forEach(type => (groups[type] || []).forEach(item => {
      if (Number(item.lat) && Number(item.lng)) {
        markers.push({ lng: Number(item.lng), lat: Number(item.lat), label: item.name, type });
      }
    }));
    YJ.map.create(host, { lng, lat, zoom: 15, markers });
  }

  // 渲染小区（community）
  function renderCommunity(community) {
    if (!community) return;
    $('#communityBlock').hidden = false;
    $('#communityLink').href = 'community.html?id=' + community.id;
    $('#communityInline').innerHTML =
      '<div class="gao_community-inline__media"><img src="' + YJ.ui.escapeHtml(community.coverImg || ('assets/images/house-0' + ((Number(community.id) || 0) % 8 + 1) + '.jpg')) +
      '" alt="' + YJ.ui.escapeHtml(community.name) + '"></div>' +
      '<div class="gao_community-inline__body"><h3><a href="community.html?id=' + community.id + '">' +
      YJ.ui.escapeHtml(community.name) + '</a></h3>' +
      '<p>' + YJ.ui.escapeHtml(community.intro) + '</p>' +
      '<div class="gao_community-inline__stats">' +
      '<span><b>' + YJ.ui.money(community.avgUnitPrice) + '</b> 元/㎡</span>' +
      '<span><b>' + community.buildYear + '</b> 年建成</span>' +
      '<span><b>' + community.buildingCount + '</b> 栋 / ' + community.householdCount + ' 户</span>' +
      '<span><b>' + Number(community.propertyFee).toFixed(1) + '</b> 元/㎡·月</span>' +
      '<span><b>' + YJ.ui.money(community.rentAvg) + '</b> 元/月套均</span>' +
      '<span><b>' + YJ.ui.money(community.houseCount || 0) + '</b> 套在租</span></div></div>';
  }

  // 渲染经纪人（agent）
  function renderAgent(agent) {
    if (!agent) return;
    $('#agentPanel').hidden = false;
    $('#agentPanel').innerHTML =
      '<span class="yj-eyebrow">专属经纪人</span>' +
      '<div class="gao_agent-panel__head"><span class="gao_agent-card__avatar">' +
      YJ.ui.escapeHtml(String(agent.name).slice(0, 1)) + '</span><div><h3>' + YJ.ui.escapeHtml(agent.name) + '</h3>' +
      '<p>' + YJ.ui.escapeHtml(agent.title) + ' · ' + YJ.ui.escapeHtml(agent.agency) + '</p></div>' +
      '<span class="gao_agent-card__score" style="margin-left:auto">★ ' + Number(agent.rating).toFixed(1) + '</span></div>' +
      '<div class="gao_agent-panel__stats"><div><b>' + agent.years + '</b><small>从业年</small></div>' +
      '<div><b>' + agent.deals + '</b><small>累计成交</small></div>' +
      '<div><b>' + (agent.houseCount || 0) + '</b><small>在租房源</small></div></div>' +
      '<div class="flex gap-8" style="margin-top:14px"><a class="yj-btn yj-btn--ghost yj-btn--sm" href="agent.html?id=' +
      agent.id + '">查看主页</a><a class="yj-btn yj-btn--ghost yj-btn--sm" href="tel:' +
      YJ.ui.escapeHtml(agent.phone || '') + '">拨打电话</a></div>';
  }

  // 填充预约用户
  function fillBookingUser() {
    const user = YJ.api.user();
    if (user) {
      if (!$('#visitName').value) $('#visitName').value = user.nickname || user.name || '';
      if (!$('#visitPhone').value) $('#visitPhone').value = user.phone || '';
    }
    if (!$('#visitDate').value) $('#visitDate').value = tomorrow();
  }

  // 加载
  async function load() {
    if (!Number.isFinite(id) || id <= 0) {
      $('#detailTitle').textContent = '房源编号不正确';
      return;
    }
    try {
      const data = await YJ.api.get('/portal/houses/' + id);
      const house = data.house;
      page.house = house;
      page.comments = data.comments || [];
      document.title = house.title + ' · 悦居租房';
      $('#detailCrumb').textContent = house.title;
      $('#detailTitle').textContent = house.title;
      $('#detailSubtitle').textContent = house.subtitle || '';
      $('#detailPrice').textContent = YJ.ui.money(house.monthlyRent);
      $('#bookingPrice').textContent = YJ.ui.money(house.monthlyRent);
      $('#detailDeposit').textContent = house.depositRule || '押一付一';
      $('#detailTags').innerHTML = '<span class="yj-badge yj-badge--coral">' + YJ.ui.escapeHtml(house.typeName || '整租') +
        '</span><span class="yj-badge">' + YJ.ui.escapeHtml(house.district) + '</span><span class="yj-badge">' +
        YJ.ui.escapeHtml(house.layout) + '</span>';
      $('#detailIntro').textContent = house.intro || '';
      $('#detailHighlights').innerHTML = String(house.highlights || '').split(/[,，]/).filter(Boolean).map(item =>
        '<span class="yj-badge yj-badge--sand">' + YJ.ui.escapeHtml(item.trim()) + '</span>'
      ).join('');
      renderMeta(house);
      renderGallery(house);
      renderFacilities(house);
      renderComments(page.comments, data.avgScore);
      renderPoi(house, data.nearby);
      renderCommunity(data.community);
      renderAgent(data.agent);
      const compareBtn = $('#detailCompare');
      if (compareBtn) {
        compareBtn.dataset.compareId = house.id;
        let compared = false;
        try {
          compared = JSON.parse(localStorage.getItem('yj_compare_v1') || '[]').map(String).indexOf(String(house.id)) >= 0;
        } catch (err) { compared = false; }
        compareBtn.classList.toggle('is-active', compared);
        compareBtn.innerHTML = YJ.ui.icon('copy') + (compared ? '已对比' : '对比');
      }
      $('#detailFav').dataset.favId = house.id;
      $('#calcDeposit').value = depositMonths(house.depositRule);
      renderCalc();

      $('#similarGrid').innerHTML = (data.similar || []).length
        ? YJ.ui.houseCards(data.similar)
        : YJ.ui.emptyState('暂时没有相似房源', '换一个区域看看，或帮你找替代方案。', '<a class="yj-btn" href="houses.html">浏览全部</a>');
      YJ.ui.syncFavorites();
      YJ.ui.initReveal();
      fillBookingUser();
    } catch (e) {
      $('#detailTitle').textContent = '房源加载失败';
      $('#detailIntro').textContent = e.message;
      $('#reviewList').innerHTML = YJ.ui.emptyState('暂时看不到这套房', e.message, '<a class="yj-btn" href="houses.html">回到房源列表</a>');
      YJ.ui.toast(e.message, 'error');
    }
  }

  $('#calcMonths').addEventListener('change', renderCalc);
  $('#calcDeposit').addEventListener('change', renderCalc);

  $('#bookingForm').addEventListener('submit', async event => {
    event.preventDefault();
    if (!YJ.api.token() || YJ.api.role() !== 'tenant') {
      YJ.ui.toast('请先登录租客账号再预约看房', 'error');
      setTimeout(() => { location.href = 'login.html?from=' + encodeURIComponent('house.html?id=' + id); }, 700);
      return;
    }
    const name = $('#visitName').value.trim();
    const phone = $('#visitPhone').value.trim();
    if (!name || !/^1[3-9]\d{9}$/.test(phone)) {
      YJ.ui.toast('请填写称呼和 11 位手机号', 'error');
      return;
    }
    const btn = $('#bookingSubmit');
    btn.classList.add('is-loading');
    btn.innerHTML = '<span class="yj-spinner"></span> 提交中';
    try {
      await YJ.api.post('/viewings', {
        houseId: id,
        name,
        phone,
        visitDate: $('#visitDate').value,
        timeSlot: $('#timeSlot').value,
        remark: $('#visitRemark').value.trim()
      });
      YJ.ui.toast('预约已提交，房东确认后会在“我的”页面显示');
      $('#bookingForm').reset();
      fillBookingUser();
    } catch (e) {
      YJ.ui.toast(e.message, 'error');
    } finally {
      btn.classList.remove('is-loading');
      btn.textContent = '提交预约';
    }
  });

  $('#orderBtn').addEventListener('click', () => {
    if (!YJ.api.token() || YJ.api.role() !== 'tenant') {
      YJ.ui.toast('请先登录租客账号再申请租房', 'error');
      setTimeout(() => { location.href = 'login.html?from=' + encodeURIComponent('house.html?id=' + id); }, 700);
      return;
    }
    if (!page.house) return;
    YJ.ui.openModal({
      title: '申请租下这套房',
      subtitle: page.house.title + ' · ' + YJ.ui.money(page.house.monthlyRent) + ' 元/月',
      body: '<form id="orderForm" class="yj-modal__body">' +
        '<div class="yj-field"><label for="orderStart">起租日期</label><input class="yj-input" id="orderStart" type="date" value="' + tomorrow() + '" required></div>' +
        '<div class="yj-field"><label for="orderMonths">租期（1-24 个月）</label><input class="yj-input" id="orderMonths" type="number" min="1" max="24" value="12" required></div>' +
        '<div class="yj-field"><label for="orderRemark">备注</label><textarea class="yj-textarea" id="orderRemark" placeholder="例如：希望周末签约，需要开租房发票"></textarea></div>' +
        '<div class="gao_booking__note">' + YJ.ui.icon('shield') + '<span>提交后生成待确认订单，后台确认后进入签约流程；本页面不涉及在线支付。</span></div>' +
        '</form>',
      footer: '<button class="yj-btn yj-btn--ghost" type="button" data-modal-close>取消</button>' +
        '<button class="yj-btn yj-btn--coral" type="button" id="orderSubmit">提交申请</button>',
      onOpen() {
        document.getElementById('orderSubmit').addEventListener('click', async () => {
          const startDate = document.getElementById('orderStart').value;
          const months = Number(document.getElementById('orderMonths').value);
          if (!startDate || !months || months < 1 || months > 24) {
            YJ.ui.toast('请填写有效的起租日期和租期', 'error');
            return;
          }
          const submit = document.getElementById('orderSubmit');
          submit.classList.add('is-loading');
          submit.textContent = '提交中…';
          try {
            await YJ.api.post('/orders', {
              houseId: id,
              startDate,
              months,
              remark: document.getElementById('orderRemark').value.trim()
            });
            YJ.ui.closeModal();
            YJ.ui.toast('租房申请已提交，可在“我的”页面跟踪');
          } catch (e) {
            YJ.ui.toast(e.message, 'error');
            submit.classList.remove('is-loading');
            submit.textContent = '提交申请';
          }
        });
      }
    });
  });

  load();
})();
