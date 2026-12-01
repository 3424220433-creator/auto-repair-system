package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("part")
@EqualsAndHashCode(callSuper = true)
public class Part extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String partNo;
    private String name;
    private String specification;
    private String unit;
    private Long salePriceCents;
    private Integer stockQuantity;
    private Integer minStock;
    private Boolean enabled;
    @Version
    private Integer version;
}
