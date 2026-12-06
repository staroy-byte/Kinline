package org.dromara.kinline.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.kinline.app.WechatClient;
import org.dromara.kinline.domain.GenBlessing;
import org.dromara.kinline.domain.GenComment;
import org.dromara.kinline.domain.GenGenealogy;
import org.dromara.kinline.domain.GenMember;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.GenPost;
import org.dromara.kinline.domain.GenPostLike;
import org.dromara.kinline.domain.vo.CommunityVo;
import org.dromara.kinline.mapper.GenBlessingMapper;
import org.dromara.kinline.mapper.GenCommentMapper;
import org.dromara.kinline.mapper.GenMemberMapper;
import org.dromara.kinline.mapper.GenPostLikeMapper;
import org.dromara.kinline.mapper.GenPostMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.dromara.kinline.service.impl.GenealogyContext.OWNER;

/**
 * 小程序：家族通知（谱主发布，族人点赞、评论）与缅怀追思（献花、点灯、寄语）。
 */
@Service
@RequiredArgsConstructor
public class CommunityServiceImpl {

    private static final int COMMENT_MAX = 300;
    private static final int MESSAGE_MAX = 200;

    private final GenealogyContextLoader contextLoader;
    private final GenPostMapper postMapper;
    private final GenCommentMapper commentMapper;
    private final GenPostLikeMapper likeMapper;
    private final GenBlessingMapper blessingMapper;
    private final GenMemberMapper memberMapper;
    private final WechatClient wechat;

    // ---------------- 发言人 ----------------

    private Map<Long, CommunityVo.Author> authors(GenealogyContext ctx) {
        return memberMapper.selectList(Wrappers.<GenMember>lambdaQuery()
                .eq(GenMember::getGenealogyId, ctx.genealogy.getGenealogyId()))
            .stream().collect(Collectors.toMap(GenMember::getMemberId, m -> {
                GenPerson p = m.getPersonId() == null ? null : ctx.byId.get(m.getPersonId());
                String name = p != null ? p.getName() : StrUtil.blankToDefault(m.getNickname(), "族人");
                return new CommunityVo.Author(m.getMemberId(), m.getPersonId(), name,
                    p == null ? null : p.getGeneration(), OWNER.equals(m.getRole()));
            }));
    }

    private static CommunityVo.Author authorOf(Map<Long, CommunityVo.Author> map, Long memberId) {
        if (memberId == null) {
            // 后台发布的通知没有成员作者，按谱主显示
            return new CommunityVo.Author(null, null, "谱主", null, true);
        }
        CommunityVo.Author a = map.get(memberId);
        return a != null ? a : new CommunityVo.Author(memberId, null, "族人", null, false);
    }

    private static boolean isOwner(GenMember m) {
        return OWNER.equals(m.getRole());
    }

    private static String fmt(Date d) {
        return d == null ? null : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(d);
    }

    private static boolean commentEnabled(GenGenealogy g) {
        return !Boolean.FALSE.equals(g.getCommentEnabled());
    }

    // ---------------- 家族通知 ----------------

    public List<CommunityVo.NoticeItem> notices(GenMember me, int pageNum, int pageSize) {
        GenealogyContext ctx = contextLoader.load();
        Page<GenPost> page = postMapper.selectPage(new Page<>(pageNum, pageSize), Wrappers.<GenPost>lambdaQuery()
            .eq(GenPost::getGenealogyId, ctx.genealogy.getGenealogyId())
            .orderByDesc(GenPost::getCreateTime));
        Map<Long, CommunityVo.Author> authors = authors(ctx);
        List<Long> ids = page.getRecords().stream().map(GenPost::getPostId).toList();
        java.util.Set<Long> liked = ids.isEmpty() ? java.util.Set.of() : likeMapper.selectList(Wrappers.<GenPostLike>lambdaQuery()
                .in(GenPostLike::getPostId, ids).eq(GenPostLike::getMemberId, me.getMemberId()))
            .stream().map(GenPostLike::getPostId).collect(Collectors.toSet());
        return page.getRecords().stream().map(p -> new CommunityVo.NoticeItem(p.getPostId(), p.getTitle(),
            StrUtil.maxLength(StrUtil.nullToEmpty(p.getContent()), 80), authorOf(authors, p.getAuthorMemberId()),
            nz(p.getLikeCount()), nz(p.getCommentCount()), liked.contains(p.getPostId()), fmt(p.getCreateTime()))).toList();
    }

