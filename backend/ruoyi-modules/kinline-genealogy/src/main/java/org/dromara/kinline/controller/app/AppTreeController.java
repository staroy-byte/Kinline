package org.dromara.kinline.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.kinline.service.IGenealogyTreeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端：族谱树
 * <p>
 * 接口需要登录。TODO 小程序登录接入后，校验当前用户是该谱已审核通过的成员。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/app/tree")
public class AppTreeController {

    private final IGenealogyTreeService treeService;

    /**
     * 整谱数据
     */
    @GetMapping
    public R<IGenealogyTreeService.TreeData> tree(@RequestParam Long genealogyId) {
        return R.ok(treeService.loadTree(genealogyId));
    }
}
