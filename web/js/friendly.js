/*
 * 【文件说明】friendly.js
 * 职责：全站装饰增强：页脚插画与细节，不改业务数据
 * 依赖：config/api/ui（必须在本文件之前加载）
 * 被引用：所有页面最后加载
 * 写法约定：整体用 IIFE 包起来，只把需要对外的方法挂到 window.YJ，避免污染全局
 */

/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-04
 * 悦居网页端：动态内容也使用自然、亲切的功能名称。
 */
(function () {
  // 温馨皮肤文字（value）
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
  // 清洗节点（root）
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
  // 排期清洗
  function scheduleClean() {
    clearTimeout(timer);
    timer = setTimeout(function () { cleanNode(document.body); }, 70);
  }
  cleanNode(document.body);
  if (document.body && window.MutationObserver) {
    new MutationObserver(scheduleClean).observe(document.body, { childList: true, subtree: true });
  }
})();
