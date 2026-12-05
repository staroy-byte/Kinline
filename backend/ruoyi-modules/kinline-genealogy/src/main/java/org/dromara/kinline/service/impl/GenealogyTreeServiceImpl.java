package org.dromara.kinline.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.kinline.domain.GenParentChild;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.GenUnion;
import org.dromara.kinline.mapper.GenParentChildMapper;
import org.dromara.kinline.mapper.GenPersonMapper;
import org.dromara.kinline.mapper.GenUnionMapper;
import org.dromara.kinline.service.IGenealogyTreeService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GenealogyTreeServiceImpl implements IGenealogyTreeService {

    private final GenPersonMapper personMapper;
    private final GenUnionMapper unionMapper;
    private final GenParentChildMapper parentChildMapper;

    @Override
    public TreeData loadTree(Long genealogyId) {
        // TODO 返回前按查看者身份脱敏：隐藏了生日的人不返回生日字段；在世人的居住地等按隐私规则处理
        return new TreeData(
            personMapper.selectList(Wrappers.<GenPerson>lambdaQuery()
                .eq(GenPerson::getGenealogyId, genealogyId)
                .orderByAsc(GenPerson::getGeneration, GenPerson::getSiblingOrder)),
            unionMapper.selectList(Wrappers.<GenUnion>lambdaQuery()
                .eq(GenUnion::getGenealogyId, genealogyId)),
            parentChildMapper.selectList(Wrappers.<GenParentChild>lambdaQuery()
                .eq(GenParentChild::getGenealogyId, genealogyId))
        );
    }
}
