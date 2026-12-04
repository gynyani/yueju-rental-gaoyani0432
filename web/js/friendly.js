/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-04
 * 悦居网页端：动态内容也使用自然、亲切的功能名称。
 */
(function () {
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
  var timer = 0;
  function scheduleClean() {
    clearTimeout(timer);
    timer = setTimeout(function () { cleanNode(document.body); }, 70);
  }
  cleanNode(document.body);
  if (document.body && window.MutationObserver) {
    new MutationObserver(scheduleClean).observe(document.body, { childList: true, subtree: true });
  }
})();
