/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * config.js：前端运行配置（接口地址、站点信息、本地缓存键）
 */
const apiFromUrl = new URLSearchParams(window.location.search).get('api');
if (apiFromUrl) {
  try { window.localStorage.setItem('yj_api_base', apiFromUrl); } catch (e) { /* WebView 首次启动 */ }
}
window.YJ_CONFIG = {
  API_BASE: (apiFromUrl || window.localStorage.getItem('yj_api_base') ||
    (window.location.protocol === 'file:' ? 'http://10.0.2.2:8080/api' : 'http://localhost:8080/api')).replace(/\/$/, ''),
  WEB_NAME: '悦居 · 全国租房',
  STUDENT: '高亚妮',
  STUDENT_NO: '24001010432',
  TOKEN_KEY: 'yj_token',
  USER_KEY: 'yj_user',
  ROLE_KEY: 'yj_role',
  FAV_KEY: 'yj_favorites_guest',
  /* 高德开放平台「Web端(JS API)」Key；留空时房源地图自动降级为内置瓦片底图 */
  AMAP_KEY: '26ee579539478042849b4df9aa2caa1a',
  /* JS API 2.0 需要安全密钥（控制台 2021-12 之后创建的 Key 必须配），与 Key 成对出现 */
  AMAP_SECURITY_CODE: 'c2a833e7d949c263f9bef797ce1962a2'
};

window.YJ = window.YJ || {};
YJ.config = window.YJ_CONFIG;

