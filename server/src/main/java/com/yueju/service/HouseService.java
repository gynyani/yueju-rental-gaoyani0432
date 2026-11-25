/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源服务：门户检索、详情聚合、后台 CRUD
 */
package com.yueju.service;

import com.yueju.common.BusinessException;
import com.yueju.common.PageResult;
import com.yueju.model.House;
import com.yueju.model.HouseType;
import com.yueju.repository.BusinessRepository;
import com.yueju.repository.HouseRepository;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HouseService {

    private final HouseRepository houseRepository;
    private final BusinessRepository businessRepository;
    private final LogService logService;

    public HouseService(HouseRepository houseRepository, BusinessRepository businessRepository, LogService logService) {
        this.houseRepository = houseRepository;
        this.businessRepository = businessRepository;
        this.logService = logService;
    }

    public PageResult<House> portalPage(String keyword, String district, Integer roomCount,
                                        Integer minRent, Integer maxRent, String metro, String tag,
                                        Long typeId, String sort, long pageNum, long pageSize) {
        return houseRepository.page(keyword, district, roomCount, minRent, maxRent, metro, tag,
                typeId, House.STATUS_ONLINE, sort, pageNum, Math.min(pageSize, 24));
    }

    public Map<String, Object> detail(Long id, Long userId) {
        House house = houseRepository.findById(id);
        if (house == null) {
            throw new BusinessException(404, "房源不存在或已下架");
        }
        if (house.getStatus() == null || house.getStatus() == 0) {
            throw new BusinessException(404, "该房源已下架");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("house", house);
        result.put("comments", businessRepository.commentsByHouse(id));
        result.put("avgScore", businessRepository.avgCommentScore(id));
        result.put("favorite", userId != null && businessRepository.existsFavorite(userId, id));
        result.put("similar", houseRepository.findSimilar(id, house.getDistrict(), house.getMonthlyRent(), 3));
        result.put("prev", houseRepository.findNeighbor(id, false));
        result.put("next", houseRepository.findNeighbor(id, true));
        result.put("gallery", splitGallery(house.getGallery()));
        return result;
    }

    public List<String> splitGallery(String gallery) {
        if (gallery == null || gallery.isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.asList(gallery.split(","));
    }

    public Map<String, Object> homeData() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("featured", houseRepository.findFeatured(6));
        List<Map<String, Object>> districts = houseRepository.districtDistribution();
        result.put("districts", districts);
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("onlineHouses", houseRepository.countOnline());
        stats.put("districts", districts.size());
        stats.put("avgRent", houseRepository.avgRent());
        stats.put("favorites", businessRepository.totalFavorites());
        result.put("stats", stats);
        result.put("types", houseRepository.listTypes());
        return result;
    }

    public PageResult<House> adminPage(String keyword, String district, Integer roomCount, Integer minRent,
                                      Integer maxRent, Long typeId, Integer status, String sort,
                                      long pageNum, long pageSize) {
        return houseRepository.page(keyword, district, roomCount, minRent, maxRent, null, null,
                typeId, status, sort, pageNum, pageSize);
    }

    public House save(House house, Long adminId, HttpServletRequest request) {
        validate(house);
        if (house.getTypeId() == null) {
            house.setTypeId(1L);
        }
        if (house.getCoverImg() == null || house.getCoverImg().isBlank()) {
            house.setCoverImg("assets/images/house-01.jpg");
        }
        if (house.getGallery() == null || house.getGallery().isBlank()) {
            house.setGallery(house.getCoverImg());
        }
        if (house.getStatus() == null) {
            house.setStatus(1);
        }
        if (house.getFeatured() == null) {
            house.setFeatured(0);
        }
        if (house.getPublishTime() == null) {
            house.setPublishTime(LocalDate.now());
        }
        Long id = houseRepository.insert(house);
        house.setId(id);
        logService.record(adminId, "房源管理", "新增房源", id,
                "发布房源：" + house.getTitle(), request);
        return houseRepository.findById(id);
    }

    public House update(Long id, House house, Long adminId, HttpServletRequest request) {
        if (houseRepository.findById(id) == null) {
            throw new BusinessException(404, "房源不存在");
        }
        validate(house);
        house.setId(id);
        houseRepository.update(id, house);
        logService.record(adminId, "房源管理", "修改房源", id,
                "更新房源：" + house.getTitle(), request);
        return houseRepository.findById(id);
    }

    public void delete(Long id, Long adminId, HttpServletRequest request) {
        House house = houseRepository.findById(id);
        if (house == null) {
            throw new BusinessException(404, "房源不存在");
        }
        houseRepository.delete(id);
        logService.record(adminId, "房源管理", "删除房源", id,
                "删除房源：" + house.getTitle(), request);
    }

    public void updateStatus(Long id, Integer status, Long adminId, HttpServletRequest request) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态只能是 0 或 1");
        }
        houseRepository.updateStatus(id, status);
        logService.record(adminId, "房源管理", status == 1 ? "上架房源" : "下架房源", id,
                "房源状态变更为 " + status, request);
    }

    private void validate(House house) {
        if (house == null) {
            throw new BusinessException("房源信息不能为空");
        }
        if (house.getTitle() == null || house.getTitle().trim().isEmpty()) {
            throw new BusinessException("请填写房源标题");
        }
        if (house.getDistrict() == null || house.getDistrict().trim().isEmpty()) {
            throw new BusinessException("请选择所在区域");
        }
        if (house.getMonthlyRent() == null || house.getMonthlyRent() <= 0) {
            throw new BusinessException("月租必须大于 0");
        }
        if (house.getArea() == null || house.getArea().doubleValue() <= 0) {
            throw new BusinessException("请填写建筑面积");
        }
        if (house.getLayout() == null || house.getLayout().trim().isEmpty()) {
            throw new BusinessException("请填写户型");
        }
    }

    public List<HouseType> listTypes() {
        return houseRepository.listTypes();
    }

    public HouseType saveType(HouseType type, Long adminId, HttpServletRequest request) {
        if (type.getTypeName() == null || type.getTypeName().trim().isEmpty()) {
            throw new BusinessException("请填写分类名称");
        }
        Long id = houseRepository.insertType(type);
        type.setId(id);
        logService.record(adminId, "分类管理", "新增分类", id,
                "新增分类：" + type.getTypeName(), request);
        return type;
    }

    public HouseType updateType(Long id, HouseType type, Long adminId, HttpServletRequest request) {
        if (houseRepository.findType(id) == null) {
            throw new BusinessException(404, "分类不存在");
        }
        if (type.getTypeName() == null || type.getTypeName().trim().isEmpty()) {
            throw new BusinessException("请填写分类名称");
        }
        houseRepository.updateType(id, type);
        logService.record(adminId, "分类管理", "修改分类", id,
                "更新分类：" + type.getTypeName(), request);
        return houseRepository.findType(id);
    }

    public void deleteType(Long id, Long adminId, HttpServletRequest request) {
        if (houseRepository.countByType(id) > 0) {
            throw new BusinessException("该分类下还有房源，不能删除");
        }
        houseRepository.deleteType(id);
        logService.record(adminId, "分类管理", "删除分类", id, "删除房源分类", request);
    }
}
