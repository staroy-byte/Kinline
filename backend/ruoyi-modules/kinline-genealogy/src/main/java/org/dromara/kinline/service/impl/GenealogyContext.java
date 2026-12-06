package org.dromara.kinline.service.impl;

import com.nlf.calendar.Lunar;
import com.nlf.calendar.Solar;
import org.dromara.kinline.domain.GenGenealogy;
import org.dromara.kinline.domain.GenMember;
import org.dromara.kinline.domain.GenParentChild;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.GenUnion;
import org.dromara.kinline.domain.vo.PersonVo;
import org.springframework.beans.BeanUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 一部谱的全部人物和关系，用来计算排行、生卒、父母配偶等展示字段。
 * 约 500 人的规模，一次查出在内存里算即可。
 */
class GenealogyContext {

    static final String CLAN = "clan";
    static final String SPOUSE = "spouse";
    static final String SON_IN_LAW = "son_in_law";
    static final String APPROVED = "approved";
    static final String OWNER = "owner";

    private static final String[] RANK = {"长", "次", "三", "四", "五", "六", "七", "八", "九", "十"};

    final GenGenealogy genealogy;
    final List<GenPerson> persons;
    final Map<Long, GenPerson> byId;
    /** 子女 → 父母 */
    final Map<Long, List<Long>> parentsOf = new HashMap<>();
    /** 父母 → 子女 */
    final Map<Long, List<Long>> childrenOf = new HashMap<>();
    /** 人物 → 配偶 */
    final Map<Long, List<Long>> spousesOf = new HashMap<>();
    /** 人物 → 已通过审核的微信成员 */
    final Map<Long, GenMember> memberOf = new HashMap<>();

    GenealogyContext(GenGenealogy genealogy, List<GenPerson> persons, List<GenUnion> unions,
                     List<GenParentChild> links, List<GenMember> members) {
        this.genealogy = genealogy;
        this.persons = persons;
        this.byId = persons.stream().collect(Collectors.toMap(GenPerson::getPersonId, p -> p));
        for (GenParentChild l : links) {
            if (l.getParentId() == null || l.getChildId() == null) {
                continue;
            }
            parentsOf.computeIfAbsent(l.getChildId(), k -> new ArrayList<>()).add(l.getParentId());
            childrenOf.computeIfAbsent(l.getParentId(), k -> new ArrayList<>()).add(l.getChildId());
        }
        for (GenUnion u : unions) {
            if (u.getPersonAId() == null || u.getPersonBId() == null) {
                continue;
            }
            spousesOf.computeIfAbsent(u.getPersonAId(), k -> new ArrayList<>()).add(u.getPersonBId());
            spousesOf.computeIfAbsent(u.getPersonBId(), k -> new ArrayList<>()).add(u.getPersonAId());
        }
        for (GenMember m : members) {
            if (m.getPersonId() != null && APPROVED.equals(m.getJoinStatus())) {
                memberOf.put(m.getPersonId(), m);
            }
        }
    }

    boolean isBound(Long personId) {
        return memberOf.containsKey(personId);
    }

    Long parentOfGender(Long personId, String gender) {
        return parentsOf.getOrDefault(personId, List.of()).stream()
            .filter(id -> byId.containsKey(id) && gender.equals(byId.get(id).getGender()))
            .findFirst().orElse(null);
    }

    PersonVo toVo(GenPerson p) {
        PersonVo vo = new PersonVo();
        BeanUtils.copyProperties(p, vo);
        Long id = p.getPersonId();
        vo.setFatherId(parentOfGender(id, "M"));
        vo.setMotherId(parentOfGender(id, "F"));
        List<Long> spouses = spousesOf.getOrDefault(id, List.of());
        vo.setSpouseId(spouses.isEmpty() ? null : spouses.get(0));
        vo.setRankLabel(rankLabel(p));
        vo.setLifeText(lifeText(p));
        vo.setRelationText(relationText(p, vo));
        GenMember m = memberOf.get(id);
        vo.setBoundNickname(m == null ? null : (m.getNickname() == null ? "已绑定" : m.getNickname()));
        vo.setOwner(m != null && OWNER.equals(m.getRole()));
        return vo;
    }

