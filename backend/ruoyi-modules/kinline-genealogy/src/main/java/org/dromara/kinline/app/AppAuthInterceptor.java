package org.dromara.kinline.app;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.kinline.domain.GenMember;
import org.dromara.kinline.mapper.GenMemberMapper;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 小程序接口鉴权：必须以族人身份登录；除「我的」相关接口外，还必须已通过谱主审核。
 */
@RequiredArgsConstructor
public class AppAuthInterceptor implements HandlerInterceptor {

    /** 未通过审核的族人返回这个业务码，小程序据此跳到「待审核」页 */
    public static final int NOT_APPROVED = 4030;

    private final GenMemberMapper memberMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        AppStp.LOGIC.checkLogin();
        GenMember member = memberMapper.selectById(Long.valueOf(AppStp.LOGIC.getLoginId().toString()));
        if (member == null) {
            AppStp.LOGIC.logout();
            AppStp.LOGIC.checkLogin();
        }
        request.setAttribute(AppStp.MEMBER_ATTR, member);
        boolean selfOnly = request.getRequestURI().startsWith("/kinline/app/me");
        if (!selfOnly && !"approved".equals(member.getJoinStatus())) {
            throw new ServiceException("还未通过谱主审核", NOT_APPROVED);
        }
        return true;
    }
}
