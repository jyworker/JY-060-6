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
@TableName(value = "cheat_audit_log")
public class CheatAuditLog {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer operatorId;
    private String operatorName;
    private Integer targetUserId;
    private String action;
    private String detail;
    private Date createTime;
    private String ip;
}
