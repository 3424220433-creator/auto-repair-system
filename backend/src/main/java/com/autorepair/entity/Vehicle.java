package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("vehicle")
@EqualsAndHashCode(callSuper = true)
public class Vehicle extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerId;
    private String plateNumber;
    private String vin;
    private String brand;
    private String model;
    private Integer modelYear;
    private Integer mileage;
}
