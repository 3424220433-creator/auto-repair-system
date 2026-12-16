package com.autorepair.mapper;

import com.autorepair.entity.MaterialRequisition;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface MaterialRequisitionMapper extends BaseMapper<MaterialRequisition> {
    @Update("UPDATE material_requisition SET status = 'ISSUED', issued_by = #{operatorId}, " +
            "issued_at = #{now}, updated_at = #{now} " +
            "WHERE id = #{id} AND status = 'PENDING'")
    int markIssued(@Param("id") Long id, @Param("operatorId") Long operatorId, @Param("now") LocalDateTime now);
}
