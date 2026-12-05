package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 家谱成员（gen_member）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_member")
public class GenMember extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "member_id")
    private Long memberId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 微信 openid
     */
    private String openid;

    /**
     * 微信 unionid
     */
    private String unionid;

    /**
     * 微信昵称
     */
    private String nickname;

    /**
     * 绑定人物ID（唯一真源，同谱唯一）
     */
    private Long personId;

    /**
     * 角色（owner 谱主 / editor 编修 / member 族人）
     */
    private String role;

    /**
     * 加入状态（pending / approved / rejected）
     */
    private String joinStatus;

    /**
     * 申请方式（claim 认领已有节点 / create 谱中暂无我）
     */
    private String applyType;

    /**
     * 「谱中暂无我」申请内容 JSON
     */
    private String applyPayload;

    /**
     * 删除标志（0 存在 1 删除）
     */
    @TableLogic
    private String delFlag;
}
