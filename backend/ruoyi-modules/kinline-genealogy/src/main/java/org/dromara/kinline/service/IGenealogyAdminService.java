package org.dromara.kinline.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.kinline.domain.GenGenealogy;
import org.dromara.kinline.domain.bo.PersonForm;
import org.dromara.kinline.domain.bo.PersonQuery;
import org.dromara.kinline.domain.vo.DashboardVo;
import org.dromara.kinline.domain.vo.PersonExportVo;
import org.dromara.kinline.domain.vo.PersonVo;

import java.util.List;
import java.util.Map;

/**
 * 管理后台：家谱与人物维护。承脉一个部署只服务一部谱，「当前家谱」取最早建立的那部。
 */
public interface IGenealogyAdminService {

    /** 当前家谱；还没建谱时返回 null */
    GenGenealogy currentGenealogy();

    void setCommentEnabled(boolean enabled);

    /** 修改家谱基础信息 */
    void updateGenealogy(org.dromara.kinline.domain.bo.GenealogyForm form);

    DashboardVo dashboard();

    TableDataInfo<PersonVo> pagePersons(PersonQuery query, PageQuery pageQuery);

    /** 左侧世代树：各世代人数、待核实人数、已绑定人数 */
    Map<String, Object> personStats();

    /** 选择父母 / 配偶用的精简列表 */
    List<PersonVo> personOptions(Integer generation);

    PersonVo getPerson(Long personId);

    Long savePerson(PersonForm form);

    void removePersons(List<Long> personIds);

    List<PersonExportVo> exportPersons(PersonQuery query);
}