    public CommunityVo.NoticeDetail notice(GenMember me, Long postId) {
        GenealogyContext ctx = contextLoader.load();
        GenPost p = requirePost(ctx, postId);
        Map<Long, CommunityVo.Author> authors = authors(ctx);
        List<GenPostLike> likes = likeMapper.selectList(Wrappers.<GenPostLike>lambdaQuery()
            .eq(GenPostLike::getPostId, postId).orderByDesc(GenPostLike::getId));
        boolean liked = likes.stream().anyMatch(l -> Objects.equals(l.getMemberId(), me.getMemberId()));
        List<String> likerNames = likes.stream().limit(5).map(l -> authorOf(authors, l.getMemberId()).name()).toList();
        List<CommunityVo.CommentItem> comments = commentMapper.selectList(Wrappers.<GenComment>lambdaQuery()
                .eq(GenComment::getPostId, postId).orderByAsc(GenComment::getCreateTime))
            .stream().map(c -> new CommunityVo.CommentItem(c.getCommentId(), c.getContent(),
                authorOf(authors, c.getMemberId()), fmt(c.getCreateTime()), Objects.equals(c.getMemberId(), me.getMemberId())))
            .toList();
        return new CommunityVo.NoticeDetail(p.getPostId(), p.getTitle(), p.getContent(),
            authorOf(authors, p.getAuthorMemberId()), nz(p.getLikeCount()), comments.size(), liked, likerNames,
            fmt(p.getCreateTime()), comments, commentEnabled(ctx.genealogy), isOwner(me));
    }

    private static int nz(Integer v) {
        return v == null ? 0 : v;
    }

    private GenPost requirePost(GenealogyContext ctx, Long postId) {
        GenPost p = postMapper.selectById(postId);
        if (p == null || !Objects.equals(p.getGenealogyId(), ctx.genealogy.getGenealogyId())) {
            throw new ServiceException("通知不存在或已删除");
        }
        return p;
    }

    /** 发布通知：仅谱主 */
    public Long publish(GenMember me, CommunityVo.NoticeForm form) {
        if (!isOwner(me)) {
            throw new ServiceException("只有谱主可以发布通知");
        }
        String title = StrUtil.trim(form.title());
        String content = StrUtil.trim(form.content());
        if (StrUtil.isBlank(title) || title.length() > 60) {
            throw new ServiceException("标题不能为空，且不超过 60 个字");
        }
        if (StrUtil.isBlank(content) || content.length() > 5000) {
            throw new ServiceException("正文不能为空，且不超过 5000 个字");
        }
        wechat.checkText(title + "\n" + content, me.getOpenid(), 3);
        GenPost p = new GenPost();
        p.setGenealogyId(me.getGenealogyId());
        p.setAuthorMemberId(me.getMemberId());
        p.setTitle(title);
        p.setContent(content);
        p.setAuditStatus("approved");
        p.setLikeCount(0);
        p.setCommentCount(0);
        postMapper.insert(p);
        return p.getPostId();
    }

    public void deleteNotice(GenMember me, Long postId) {
        if (!isOwner(me)) {
            throw new ServiceException("只有谱主可以删除通知");
        }
        requirePost(contextLoader.load(), postId);
        postMapper.deleteById(postId);
    }

