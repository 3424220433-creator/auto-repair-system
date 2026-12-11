package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.common.PageResult;
import com.autorepair.dto.VehicleRequest;
import com.autorepair.entity.User;
import com.autorepair.entity.Vehicle;
import com.autorepair.entity.WorkOrder;
import com.autorepair.enums.WorkOrderStatus;
import com.autorepair.mapper.VehicleMapper;
import com.autorepair.mapper.WorkOrderMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.VehicleHistoryResponse;
import com.autorepair.vo.VehicleResponse;
import com.autorepair.vo.WorkOrderResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VehicleService {
    private final VehicleMapper vehicleMapper;
    private final UserService userService;
    private final WorkOrderMapper workOrderMapper;
    private final ReferenceLookupService referenceLookupService;

    public PageResult<VehicleResponse> list(long page, long size, String plateNumber) {
        LoginUser current = SecurityUtils.currentUser();
        QueryWrapper<Vehicle> wrapper = new QueryWrapper<>();
        boolean staffView = current.hasAnyRole("ADMIN", "ADVISOR", "TECHNICIAN",
                "PARTS_MANAGER", "INSPECTOR", "CASHIER");
        if (!staffView && current.hasRole("OWNER")) {
            wrapper.eq("owner_id", current.getUserId());
        }
        if (StringUtils.hasText(plateNumber)) {
            wrapper.like("plate_number", plateNumber);
        }
        wrapper.orderByDesc("id");
        Page<Vehicle> result = vehicleMapper.selectPage(new Page<>(page, size), wrapper);
        List<VehicleResponse> records = referenceLookupService.enrichVehicles(result.getRecords());
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    public VehicleResponse get(Long id) {
        Vehicle vehicle = requireVehicle(id);
        checkOwnership(vehicle);
        return referenceLookupService.enrichVehicle(vehicle);
    }

    public VehicleHistoryResponse history(Long id) {
        Vehicle vehicle = requireVehicle(id);
        checkOwnership(vehicle);
        LoginUser current = SecurityUtils.currentUser();
        QueryWrapper<WorkOrder> wrapper = new QueryWrapper<WorkOrder>().eq("vehicle_id", id);
        if (!current.hasAnyRole("ADMIN", "ADVISOR", "INSPECTOR", "CASHIER", "PARTS_MANAGER", "OWNER")
                && current.hasRole("TECHNICIAN")) {
            wrapper.eq("technician_id", current.getUserId());
        }
        wrapper.orderByDesc("id");
        List<WorkOrder> rawOrders = workOrderMapper.selectList(wrapper);
        List<WorkOrderResponse> orders = referenceLookupService.enrichWorkOrders(rawOrders);
        long completedCount = rawOrders.stream()
                .filter(o -> WorkOrderStatus.DELIVERED.name().equals(o.getStatus()))
                .count();
        long totalSpentCents = rawOrders.stream()
                .filter(o -> WorkOrderStatus.DELIVERED.name().equals(o.getStatus())
                        || WorkOrderStatus.PENDING_DELIVERY.name().equals(o.getStatus()))
                .mapToLong(o -> o.getActualTotalCents() == null ? 0L : o.getActualTotalCents())
                .sum();
        return new VehicleHistoryResponse(
                referenceLookupService.enrichVehicle(vehicle),
                orders.size(),
                completedCount,
                totalSpentCents,
                orders
        );
    }

    public VehicleResponse create(VehicleRequest request) {
        LoginUser current = SecurityUtils.currentUser();
        Long ownerId = current.hasRole("OWNER") && !current.hasAnyRole("ADMIN", "ADVISOR")
                ? current.getUserId() : request.getOwnerId();
        if (ownerId == null) {
            throw BusinessException.badRequest("车主ID不能为空");
        }
        User owner = userService.requireUser(ownerId);
        if (!Boolean.TRUE.equals(owner.getEnabled())) {
            throw BusinessException.badRequest("车主账号已禁用");
        }
        Vehicle vehicle = new Vehicle();
        vehicle.setOwnerId(ownerId);
        apply(vehicle, request);
        vehicleMapper.insert(vehicle);
        return referenceLookupService.enrichVehicle(vehicle);
    }

    public VehicleResponse update(Long id, VehicleRequest request) {
        Vehicle vehicle = requireVehicle(id);
        checkOwnership(vehicle);
        if (SecurityUtils.currentUser().hasAnyRole("ADMIN", "ADVISOR") && request.getOwnerId() != null
                && !vehicle.getOwnerId().equals(request.getOwnerId())) {
            userService.requireUser(request.getOwnerId());
            vehicle.setOwnerId(request.getOwnerId());
        }
        apply(vehicle, request);
        vehicleMapper.updateById(vehicle);
        return referenceLookupService.enrichVehicle(vehicle);
    }

    public void delete(Long id) {
        Vehicle vehicle = requireVehicle(id);
        checkOwnership(vehicle);
        vehicleMapper.deleteById(id);
    }

    public Vehicle requireVehicle(Long id) {
        Vehicle vehicle = vehicleMapper.selectById(id);
        if (vehicle == null) {
            throw BusinessException.notFound("车辆不存在");
        }
        return vehicle;
    }

    public void checkOwnership(Vehicle vehicle) {
        LoginUser current = SecurityUtils.currentUser();
        if (current.hasAnyRole("ADMIN", "ADVISOR", "TECHNICIAN",
                "PARTS_MANAGER", "INSPECTOR", "CASHIER")) {
            return;
        }
        if (current.hasRole("OWNER") && !current.getUserId().equals(vehicle.getOwnerId())) {
            throw BusinessException.forbidden("不能访问其他车主的车辆");
        }
    }

    public void checkOwner(Vehicle vehicle, Long ownerId) {
        if (!vehicle.getOwnerId().equals(ownerId)) {
            throw BusinessException.forbidden("车辆不属于当前车主");
        }
    }

    private void apply(Vehicle vehicle, VehicleRequest request) {
        vehicle.setPlateNumber(request.getPlateNumber());
        vehicle.setVin(request.getVin());
        vehicle.setBrand(request.getBrand());
        vehicle.setModel(request.getModel());
        vehicle.setModelYear(request.getModelYear());
        vehicle.setMileage(request.getMileage());
    }
}
