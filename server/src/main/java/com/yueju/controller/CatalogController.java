/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 内容接口：小区库、经纪人、租房资讯、行情与房源对比
 */
package com.yueju.controller;

import com.yueju.common.PageResult;
import com.yueju.common.Result;
import com.yueju.model.Agent;
import com.yueju.model.Article;
import com.yueju.model.Community;
import com.yueju.model.House;
import com.yueju.service.CatalogService;
import com.yueju.repository.CatalogRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/portal")
public class CatalogController {

    private final CatalogRepository catalogRepository;
    private final CatalogService catalogService;

    public CatalogController(CatalogRepository catalogRepository, CatalogService catalogService) {
        this.catalogRepository = catalogRepository;
        this.catalogService = catalogService;
    }

    @GetMapping("/communities")
    public Result<PageResult<Community>> communities(@RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) String city,
                                                     @RequestParam(required = false) String district,
                                                     @RequestParam(defaultValue = "default") String sort,
                                                     @RequestParam(defaultValue = "1") long pageNum,
                                                     @RequestParam(defaultValue = "12") long pageSize) {
        return Result.ok(catalogRepository.pageCommunities(keyword, city, district, sort, 1, pageNum, pageSize));
    }

    @GetMapping("/communities/{id}")
    public Result<Map<String, Object>> community(@PathVariable Long id) {
        return Result.ok(catalogService.communityDetail(id));
    }

    @GetMapping("/agents")
    public Result<PageResult<Agent>> agents(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String city,
                                            @RequestParam(required = false) String district,
                                            @RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "12") long pageSize) {
        return Result.ok(catalogRepository.pageAgents(keyword, city, district, 1, pageNum, pageSize));
    }

    @GetMapping("/agents/{id}")
    public Result<Map<String, Object>> agent(@PathVariable Long id) {
        return Result.ok(catalogService.agentDetail(id));
    }

    @GetMapping("/articles")
    public Result<PageResult<Article>> articles(@RequestParam(required = false) String category,
                                                @RequestParam(required = false) String city,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(defaultValue = "1") long pageNum,
                                                @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(catalogRepository.pageArticles(category, city, keyword, pageNum, pageSize));
    }

    @GetMapping("/article-categories")
    public Result<List<String>> articleCategories(@RequestParam(required = false) String city) {
        return Result.ok(catalogRepository.articleCategories(city));
    }

    @GetMapping("/articles/{id}")
    public Result<Map<String, Object>> article(@PathVariable Long id) {
        return Result.ok(catalogService.articleDetail(id));
    }

    @GetMapping("/market")
    public Result<Map<String, Object>> market(@RequestParam(defaultValue = "dalian") String city) {
        return Result.ok(catalogService.market(city));
    }

    @GetMapping("/compare")
    public Result<List<House>> compare(@RequestParam(required = false) String ids) {
        return Result.ok(catalogService.compare(ids));
    }
}