    /** 点赞 / 取消点赞，返回最新点赞数 */
    @Transactional(rollbackFor = Exception.class)
    public int toggleLike(GenMember me, Long postId) {
        requirePost(contextLoader.load(), postId);
        int deleted = likeMapper.delete(Wrappers.<GenPostLike>lambdaQuery()
            .eq(GenPostLike::getPostId, postId).eq(GenPostLike::getMemberId, me.getMemberId()));
        if (deleted == 0) {
            GenPostLike like = new GenPostLike();
            like.setGenealogyId(me.getGenealogyId());
            like.setPostId(postId);
            like.setMemberId(me.getMemberId());
            likeMapper.insert(like);
        }
        int count = Math.toIntExact(likeMapper.selectCount(Wrappers.<GenPostLike>lambdaQuery().eq(GenPostLike::getPostId, postId)));
        postMapper.update(null, Wrappers.<GenPost>lambdaUpdate().set(GenPost::getLikeCount, count).eq(GenPost::getPostId, postId));
        return count;
    }

    @Transactional(rollbackFor = Exception.class)
    public void comment(GenMember me, Long postId, CommunityVo.CommentForm form) {
        GenealogyContext ctx = contextLoader.load();
        requirePost(ctx, postId);
        if (!commentEnabled(ctx.genealogy)) {
            throw new ServiceException("谱主暂时关闭了评论");
        }
        String content = StrUtil.trim(form.content());
        if (StrUtil.isBlank(content) || content.length() > COMMENT_MAX) {
            throw new ServiceException("评论不能为空，且不超过 " + COMMENT_MAX + " 个字");
        }
        wechat.checkText(content, me.getOpenid(), 2);
        GenComment c = new GenComment();
        c.setGenealogyId(me.getGenealogyId());
        c.setPostId(postId);
        c.setMemberId(me.getMemberId());
        c.setContent(content);
        c.setAuditStatus("approved");
        commentMapper.insert(c);
        refreshCommentCount(postId);
    }

