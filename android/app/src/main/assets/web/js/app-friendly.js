/* 悦居安卓端：手机底部导航与少量交互增强，不改变现有业务逻辑。 */
(function () {
  var path = location.pathname.split('/').pop() || 'index.html';

  // 动态接口内容也统一使用生活化说法；只改文字节点，不触碰脚本和接口地址。
  function friendlyText(value) {
    return String(value || '')
      .replace(/Qwen[\w-]*/gi, '照片分析')
      .replace(/DeepSeek[\w-]*/gi, '选房顾问')
      .replace(/大模型|多模态/g, '分析服务')
      .replace(/模型/g, '分析')
      .replace(/演示/g, '')
      .replace(/\bAgent\b/gi, '选房顾问')
      .replace(/\bRAG\b/gi, '知识参考')
      .replace(/\bLLM\b/gi, '')
      .replace(/\btokens?\b/gi, '用量')
      .replace(/\bAI\b\s*/gi, '');
  }
  function cleanNode(root) {
    if (!root) return;
    var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
      acceptNode: function (node) {
        if (!node.nodeValue || !node.parentElement) return NodeFilter.FILTER_REJECT;
        var tag = node.parentElement.tagName;
        return tag === 'SCRIPT' || tag === 'STYLE' ? NodeFilter.FILTER_REJECT : NodeFilter.FILTER_ACCEPT;
      }
    });
    var nodes = [];
    while (walker.nextNode()) nodes.push(walker.currentNode);
    nodes.forEach(function (node) {
      var next = friendlyText(node.nodeValue);
      if (next !== node.nodeValue) node.nodeValue = next;
    });
    if (root.querySelectorAll) {
      root.querySelectorAll('[placeholder],[title],[alt]').forEach(function (el) {
        ['placeholder', 'title', 'alt'].forEach(function (name) {
          if (el.hasAttribute && el.hasAttribute(name)) {
            var current = el.getAttribute(name);
            var next = friendlyText(current);
            if (next !== current) el.setAttribute(name, next);
          }
        });
      });
    }
  }
  var cleanTimer = 0;
  function scheduleClean() {
    clearTimeout(cleanTimer);
    cleanTimer = setTimeout(function () { cleanNode(document.body); }, 70);
  }
  cleanNode(document.body);
  if (document.body && window.MutationObserver) {
    new MutationObserver(scheduleClean).observe(document.body, { childList: true, subtree: true });
  }

  if (path === 'welcome.html' || path === 'admin.html') return;

  function appendQuery(href) {
    var api = '';
    try { api = localStorage.getItem('yj_api_base') || ''; } catch (e) {}
    if (!api) return href;
    return href + (href.indexOf('?') >= 0 ? '&' : '?') + 'api=' + encodeURIComponent(api);
  }

  var items = [
    { href: 'index.html', icon: '⌂', text: '首页', match: ['index.html', 'cities.html', 'city.html'] },
    { href: 'houses.html', icon: '⌕', text: '找房', match: ['houses.html', 'house.html', 'communities.html', 'community.html', 'compare.html'] },
    { href: 'ai-advisor.html', icon: '✦', text: '帮你选', match: ['ai-advisor.html', 'ai-vision.html', 'ai-contract.html', 'demand.html'] },
    { href: 'favorites.html', icon: '♡', text: '收藏', match: ['favorites.html'] },
    { href: 'me.html', icon: '☺', text: '我的', match: ['me.html', 'login.html', 'register.html'] }
  ];
  var nav = document.createElement('nav');
  nav.className = 'app-tabbar';
  nav.setAttribute('aria-label', '手机快捷导航');
  items.forEach(function (item) {
    var link = document.createElement('a');
    link.href = appendQuery(item.href);
    link.className = item.match.indexOf(path) >= 0 ? 'is-active' : '';
    link.innerHTML = '<span aria-hidden="true">' + item.icon + '</span><span>' + item.text + '</span>';
    nav.appendChild(link);
  });
  document.body.appendChild(nav);
  document.body.classList.add('has-app-tabbar');

  if (path === 'houses.html') {
    var aside = document.querySelector('.gao_list-aside');
    if (aside) {
      var filterButton = document.createElement('button');
      filterButton.type = 'button';
      filterButton.className = 'app-filter-toggle';
      filterButton.innerHTML = '筛选房源 <span>⌄</span>';
      filterButton.setAttribute('aria-expanded', 'false');
      aside.classList.add('app-collapsed');
      aside.parentNode.insertBefore(filterButton, aside);
      filterButton.addEventListener('click', function () {
        var collapsed = aside.classList.toggle('app-collapsed');
        filterButton.setAttribute('aria-expanded', String(!collapsed));
        filterButton.innerHTML = (collapsed ? '筛选房源 <span>⌄</span>' : '收起筛选 <span>⌃</span>');
      });
    }
  }

  // 原网页菜单保留全部页面；底部导航只承担高频入口。
  document.querySelectorAll('.gao_menu a').forEach(function (link) {
    var text = (link.textContent || '').trim();
    if (/选房/.test(text)) link.textContent = '帮你选房';
    if (/合同/.test(text)) link.textContent = '合同检查';
  });

  // 点击菜单后自动收起，避免遮住手机内容。
  document.querySelectorAll('.gao_menu a').forEach(function (link) {
    link.addEventListener('click', function () {
      var menu = document.querySelector('.gao_menu');
      if (menu) menu.classList.remove('is-open');
    });
  });
})();
