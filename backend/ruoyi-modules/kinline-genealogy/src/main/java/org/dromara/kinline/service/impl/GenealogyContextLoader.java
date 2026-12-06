package org.dromara.kinline.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.kinline.domain.GenGenealogy;
import org.dromara.kinline.domain.GenMember;
import org.dromara.kinline.domain.GenParentChild;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.GenUnion;
import org.dromara.kinline.mapper.GenGenealogyMapper;
import org.dromara.kinline.mapper.GenMemberMapper;
import org.dromara.kinline.mapper.GenParentChildMapper;
import org.dromara.kinline.mapper.GenPersonMapper;
import org.dromara.kinline.mapper.GenUnionMapper;
import org.springframework.stereotype.Component;

/**
 * 查出当前家谱的全部人物和关系，供后台和小程序共用。
 * 承脉一个部署只服务一部谱，「当前家谱」取最早建立的那部。
 */
@Component
@RequiredArgsConstructor
public class GenealogyContextLoader {

    private final GenGenealogyMapper genealogyMapper;
    private final GenPersonMapper personMapper;
    private final GenUnionMapper unionMapper;
    private final GenParentChildMapper parentChildMapper;
    private final GenMemberMapper memberMapper;

    public GenGenealogy currentGenealogy() {
        return genealogyMapper.selectOne(Wrappers.<GenGenealogy>lambdaQuery()
            .orderByAsc(GenGenealogy::getGenealogyId).last("limit 1"));
    }

    public GenGenealogy requireGenealogy() {
        GenGenealogy g = currentGenealogy();
        if (g == null) {
            throw new ServiceException("还没有建立家谱，请先初始化家谱基础信息");
        }
        return g;
    }

    GenealogyContext load() {
        GenGenealogy g = requireGenealogy();
        Long gid = g.getGenealogyId();
        return new GenealogyContext(g,
            personMapper.selectList(Wrappers.<GenPerson>lambdaQuery().eq(GenPerson::getGenealogyId, gid)),
            unionMapper.selectList(Wrappers.<GenUnion>lambdaQuery().eq(GenUnion::getGenealogyId, gid)),
            parentChildMapper.selectList(Wrappers.<GenParentChild>lambdaQuery().eq(GenParentChild::getGenealogyId, gid)),
            memberMapper.selectList(Wrappers.<GenMember>lambdaQuery().eq(GenMember::getGenealogyId, gid)));
    }
}
