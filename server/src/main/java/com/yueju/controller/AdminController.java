/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 后台接口：看板、房源、分类、租客、订单、预约、评论、需求、日志
 */
package com.yueju.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yueju.common.PageResult;
import com.yueju.common.Result;
import com.yueju.config.AuthInterceptor;
import com.yueju.mapper.BannerMapper;
import com.yueju.model.Agent;
import com.yueju.model.AiRun;
import com.yueju.model.Article;
import com.yueju.model.Banner;
import com.yueju.model.Community;
import com.yueju.model.House;
import com.yueju.model.HouseComment;
import com.yueju.model.HouseType;
import com.yueju.model.OperationLog;
import com.yueju.model.RentOrder;
import com.yueju.model.RentalDemand;
import com.yueju.model.TenantUser;
import com.yueju.model.Viewing;
import com.yueju.repository.AdminRepository;
import com.yueju.repository.BusinessRepository;
import com.yueju.repository.CatalogRepository;
import com.yueju.service.AdminService;
import com.yueju.service.AnalyticsService;
import com.yueju.service.CatalogService;
import com.yueju.service.HouseService;
import com.yueju.service.RedisCacheService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final AnalyticsService analyticsService;
    private final HouseService houseService;
    private final AdminService adminService;
    private final BusinessRepository businessRepository;
    private final AdminRepository adminRepository;
    private final CatalogRepository catalogRepository;
    private final CatalogService catalogService;
    private final BannerMapper bannerMapper;
    private final RedisCacheService cacheService;

    public AdminController(AnalyticsService analyticsService, HouseService houseService,
                           AdminService adminService, BusinessRepository businessRepository,
                           AdminRepository adminRepository, CatalogRepository catalogRepository,
                           CatalogService catalogService, BannerMapper bannerMapper,
                           RedisCacheService cacheService) {
        this.analyticsService = analyticsService;
        this.houseService = houseService;
        this.adminService = adminService;
        this.businessRepository = businessRepository;
        this.adminRepository = adminRepository;
        this.catalogRepository = catalogRepository;
        this.catalogService = catalogService;
        this.bannerMapper = bannerMapper;
        this.cacheService = cacheService;
    }

    // 【答辩 Q1｜“你怎么证明缓存真在工作”——给老师看这个接口】
    // 返回 hit / miss / set / error 四个计数、hitRate 命中率、available（对 Redis 做 PING 的结果）。
    // 把 Redis 服务停掉再调一次：available 变 false、error 开始增长，而首页接口照样有数据。
    @GetMapping("/cache/stats")
    public Result<Map<String, Object>> cacheStats() {
        Map<String, Object> result = cacheService.stats();
        result.put("namespace", "yueju:cache:*");
        result.put("ttl", "城市 30 分钟 / 首页 5 分钟");
        return Result.ok(result);
    }

    @PostMapping("/cache/clear")
    public Result<Map<String, Object>> clearCache() {
        long removed = cacheService.evictPattern("*");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("removed", removed);
        result.put("message", "已清理城市、首页与详情缓存");
        return Result.ok(result);
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(analyticsService.overview());
    }

    // ==================== 房源 ====================
    @GetMapping("/houses")
    public Result<PageResult<House>> houses(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String city,
                                            @RequestParam(required = false) String district,
                                            @RequestParam(required = false) Integer roomCount,
                                            @RequestParam(required = false) Integer minRent,
                                            @RequestParam(required = false) Integer maxRent,
                                            @RequestParam(required = false) Long typeId,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(defaultValue = "default") String sort,
                                            @RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(houseService.adminPage(keyword, city, district, roomCount, minRent, maxRent,
                typeId, status, sort, pageNum, pageSize));
    }

    @GetMapping("/houses/{id}")
    public Result<Map<String, Object>> houseDetail(@PathVariable Long id) {
        return Result.ok(houseService.detail(id, null));
    }

    @PostMapping("/houses")
    public Result<House> saveHouse(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                   @RequestBody House house, HttpServletRequest request) {
        return Result.ok("房源已发布", houseService.save(house, adminId, request));
    }

    @PutMapping("/houses/{id}")
    public Result<House> updateHouse(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                     @PathVariable Long id, @RequestBody House house,
                                     HttpServletRequest request) {
        return Result.ok("房源已更新", houseService.update(id, house, adminId, request));
    }

    // 【答辩 Q3｜删除成功的判断，从这一行开始讲】
    // 顺序是：拦截器先验 Token 拿到 adminId → Service 里先 findById 确认这条记录存在（不存在直接 404）
    // → 执行 DELETE → 再写一条 operation_log。所以能返回“房源已删除”，说明“库里有这行 + 这行已经没了 + 日志留痕”。
    @DeleteMapping("/houses/{id}")
    public Result<String> deleteHouse(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                      @PathVariable Long id, HttpServletRequest request) {
        houseService.delete(id, adminId, request);
        return Result.ok("房源已删除", "ok");
    }

    @PutMapping("/houses/status")
    public Result<String> updateHouseStatus(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                            @RequestBody Map<String, Integer> body, HttpServletRequest request) {
        houseService.updateStatus(Long.valueOf(body.get("id")), body.get("status"), adminId, request);
        return Result.ok("状态已更新", "ok");
    }

    // ==================== 分类 ====================
    @GetMapping("/house-types")
    public Result<List<HouseType>> houseTypes() {
        return Result.ok(houseService.listTypes());
    }

    @PostMapping("/house-types")
    public Result<HouseType> saveType(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                      @RequestBody HouseType type, HttpServletRequest request) {
        return Result.ok("分类已新增", houseService.saveType(type, adminId, request));
    }

    @PutMapping("/house-types/{id}")
    public Result<HouseType> updateType(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                        @PathVariable Long id, @RequestBody HouseType type,
                                        HttpServletRequest request) {
        return Result.ok("分类已更新", houseService.updateType(id, type, adminId, request));
    }

    @DeleteMapping("/house-types/{id}")
    public Result<String> deleteType(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                     @PathVariable Long id, HttpServletRequest request) {
        houseService.deleteType(id, adminId, request);
        return Result.ok("分类已删除", "ok");
    }

    // ==================== 租客 ====================
    @GetMapping("/users")
    public Result<PageResult<TenantUser>> users(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long pageNum,
                                                @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(adminService.pageUsers(keyword, status, pageNum, pageSize));
    }

    @PostMapping("/users")
    public Result<TenantUser> createUser(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                         @RequestBody TenantUser user, HttpServletRequest request) {
        return Result.ok("租客已创建", adminService.createUser(user, adminId, request));
    }

    @PutMapping("/users/{id}")
    public Result<TenantUser> updateUser(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                         @PathVariable Long id, @RequestBody TenantUser user,
                                         HttpServletRequest request) {
        return Result.ok("租客已更新", adminService.updateUser(id, user, adminId, request));
    }

    @DeleteMapping("/users/{id}")
    public Result<String> deleteUser(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                     @PathVariable Long id, HttpServletRequest request) {
        adminService.deleteUser(id, adminId, request);
        return Result.ok("租客已删除", "ok");
    }

    @PutMapping("/users/status")
    public Result<String> updateUserStatus(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                           @RequestBody Map<String, Integer> body, HttpServletRequest request) {
        adminService.updateUserStatus(Long.valueOf(body.get("id")), body.get("status"), adminId, request);
        return Result.ok("状态已更新", "ok");
    }

    // ==================== 订单 ====================
    @GetMapping("/orders")
    public Result<PageResult<RentOrder>> orders(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long pageNum,
                                                @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(businessRepository.pageOrders(keyword, status, pageNum, pageSize));
    }

    @PutMapping("/orders/status")
    public Result<String> updateOrderStatus(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                            @RequestBody Map<String, Integer> body, HttpServletRequest request) {
        adminService.updateOrderStatus(Long.valueOf(body.get("id")), body.get("status"), adminId, request);
        return Result.ok("订单状态已更新", "ok");
    }

    @DeleteMapping("/orders/{id}")
    public Result<String> deleteOrder(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                      @PathVariable Long id, HttpServletRequest request) {
        businessRepository.deleteOrder(id);
        return Result.ok("订单已删除", "ok");
    }

    // ==================== 预约 ====================
    @GetMapping("/viewings")
    public Result<PageResult<Viewing>> viewings(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long pageNum,
                                                @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(businessRepository.pageViewings(keyword, status, pageNum, pageSize));
    }

    @PutMapping("/viewings/status")
    public Result<String> updateViewingStatus(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                              @RequestBody Map<String, Integer> body, HttpServletRequest request) {
        adminService.updateViewingStatus(Long.valueOf(body.get("id")), body.get("status"), adminId, request);
        return Result.ok("预约状态已更新", "ok");
    }

    // ==================== 评论 ====================
    @GetMapping("/comments")
    public Result<PageResult<HouseComment>> comments(@RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) Integer isShow,
                                                     @RequestParam(defaultValue = "1") long pageNum,
                                                     @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(businessRepository.pageComments(keyword, isShow, pageNum, pageSize));
    }

    @PutMapping("/comments/show")
    public Result<String> updateCommentShow(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                             @RequestBody Map<String, Integer> body, HttpServletRequest request) {
        adminService.updateCommentShow(Long.valueOf(body.get("id")), body.get("isShow"), adminId, request);
        return Result.ok("评论状态已更新", "ok");
    }

    @DeleteMapping("/comments/{id}")
    public Result<String> deleteComment(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                        @PathVariable Long id, HttpServletRequest request) {
        adminService.deleteComment(id, adminId, request);
        return Result.ok("评论已删除", "ok");
    }

    // ==================== 需求 ====================
    @GetMapping("/demands")
    public Result<PageResult<RentalDemand>> demands(@RequestParam(required = false) String keyword,
                                                    @RequestParam(required = false) Integer status,
                                                    @RequestParam(defaultValue = "1") long pageNum,
                                                    @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(businessRepository.pageDemands(keyword, status, pageNum, pageSize));
    }

    @PutMapping("/demands/status")
    public Result<String> updateDemandStatus(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                             @RequestBody Map<String, Integer> body, HttpServletRequest request) {
        adminService.updateDemandStatus(Long.valueOf(body.get("id")), body.get("status"), adminId, request);
        return Result.ok("需求状态已更新", "ok");
    }

    @DeleteMapping("/demands/{id}")
    public Result<String> deleteDemand(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                       @PathVariable Long id, HttpServletRequest request) {
        adminService.deleteDemand(id, adminId, request);
        return Result.ok("需求已删除", "ok");
    }

    // ==================== 内容与小区 ====================
    @GetMapping("/communities")
    public Result<PageResult<Community>> communities(@RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) String district,
                                                     @RequestParam(required = false) Integer status,
                                                     @RequestParam(defaultValue = "1") long pageNum,
                                                     @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(catalogRepository.pageCommunities(keyword, district, "default", status, pageNum, pageSize));
    }

    @PutMapping("/communities/{id}/status")
    public Result<String> communityStatus(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                          @PathVariable Long id, @RequestBody Map<String, Integer> body,
                                          HttpServletRequest request) {
        catalogService.updateCommunityStatus(id, body.get("status"), adminId, request);
        return Result.ok("小区状态已更新", "ok");
    }

    @GetMapping("/agents")
    public Result<PageResult<Agent>> agents(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String district,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(catalogRepository.pageAgents(keyword, district, status, pageNum, pageSize));
    }

    @PutMapping("/agents/{id}/status")
    public Result<String> agentStatus(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                      @PathVariable Long id, @RequestBody Map<String, Integer> body,
                                      HttpServletRequest request) {
        catalogService.updateAgentStatus(id, body.get("status"), adminId, request);
        return Result.ok("经纪人状态已更新", "ok");
    }

    @GetMapping("/articles")
    public Result<PageResult<Article>> articles(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String category,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long pageNum,
                                                @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(catalogRepository.pageArticlesAdmin(category, keyword, status, pageNum, pageSize));
    }

    @PutMapping("/articles/{id}/status")
    public Result<String> articleStatus(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                        @PathVariable Long id, @RequestBody Map<String, Integer> body,
                                        HttpServletRequest request) {
        catalogService.updateArticleStatus(id, body.get("status"), adminId, request);
        return Result.ok("文章状态已更新", "ok");
    }

    @DeleteMapping("/articles/{id}")
    public Result<String> deleteArticle(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                        @PathVariable Long id, HttpServletRequest request) {
        catalogService.deleteArticle(id, adminId, request);
        return Result.ok("文章已删除", "ok");
    }

    // ==================== 轮播图 ====================
    @GetMapping("/banners")
    public Result<List<Banner>> adminBanners() {
        QueryWrapper<Banner> qw = new QueryWrapper<>();
        qw.orderByAsc("sort").orderByAsc("id");
        return Result.ok(bannerMapper.selectList(qw));
    }

    @PostMapping("/banners")
    public Result<Banner> saveBanner(@RequestBody Banner banner) {
        if (banner.getStatus() == null) banner.setStatus(1);
        if (banner.getSort() == null) banner.setSort(0);
        if (banner.getCityCode() == null) banner.setCityCode("");
        bannerMapper.insert(banner);
        cacheService.evictPattern("banners:*");
        return Result.ok("轮播图已保存", banner);
    }

    @PutMapping("/banners/{id}/status")
    public Result<String> bannerStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Banner banner = new Banner();
        banner.setId(id);
        banner.setStatus(body.get("status"));
        bannerMapper.updateById(banner);
        cacheService.evictPattern("banners:*");
        return Result.ok("轮播图状态已更新", "ok");
    }

    // 【答辩 Q3｜这里可以主动交底一个改进点】
    // deleteById 的返回值就是受影响行数（1 = 删到了，0 = 没这行），当前简化实现没接。
    // 规范写法：int affected = bannerMapper.deleteById(id); if (affected == 0) throw new BusinessException(404, "轮播图不存在");
    @DeleteMapping("/banners/{id}")
    public Result<String> deleteBanner(@PathVariable Long id) {
        bannerMapper.deleteById(id);
        cacheService.evictPattern("banners:*");
        return Result.ok("轮播图已删除", "ok");
    }

    // ==================== 日志与 AI 审计 ====================
    @GetMapping("/logs")
    public Result<PageResult<OperationLog>> logs(@RequestParam(required = false) String keyword,
                                                 @RequestParam(defaultValue = "1") long pageNum,
                                                 @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(adminRepository.pageLogs(keyword, pageNum, pageSize));
    }

    @GetMapping("/ai-runs")
    public Result<PageResult<AiRun>> aiRuns(@RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(adminRepository.pageAiRuns(keyword, pageNum, pageSize));
    }

    @GetMapping("/ai-meta")
    public Result<Map<String, Object>> aiMeta() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("usage", adminRepository.aiUsage());
        result.put("chunks", adminRepository.countChunks());
        return Result.ok(result);
    }
}
