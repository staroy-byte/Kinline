package org.dromara.kinline.domain.bo;

/**
 * 后台修改家谱基础信息
 */
public record GenealogyForm(String surname, String name, String hallName, String ancestralHome, Long founderPersonId,
                            String preface, String familyMotto, Boolean commentEnabled) {
}
