package com.myweb.backend.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "cheat_event")
public class CheatEvent {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private String eventType;
    private String eventDetail;
    private String value;
    private String threshold;
    private Integer gameId;
    private Date createTime;
    private Integer processed;
    private String remark;
}
