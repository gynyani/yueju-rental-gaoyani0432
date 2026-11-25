/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租客接口：收藏、预约、订单、需求、评价
 */
package com.yueju.controller;

import com.yueju.common.Result;
import com.yueju.config.AuthInterceptor;
import com.yueju.dto.BookingRequest;
import com.yueju.dto.CommentRequest;
import com.yueju.dto.DemandRequest;
import com.yueju.dto.OrderApplyRequest;
import com.yueju.model.House;
import com.yueju.model.HouseComment;
import com.yueju.model.RentOrder;
import com.yueju.model.RentalDemand;
import com.yueju.model.Viewing;
import com.yueju.service.TenantService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping("/users/overview")
    public Result<Map<String, Object>> overview(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId) {
        return Result.ok(tenantService.myOverview(userId));
    }

    @GetMapping("/favorites")
    public Result<List<House>> favorites(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId) {
        return Result.ok(tenantService.favorites(userId));
    }

    @PostMapping("/favorites")
    public Result<Boolean> addFavorite(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                       @RequestBody Map<String, Long> body) {
        Long houseId = body == null ? null : body.get("houseId");
        if (houseId == null) {
            return Result.fail(400, "缺少 houseId");
        }
        return Result.ok("已收藏", tenantService.toggleFavorite(userId, houseId, true));
    }

    @DeleteMapping("/favorites/{houseId}")
    public Result<Boolean> removeFavorite(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                          @PathVariable Long houseId) {
        return Result.ok("已取消收藏", tenantService.toggleFavorite(userId, houseId, false));
    }

    @PostMapping("/viewings")
    public Result<Viewing> book(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                @Valid @RequestBody BookingRequest request) {
        return Result.ok("预约成功，管家会与你确认", tenantService.book(userId, request));
    }

    @GetMapping("/viewings/my")
    public Result<List<Viewing>> myViewings(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId) {
        return Result.ok(tenantService.myViewings(userId));
    }

    @PostMapping("/orders")
    public Result<RentOrder> apply(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                   @Valid @RequestBody OrderApplyRequest request) {
        return Result.ok("申请已提交", tenantService.applyOrder(userId, request));
    }

    @GetMapping("/orders/my")
    public Result<List<RentOrder>> myOrders(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId) {
        return Result.ok(tenantService.myOrders(userId));
    }

    @PutMapping("/orders/{id}/cancel")
    public Result<String> cancel(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                 @PathVariable Long id) {
        tenantService.cancelOrder(userId, id);
        return Result.ok("订单已取消", "ok");
    }

    @PostMapping("/demands")
    public Result<RentalDemand> demand(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                       @Valid @RequestBody DemandRequest request) {
        return Result.ok("需求已发布", tenantService.publishDemand(userId, request));
    }

    @GetMapping("/demands/my")
    public Result<List<RentalDemand>> myDemands(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId) {
        return Result.ok(tenantService.myDemands(userId));
    }

    @PostMapping("/comments")
    public Result<HouseComment> comment(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                        @Valid @RequestBody CommentRequest request) {
        return Result.ok("评价已发布", tenantService.comment(userId, request));
    }

    @GetMapping("/comments/my")
    public Result<List<HouseComment>> myComments(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId) {
        return Result.ok(tenantService.myComments(userId));
    }

    @GetMapping("/users/summary")
    public Result<Map<String, Object>> summary(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("overview", tenantService.myOverview(userId));
        return Result.ok(result);
    }
}
