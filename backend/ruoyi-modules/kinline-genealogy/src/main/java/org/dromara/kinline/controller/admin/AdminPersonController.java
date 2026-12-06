package org.dromara.kinline.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.kinline.domain.bo.PersonForm;
import org.dromara.kinline.domain.bo.PersonQuery;
import org.dromara.kinline.domain.vo.PersonExportVo;
import org.dromara.kinline.domain.vo.PersonVo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.kinline.service.IGenealogyAdminService;
import org.dromara.kinline.service.impl.MembershipServiceImpl;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 管理后台：人物与成员管理
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/admin/person")
public class AdminPersonController extends BaseController {

    private final IGenealogyAdminService adminService;
    private final MembershipServiceImpl membershipService;

    @SaCheckPermission("kinline:person:list")
    @GetMapping("/list")
    public TableDataInfo<PersonVo> list(PersonQuery query, PageQuery pageQuery) {
        return adminService.pagePersons(query, pageQuery);
    }

    /**
     * 左侧世代树统计
     */
    @SaCheckPermission("kinline:person:list")
    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        return R.ok(adminService.personStats());
    }

    /**
     * 选择父母、配偶用的人物列表
     */
    @SaCheckPermission("kinline:person:list")
    @GetMapping("/options")
    public R<List<PersonVo>> options(@RequestParam(required = false) Integer generation) {
        return R.ok(adminService.personOptions(generation));
    }

    @SaCheckPermission("kinline:person:query")
    @GetMapping("/{personId}")
    public R<PersonVo> get(@PathVariable Long personId) {
        return R.ok(adminService.getPerson(personId));
    }

    @SaCheckPermission("kinline:person:add")
    @Log(title = "人物管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Long> add(@Validated @RequestBody PersonForm form) {
        form.setPersonId(null);
        return R.ok(membershipService.adminSavePerson(LoginHelper.getUsername(), form));
    }

    @SaCheckPermission("kinline:person:edit")
    @Log(title = "人物管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Long> edit(@Validated @RequestBody PersonForm form) {
        if (form.getPersonId() == null) {
            return R.fail("缺少人物 ID");
        }
        return R.ok(membershipService.adminSavePerson(LoginHelper.getUsername(), form));
    }

    @SaCheckPermission("kinline:person:remove")
    @Log(title = "人物管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{personIds}")
    public R<Void> remove(@NotEmpty(message = "请选择人物") @PathVariable Long[] personIds) {
        membershipService.adminRemovePersons(LoginHelper.getUsername(), Arrays.asList(personIds));
        return R.ok();
    }

    @SaCheckPermission("kinline:person:export")
    @Log(title = "人物管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(PersonQuery query, HttpServletResponse response) {
        ExcelUtil.exportExcel(adminService.exportPersons(query), "整谱名录", PersonExportVo.class, response);
    }
}
