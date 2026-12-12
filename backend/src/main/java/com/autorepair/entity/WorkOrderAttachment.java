package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("work_order_attachment")
@EqualsAndHashCode(callSuper = true)
public class WorkOrderAttachment extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String fileName;
    private String contentType;
    private Long sizeBytes;
    private String objectKey;
    private Long uploaderId;
}
