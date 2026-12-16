package com.autorepair.mapper;

import com.autorepair.entity.Part;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface PartMapper extends BaseMapper<Part> {
    @Update("UPDATE part SET stock_quantity = stock_quantity - #{quantity}, version = version + 1, " +
            "updated_at = #{now} WHERE id = #{partId} AND enabled = 1 AND stock_quantity >= #{quantity}")
    int deductStock(@Param("partId") Long partId, @Param("quantity") int quantity, @Param("now") LocalDateTime now);

    @Update("UPDATE part SET stock_quantity = stock_quantity + #{quantity}, version = version + 1, " +
            "updated_at = #{now} WHERE id = #{partId}")
    int increaseStock(@Param("partId") Long partId, @Param("quantity") int quantity, @Param("now") LocalDateTime now);
}
