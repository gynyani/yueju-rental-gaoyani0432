/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租客服务：收藏、预约、订单、需求、评价
 */
package com.yueju.service;

import com.yueju.common.BusinessException;
import com.yueju.dto.BookingRequest;
import com.yueju.dto.CommentRequest;
import com.yueju.dto.DemandRequest;
import com.yueju.dto.OrderApplyRequest;
import com.yueju.model.Favorite;
import com.yueju.model.House;
import com.yueju.model.HouseComment;
import com.yueju.model.RentOrder;
import com.yueju.model.RentalDemand;
import com.yueju.model.Viewing;
import com.yueju.repository.BusinessRepository;
import com.yueju.repository.HouseRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class TenantService {

    private final BusinessRepository businessRepository;
    private final HouseRepository houseRepository;

    public TenantService(BusinessRepository businessRepository, HouseRepository houseRepository) {
        this.businessRepository = businessRepository;
        this.houseRepository = houseRepository;
    }

    public Map<String, Object> myOverview(Long userId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("favorites", businessRepository.countFavorites(userId));
        result.put("orders", businessRepository.myOrders(userId).size());
        result.put("viewings", businessRepository.myViewings(userId).size());
        result.put("demands", businessRepository.myDemands(userId).size());
        return result;
    }

    public List<House> favorites(Long userId) {
        List<Favorite> favorites = businessRepository.favoritesByUser(userId);
        if (favorites.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = new ArrayList<>();
        for (Favorite favorite : favorites) {
            ids.add(favorite.getHouseId());
        }
        return houseRepository.findByIds(ids);
    }

    public boolean toggleFavorite(Long userId, Long houseId, boolean favorite) {
        House house = houseRepository.findById(houseId);
        if (house == null) {
            throw new BusinessException(404, "房源不存在");
        }
        if (favorite) {
            businessRepository.addFavorite(userId, houseId);
        } else {
            businessRepository.removeFavorite(userId, houseId);
        }
        return favorite;
    }

    public Viewing book(Long userId, BookingRequest request) {
        House house = houseRepository.findById(request.getHouseId());
        if (house == null || house.getStatus() == null || house.getStatus() == 0) {
            throw new BusinessException("房源不存在或已下架");
        }
        if (request.getVisitDate().isBefore(LocalDate.now())) {
            throw new BusinessException("看房日期不能早于今天");
        }
        Viewing viewing = new Viewing();
        viewing.setUserId(userId);
        viewing.setHouseId(request.getHouseId());
        viewing.setName(request.getName());
        viewing.setPhone(request.getPhone());
        viewing.setVisitDate(request.getVisitDate());
        viewing.setTimeSlot(request.getTimeSlot());
        viewing.setStatus(1);
        viewing.setRemark(request.getRemark());
        Long viewingId = businessRepository.insertViewing(viewing);
        viewing.setId(viewingId);
        return businessRepository.findViewing(viewingId);
    }

    public RentOrder applyOrder(Long userId, OrderApplyRequest request) {
        House house = houseRepository.findById(request.getHouseId());
        if (house == null || house.getStatus() == null || house.getStatus() == 0) {
            throw new BusinessException("房源不存在或已下架");
        }
        if (request.getStartDate().isBefore(LocalDate.now())) {
            throw new BusinessException("起租日期不能早于今天");
        }
        RentOrder order = new RentOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setHouseId(house.getId());
        order.setStartDate(request.getStartDate());
        order.setMonths(request.getMonths());
        order.setMonthlyRent(house.getMonthlyRent());
        order.setDepositAmount(house.getMonthlyRent());
        order.setTotalAmount(house.getMonthlyRent() * request.getMonths() + house.getMonthlyRent());
        order.setStatus(1);
        order.setRemark(request.getRemark());
        Long orderId = businessRepository.insertOrder(order);
        order.setId(orderId);
        return businessRepository.findOrder(orderId);
    }

    public void cancelOrder(Long userId, Long id) {
        RentOrder order = businessRepository.findOrder(id);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(404, "订单不存在");
        }
        if (order.getStatus() != null && (order.getStatus() == 3 || order.getStatus() == 4)) {
            throw new BusinessException("已签约或已完成的订单不能取消，请联系管家");
        }
        businessRepository.updateOrderStatus(id, 5);
    }

    public RentalDemand publishDemand(Long userId, DemandRequest request) {
        if (request.getBudgetMin() != null && request.getBudgetMax() != null
                && request.getBudgetMin() > request.getBudgetMax()) {
            throw new BusinessException("预算下限不能高于上限");
        }
        RentalDemand demand = new RentalDemand();
        demand.setUserId(userId);
        demand.setDemandType(request.getDemandType());
        demand.setDistrict(request.getDistrict());
        demand.setLayout(request.getLayout());
        demand.setBudgetMin(request.getBudgetMin());
        demand.setBudgetMax(request.getBudgetMax());
        demand.setMoveInDate(request.getMoveInDate());
        demand.setContact(request.getContact());
        demand.setPhone(request.getPhone());
        demand.setRemark(request.getRemark());
        demand.setStatus(1);
        demand.setId(businessRepository.insertDemand(demand));
        return demand;
    }

    public HouseComment comment(Long userId, CommentRequest request) {
        House house = houseRepository.findById(request.getHouseId());
        if (house == null) {
            throw new BusinessException(404, "房源不存在");
        }
        HouseComment comment = new HouseComment();
        comment.setUserId(userId);
        comment.setHouseId(request.getHouseId());
        comment.setContent(request.getContent());
        comment.setScore(request.getScore());
        comment.setIsShow(1);
        businessRepository.insertComment(comment);
        return comment;
    }

    public List<RentOrder> myOrders(Long userId) {
        return businessRepository.myOrders(userId);
    }

    public List<Viewing> myViewings(Long userId) {
        return businessRepository.myViewings(userId);
    }

    public List<RentalDemand> myDemands(Long userId) {
        return businessRepository.myDemands(userId);
    }

    public List<HouseComment> myComments(Long userId) {
        return businessRepository.commentsByUser(userId);
    }

    private String generateOrderNo() {
        String base = "RO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String orderNo = base;
        while (businessRepository.existsOrderNo(orderNo)) {
            orderNo = base + String.format("%02d", new Random().nextInt(100));
        }
        return orderNo;
    }
}
