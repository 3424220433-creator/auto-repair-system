package com.autorepair.mapper;

import com.autorepair.entity.MaterialRequisitionItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface MaterialRequisitionItemMapper extends BaseMapper<MaterialRequisitionItem> {
    @Select("SELECT COALESCE(SUM((i.issued_quantity - i.returned_quantity) * i.unit_price_cents), 0) " +
            "FROM material_requisition_item i JOIN material_requisition r ON r.id = i.requisition_id " +
            "WHERE r.order_id = #{orderId} AND r.status = 'ISSUED'")
    Long calculateNetPartsAmount(@Param("orderId") Long orderId);
}
