package org.dromara.kinline.service;

import org.dromara.kinline.domain.GenParentChild;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.GenUnion;

import java.util.List;

/**
 * 族谱树：约 500 人的整部谱一次查出，由小程序在本地计算布局。
 */
public interface IGenealogyTreeService {

    /**
     * 整谱数据（扁平列表，前端自行组装成树）
     */
    record TreeData(List<GenPerson> persons, List<GenUnion> unions, List<GenParentChild> parentChildren) {
    }

    TreeData loadTree(Long genealogyId);
}
