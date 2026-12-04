/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 小区/经纪人/资讯/行情聚合服务：详情页把主体、在租房源与走势放在同一响应里
 */
package com.yueju.service;

import com.yueju.common.BusinessException;
import com.yueju.model.Agent;
import com.yueju.model.Article;
import com.yueju.model.Community;
import com.yueju.model.House;
import com.yueju.repository.CatalogRepository;
import com.yueju.repository.HouseRepository;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CatalogService {

    private final CatalogRepository catalogRepository;
    private final HouseRepository houseRepository;
    private final LogService logService;

    public CatalogService(CatalogRepository catalogRepository, HouseRepository houseRepository,
                          LogService logService) {
        this.catalogRepository = catalogRepository;
        this.houseRepository = houseRepository;
        this.logService = logService;
    }

    public void updateCommunityStatus(Long id, Integer status, Long adminId, HttpServletRequest request) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态只能是 0 或 1");
        }
        if (catalogRepository.findCommunity(id) == null) {
            throw new BusinessException(404, "小区不存在");
        }
        catalogRepository.updateCommunityStatus(id, status);
        logService.record(adminId, "小区管理", status == 1 ? "上线小区" : "下线小区", id,
                "小区状态变更为 " + status, request);
    }

    public void updateAgentStatus(Long id, Integer status, Long adminId, HttpServletRequest request) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态只能是 0 或 1");
        }
        if (catalogRepository.findAgent(id) == null) {
            throw new BusinessException(404, "经纪人不存在");
        }
        catalogRepository.updateAgentStatus(id, status);
        logService.record(adminId, "经纪人管理", status == 1 ? "启用经纪人" : "停用经纪人", id,
                "经纪人状态变更为 " + status, request);
    }

    public void updateArticleStatus(Long id, Integer status, Long adminId, HttpServletRequest request) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态只能是 0 或 1");
        }
        if (catalogRepository.findArticle(id) == null) {
            throw new BusinessException(404, "文章不存在");
        }
        catalogRepository.updateArticleStatus(id, status);
        logService.record(adminId, "内容管理", status == 1 ? "发布文章" : "下线文章", id,
                "文章状态变更为 " + status, request);
    }

    public void deleteArticle(Long id, Long adminId, HttpServletRequest request) {
        if (catalogRepository.findArticle(id) == null) {
            throw new BusinessException(404, "文章不存在");
        }
        catalogRepository.deleteArticle(id);
        logService.record(adminId, "内容管理", "删除文章", id, "删除资讯文章", request);
    }

    public Map<String, Object> communityDetail(Long id) {
        Community community = catalogRepository.findCommunity(id);
        if (community == null || community.getStatus() == null || community.getStatus() == 0) {
            throw new BusinessException(404, "小区不存在或已下线");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("community", community);
        result.put("houses", houseRepository.findByCommunity(id, 9));
        result.put("trend", districtTrend(community.getCityCode(), community.getDistrict()));
        result.put("pois", houseRepository.listPois());
        return result;
    }

    public Map<String, Object> agentDetail(Long id) {
        Agent agent = catalogRepository.findAgent(id);
        if (agent == null || agent.getStatus() == null || agent.getStatus() == 0) {
            throw new BusinessException(404, "经纪人不存在或已停用");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("agent", agent);
        result.put("houses", houseRepository.findByAgent(id, 9));
        return result;
    }

    public Map<String, Object> articleDetail(Long id) {
        Article article = catalogRepository.findArticle(id);
        if (article == null || article.getStatus() == null || article.getStatus() == 0) {
            throw new BusinessException(404, "文章不存在或已下线");
        }
        catalogRepository.incrementArticleViews(id);
        article.setViews((article.getViews() == null ? 0 : article.getViews()) + 1);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("article", article);
        result.put("related", catalogRepository.relatedArticles(article.getCategory(), id, 3));
        return result;
    }

    public Map<String, Object> market() {
        return market(null);
    }

    public Map<String, Object> market(String city) {
        Map<String, Object> result = new LinkedHashMap<>(catalogRepository.marketOverview(city));
        result.put("communities", catalogRepository.featuredCommunities(6, city));
        result.put("agents", catalogRepository.topAgents(4, city));
        return result;
    }

    public List<House> compare(String ids) {
        List<Long> parsed = new ArrayList<>();
        if (ids != null) {
            for (String part : ids.split(",")) {
                try {
                    Long id = Long.valueOf(part.trim());
                    if (!parsed.contains(id)) {
                        parsed.add(id);
                    }
                } catch (NumberFormatException ignored) {
                    // 非法 id 直接跳过，由前端提示可对比数量
                }
            }
        }
        if (parsed.isEmpty()) {
            throw new BusinessException("请选择要对比的房源");
        }
        if (parsed.size() > 4) {
            parsed = parsed.subList(0, 4);
        }
        return houseRepository.findByIds(parsed);
    }

    private List<Map<String, Object>> districtTrend(String cityCode, String district) {
        Map<String, Object> overview = catalogRepository.marketOverview(cityCode);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> districts = (List<Map<String, Object>>) overview.get("districts");
        for (Map<String, Object> item : districts) {
            if (district != null && district.equals(item.get("name"))) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> trend = (List<Map<String, Object>>) item.get("trend");
                return trend;
            }
        }
        return new ArrayList<>();
    }
}
