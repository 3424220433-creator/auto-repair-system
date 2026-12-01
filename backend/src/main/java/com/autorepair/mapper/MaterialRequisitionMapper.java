package com.autorepair.mapper;

import com.autorepair.entity.MaterialRequisition;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface MaterialRequisitionMapper extends BaseMapper<MaterialRequisition> {
    @Update("UPDATE material_requisition SET status = 'ISSUED', issued_by = #{operatorId}, " +
            "issued_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP " +
            "WHERE id = #{id} AND status = 'PENDING'")
    int markIssued(@Param("id") Long id, @Param("operatorId") Long operatorId);
}