    /** 排行称呼：同一父亲（无父亲记录时同一母亲）名下按统一排行排序后，按性别分别计数 */
    String rankLabel(GenPerson p) {
        if (SPOUSE.equals(p.getMemberType()) || SON_IN_LAW.equals(p.getMemberType())) {
            return SON_IN_LAW.equals(p.getMemberType()) ? "女婿" : "配偶";
        }
        if (Objects.equals(genealogy.getFounderPersonId(), p.getPersonId())) {
            return "始祖";
        }
        Long parent = parentOfGender(p.getPersonId(), "M");
        if (parent == null) {
            parent = parentOfGender(p.getPersonId(), "F");
        }
        String suffix = "M".equals(p.getGender()) ? "子" : "女";
        if (parent == null) {
            return p.getSiblingOrder() == null ? "" : rankWord(p.getSiblingOrder() - 1) + suffix;
        }
        List<GenPerson> siblings = childrenOf.getOrDefault(parent, List.of()).stream()
            .map(byId::get).filter(Objects::nonNull)
            .filter(s -> Objects.equals(s.getGender(), p.getGender()))
            .sorted(Comparator.comparing(GenPerson::getSiblingOrder, Comparator.nullsLast(Integer::compare))
                .thenComparing(GenPerson::getPersonId))
            .toList();
        int index = 0;
        for (GenPerson s : siblings) {
            if (s.getPersonId().equals(p.getPersonId())) {
                break;
            }
            index++;
        }
        return rankWord(index) + suffix;
    }

    private static final String[] CN_DIGIT = {"零", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十"};

    /** 5 → 第五世 */
    static String genText(Integer generation) {
        if (generation == null) {
            return "";
        }
        int g = generation;
        String n = g <= 10 ? CN_DIGIT[g] : g < 20 ? "十" + CN_DIGIT[g - 10]
            : g < 100 ? CN_DIGIT[g / 10] + "十" + (g % 10 == 0 ? "" : CN_DIGIT[g % 10]) : String.valueOf(g);
        return "第" + n + "世";
    }

    private static String rankWord(int index) {
        return index >= 0 && index < RANK.length ? RANK[index] : "第" + (index + 1);
    }

    /** 在世：「1946-12-31（冬月初八）」；已故：「1880 — 民国三十年」 */
    static String lifeText(GenPerson p) {
        String birth = birthText(p);
        if (Boolean.FALSE.equals(p.getAlive())) {
            String birthYear = p.getBirthLunarYear() != null ? String.valueOf(p.getBirthLunarYear())
                : (p.getBirthSolar() != null ? new SimpleDateFormat("yyyy").format(p.getBirthSolar()) : "?");
            String death = p.getDeathSolar() != null ? new SimpleDateFormat("yyyy").format(p.getDeathSolar())
                : (p.getDeathText() == null ? "不详" : p.getDeathText());
            return birthYear + " — " + death;
        }
        return birth;
    }

    static String birthText(GenPerson p) {
        if (p.getBirthLunarYear() != null && p.getBirthLunarMonth() != null && p.getBirthLunarDay() != null) {
            int month = Boolean.TRUE.equals(p.getBirthLunarLeap()) ? -p.getBirthLunarMonth() : p.getBirthLunarMonth();
            try {
                Lunar lunar = Lunar.fromYmd(p.getBirthLunarYear(), month, p.getBirthLunarDay());
                Solar solar = lunar.getSolar();
                return solar.toYmd() + "（" + (month < 0 ? "闰" : "") + lunar.getMonthInChinese() + "月" + lunar.getDayInChinese() + "）";
            } catch (IllegalArgumentException e) {
                // 口述的农历日子可能当年不存在（如小月三十），只显示农历
                return p.getBirthLunarYear() + " 年农历 " + p.getBirthLunarMonth() + " 月 " + p.getBirthLunarDay() + " 日";
            }
        }
        if (p.getBirthSolar() != null) {
            return new SimpleDateFormat("yyyy-MM-dd").format(p.getBirthSolar());
        }
        return p.getBirthText() == null ? "不详" : p.getBirthText();
    }

    String relationText(GenPerson p, PersonVo vo) {
        List<String> parts = new ArrayList<>();
        if (vo.getFatherId() != null) {
            parts.add("父 " + nameOf(vo.getFatherId()));
        } else if (vo.getMotherId() != null) {
            parts.add("母 " + nameOf(vo.getMotherId()));
        }
        String spouseWord = "F".equals(p.getGender()) ? "夫 " : "配 ";
        for (Long s : spousesOf.getOrDefault(p.getPersonId(), List.of())) {
            parts.add(spouseWord + nameOf(s));
        }
        if (SPOUSE.equals(p.getMemberType()) && p.getMaidenFatherName() != null) {
            parts.add("娘家父 " + p.getMaidenFatherName());
        }
        return parts.isEmpty() ? "—" : String.join(" · ", parts);
    }

    String nameOf(Long id) {
        GenPerson p = byId.get(id);
        return p == null ? "?" : p.getName();
    }
}
