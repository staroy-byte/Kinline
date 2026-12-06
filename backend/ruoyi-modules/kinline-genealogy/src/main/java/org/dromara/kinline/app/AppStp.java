package org.dromara.kinline.app;

import cn.dev33.satoken.jwt.StpLogicJwtForSimple;
import cn.dev33.satoken.stp.StpLogic;
import jakarta.servlet.http.HttpServletRequest;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.kinline.domain.GenMember;

/**
 * 小程序族人的登录体系，与后台管理员（sys_user）分开：登录类型为 kinline，登录 ID 为 gen_member.member_id。
 */
public final class AppStp {

    public static final String LOGIN_TYPE = "kinline";

    /** 与后台相同的 JWT 简单模式，token 放在 Authorization: Bearer xxx */
    public static final StpLogic LOGIC = new StpLogicJwtForSimple(LOGIN_TYPE);

    static final String MEMBER_ATTR = "kinline.member";

    private AppStp() {
    }

    /** 当前请求的族人（由 AppAuthInterceptor 放入） */
    public static GenMember currentMember() {
        HttpServletRequest request = ServletUtils.getRequest();
        return request == null ? null : (GenMember) request.getAttribute(MEMBER_ATTR);
    }
}