    /** 删除评论：本人或谱主 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(GenMember me, Long commentId) {
        GenComment c = commentMapper.selectById(commentId);
        if (c == null || !Objects.equals(c.getGenealogyId(), me.getGenealogyId())) {
            throw new ServiceException("评论不存在");
        }
        if (!isOwner(me) && !Objects.equals(c.getMemberId(), me.getMemberId())) {
            throw new ServiceException("只能删除自己的评论");
        }
        commentMapper.deleteById(commentId);
        refreshCommentCount(c.getPostId());
    }

    private void refreshCommentCount(Long postId) {
        int count = Math.toIntExact(commentMapper.selectCount(Wrappers.<GenComment>lambdaQuery().eq(GenComment::getPostId, postId)));
        postMapper.update(null, Wrappers.<GenPost>lambdaUpdate().set(GenPost::getCommentCount, count).eq(GenPost::getPostId, postId));
    }

    // ---------------- 缅怀追思 ----------------

    public CommunityVo.Memorial memorial(GenMember me, Long personId, int limit) {
        GenealogyContext ctx = contextLoader.load();
        GenPerson p = requireDeceased(ctx, personId);
        Date today = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        List<GenBlessing> todayList = blessingMapper.selectList(Wrappers.<GenBlessing>lambdaQuery()
            .eq(GenBlessing::getPersonId, personId).ge(GenBlessing::getCreateTime, today));
        long visitors = todayList.stream().map(GenBlessing::getMemberId).distinct().count();
        boolean flowerToday = todayList.stream().anyMatch(b -> "flower".equals(b.getBlessingType()) && Objects.equals(b.getMemberId(), me.getMemberId()));
        boolean lampToday = todayList.stream().anyMatch(b -> "lamp".equals(b.getBlessingType()) && Objects.equals(b.getMemberId(), me.getMemberId()));

        Map<Long, CommunityVo.Author> authors = authors(ctx);
        List<CommunityVo.BlessingItem> recent = blessingMapper.selectList(Wrappers.<GenBlessing>lambdaQuery()
                .eq(GenBlessing::getPersonId, personId)
                .orderByDesc(GenBlessing::getCreateTime).last("limit " + Math.max(1, Math.min(limit, 50))))
            .stream().map(b -> new CommunityVo.BlessingItem(b.getBlessingId(), b.getBlessingType(), b.getMessage(),
                authorOf(authors, b.getMemberId()), fmt(b.getCreateTime()))).toList();

        Integer birth = p.getBirthLunarYear();
        Integer death = p.getDeathSolar() != null ? Integer.valueOf(new SimpleDateFormat("yyyy").format(p.getDeathSolar()))
            : AppServiceImpl.findYear(p.getDeathText());
        return new CommunityVo.Memorial(p.getPersonId(), p.getName(), p.getGeneration(), ctx.rankLabel(p),
            GenealogyContext.lifeText(p), birth != null && death != null ? death - birth : null,
            count(personId, "flower"), count(personId, "lamp"), count(personId, "message"), visitors,
            flowerToday, lampToday, commentEnabled(ctx.genealogy), recent);
    }

    private long count(Long personId, String type) {
        return blessingMapper.selectCount(Wrappers.<GenBlessing>lambdaQuery()
            .eq(GenBlessing::getPersonId, personId).eq(GenBlessing::getBlessingType, type));
    }

    private static GenPerson requireDeceased(GenealogyContext ctx, Long personId) {
        GenPerson p = ctx.byId.get(personId);
        if (p == null) {
            throw new ServiceException("人物不存在");
        }
        if (!Boolean.FALSE.equals(p.getAlive())) {
            throw new ServiceException("只能为已故的先人献花、点灯");
        }
        return p;
    }

    /** 献花、点灯每人每天各一次；寄语需要文字 */
    public void bless(GenMember me, Long personId, CommunityVo.BlessingForm form) {
        GenealogyContext ctx = contextLoader.load();
        requireDeceased(ctx, personId);
        String type = form.type();
        if (!List.of("flower", "lamp", "message").contains(type)) {
            throw new ServiceException("不支持的追思方式");
        }
        String message = StrUtil.trim(form.message());
        if ("message".equals(type)) {
            if (!commentEnabled(ctx.genealogy)) {
                throw new ServiceException("谱主暂时关闭了寄语");
            }
            if (StrUtil.isBlank(message) || message.length() > MESSAGE_MAX) {
                throw new ServiceException("寄语不能为空，且不超过 " + MESSAGE_MAX + " 个字");
            }
            wechat.checkText(message, me.getOpenid(), 2);
        } else {
            Date today = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
            boolean done = blessingMapper.exists(Wrappers.<GenBlessing>lambdaQuery()
                .eq(GenBlessing::getPersonId, personId).eq(GenBlessing::getMemberId, me.getMemberId())
                .eq(GenBlessing::getBlessingType, type).ge(GenBlessing::getCreateTime, today));
            if (done) {
                throw new ServiceException("flower".equals(type) ? "今天已经献过花了" : "今天已经点过心灯了");
            }
            message = null;
        }
        GenBlessing b = new GenBlessing();
        b.setGenealogyId(me.getGenealogyId());
        b.setPersonId(personId);
        b.setMemberId(me.getMemberId());
        b.setBlessingType(type);
        b.setMessage(message);
        b.setAuditStatus("approved");
        blessingMapper.insert(b);
    }

    /** 删除寄语：本人或谱主 */
    public void deleteBlessing(GenMember me, Long blessingId) {
        GenBlessing b = blessingMapper.selectById(blessingId);
        if (b == null || !Objects.equals(b.getGenealogyId(), me.getGenealogyId())) {
            throw new ServiceException("记录不存在");
        }
        if (!isOwner(me) && !Objects.equals(b.getMemberId(), me.getMemberId())) {
            throw new ServiceException("只能删除自己的寄语");
        }
        blessingMapper.deleteById(blessingId);
    }

    // ---------------- 后台管理 ----------------

