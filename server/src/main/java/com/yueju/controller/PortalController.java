/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 门户接口：首页、列表、详情、筛选元数据
 */
package com.yueju.controller;

import com.yueju.common.PageResult;
import com.yueju.common.Result;
import com.yueju.model.House;
import com.yueju.model.HouseComment;
import com.yueju.service.HouseService;
import com.yueju.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/portal")
public class PortalController {

    private final HouseService houseService;
    private final JwtUtil jwtUtil;

    public PortalController(HouseService houseService, JwtUtil jwtUtil) {
        this.houseService = houseService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/home")
    public Result<Map<String, Object>> home() {
        return Result.ok(houseService.homeData());
    }

    @GetMapping("/houses")
    public Result<PageResult<House>> houses(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String district,
                                            @RequestParam(required = false) Integer roomCount,
                                            @RequestParam(required = false) Integer minRent,
                                            @RequestParam(required = false) Integer maxRent,
                                            @RequestParam(required = false) String metro,
                                            @RequestParam(required = false) String tag,
                                            @RequestParam(required = false) Long typeId,
                                            @RequestParam(defaultValue = "default") String sort,
                                            @RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "9") long pageSize) {
        return Result.ok(houseService.portalPage(keyword, district, roomCount, minRent, maxRent,
                metro, tag, typeId, sort, pageNum, pageSize));
    }

    @GetMapping("/houses/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id, HttpServletRequest request) {
        Long userId = optionalUserId(request);
        return Result.ok(houseService.detail(id, userId));
    }

    @GetMapping("/houses/{id}/comments")
    public Result<List<HouseComment>> comments(@PathVariable Long id) {
        Map<String, Object> detail = houseService.detail(id, null);
        @SuppressWarnings("unchecked")
        List<HouseComment> comments = (List<HouseComment>) detail.get("comments");
        return Result.ok(comments);
    }

    @GetMapping("/meta")
    public Result<Map<String, Object>> meta() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("types", houseService.listTypes());
        result.put("districts", houseService.homeData().get("districts"));
        return Result.ok(result);
    }

    private Long optionalUserId(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        try {
            Claims claims = jwtUtil.parse(header.substring(7).trim());
            if (JwtUtil.ROLE_TENANT.equals(claims.get("role", String.class))) {
                return Long.valueOf(claims.getSubject());
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }
}
