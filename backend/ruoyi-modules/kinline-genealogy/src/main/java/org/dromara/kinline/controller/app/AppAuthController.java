package org.dromara.kinline.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.ratelimiter.annotation.RateLimiter;
import org.dromara.common.ratelimiter.enums.LimitType;
import org.dromara.kinline.app.AppStp;
import org.dromara.kinline.domain.vo.AppVo;
import org.dromara.kinline.service.impl.AppServiceImpl;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端：登录（不需要 token）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/app/auth")
public class AppAuthController {

    private final AppServiceImpl appService;

    public record WxLoginBody(String code) {
    }

    public record DevLoginBody(Long personId, boolean owner) {
    }

    /**
     * 微信登录：wx.login 拿到的 code 换取族人身份
     */
    @RateLimiter(time = 60, count = 20, limitType = LimitType.IP)
    @PostMapping("/wx-login")
    public R<AppVo.LoginResult> wxLogin(@RequestBody WxLoginBody body) {
        return R.ok(appService.wxLogin(body.code()));
    }

    /**
     * 开发登录可选的人物（仅 kinline.dev-login=true 时可用）
     */
    @GetMapping("/dev-persons")
    public R<List<AppVo.DevPerson>> devPersons() {
        return R.ok(appService.devPersons());
    }

    /**
     * 开发登录（仅 kinline.dev-login=true 时可用）
     */
    @PostMapping("/dev-login")
    public R<AppVo.LoginResult> devLogin(@RequestBody DevLoginBody body) {
        return R.ok(appService.devLogin(body.personId(), body.owner()));
    }

    @PostMapping("/logout")
    public R<Void> logout() {
        AppStp.LOGIC.logout();
        return R.ok();
    }
}