    public org.dromara.common.mybatis.core.page.TableDataInfo<CommunityVo.AdminNotice> adminNotices(
        org.dromara.common.mybatis.core.page.PageQuery pageQuery) {
        GenealogyContext ctx = contextLoader.load();
        Page<GenPost> page = postMapper.selectPage(pageQuery.build(), Wrappers.<GenPost>lambdaQuery()
            .eq(GenPost::getGenealogyId, ctx.genealogy.getGenealogyId()).orderByDesc(GenPost::getCreateTime));
        Map<Long, CommunityVo.Author> authors = authors(ctx);
        var data = org.dromara.common.mybatis.core.page.TableDataInfo.build(page.getRecords().stream()
            .map(p -> new CommunityVo.AdminNotice(p.getPostId(), p.getTitle(), p.getContent(),
                authorOf(authors, p.getAuthorMemberId()).name(), nz(p.getLikeCount()), nz(p.getCommentCount()),
                fmt(p.getCreateTime()))).toList());
        data.setTotal(page.getTotal());
        return data;
    }

    /** 后台以谱主名义发布通知 */
    public Long adminPublish(CommunityVo.NoticeForm form) {
        String title = StrUtil.trim(form.title());
        String content = StrUtil.trim(form.content());
        if (StrUtil.isBlank(title) || title.length() > 60 || StrUtil.isBlank(content) || content.length() > 5000) {
            throw new ServiceException("标题不超过 60 字、正文不超过 5000 字，且都不能为空");
        }
        GenPost p = new GenPost();
        p.setGenealogyId(contextLoader.requireGenealogy().getGenealogyId());
        p.setTitle(title);
        p.setContent(content);
        p.setAuditStatus("approved");
        p.setLikeCount(0);
        p.setCommentCount(0);
        postMapper.insert(p);
        return p.getPostId();
    }

    public void adminDeleteNotice(Long postId) {
        requirePost(contextLoader.load(), postId);
        postMapper.deleteById(postId);
    }

    public List<CommunityVo.CommentItem> adminComments(Long postId) {
        GenealogyContext ctx = contextLoader.load();
        requirePost(ctx, postId);
        Map<Long, CommunityVo.Author> authors = authors(ctx);
        return commentMapper.selectList(Wrappers.<GenComment>lambdaQuery()
                .eq(GenComment::getPostId, postId).orderByAsc(GenComment::getCreateTime))
            .stream().map(c -> new CommunityVo.CommentItem(c.getCommentId(), c.getContent(),
                authorOf(authors, c.getMemberId()), fmt(c.getCreateTime()), false)).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public void adminDeleteComment(Long commentId) {
        GenComment c = commentMapper.selectById(commentId);
        if (c == null) {
            throw new ServiceException("评论不存在");
        }
        commentMapper.deleteById(commentId);
        refreshCommentCount(c.getPostId());
    }

    public org.dromara.common.mybatis.core.page.TableDataInfo<CommunityVo.AdminBlessing> adminBlessings(
        org.dromara.common.mybatis.core.page.PageQuery pageQuery, String type) {
        GenealogyContext ctx = contextLoader.load();
        Page<GenBlessing> page = blessingMapper.selectPage(pageQuery.build(), Wrappers.<GenBlessing>lambdaQuery()
            .eq(GenBlessing::getGenealogyId, ctx.genealogy.getGenealogyId())
            .eq(StrUtil.isNotBlank(type), GenBlessing::getBlessingType, type)
            .orderByDesc(GenBlessing::getCreateTime));
        Map<Long, CommunityVo.Author> authors = authors(ctx);
        var data = org.dromara.common.mybatis.core.page.TableDataInfo.build(page.getRecords().stream()
            .map(b -> new CommunityVo.AdminBlessing(b.getBlessingId(), b.getPersonId(), ctx.nameOf(b.getPersonId()),
                b.getBlessingType(), b.getMessage(), authorOf(authors, b.getMemberId()).name(), fmt(b.getCreateTime())))
            .toList());
        data.setTotal(page.getTotal());
        return data;
    }

    public void adminDeleteBlessing(Long blessingId) {
        if (blessingMapper.deleteById(blessingId) == 0) {
            throw new ServiceException("记录不存在");
        }
    }
}
