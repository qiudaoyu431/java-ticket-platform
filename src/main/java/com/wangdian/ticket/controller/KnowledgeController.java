package com.wangdian.ticket.controller;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wangdian.ticket.common.*;
import com.wangdian.ticket.entity.KnowledgeArticle;
import com.wangdian.ticket.mapper.KnowledgeArticleMapper;
import com.wangdian.ticket.security.JwtAuthFilter.LoginUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {
    private final KnowledgeArticleMapper mapper;
    public KnowledgeController(KnowledgeArticleMapper mapper) { this.mapper = mapper; }
    public record ArticleReq(@NotBlank String title, String content, String category, String keywords) {}
    @GetMapping
    public ApiResponse<List<KnowledgeArticle>> list(@RequestParam(required = false) String category) {
        LambdaQueryWrapper<KnowledgeArticle> q = new LambdaQueryWrapper<KnowledgeArticle>()
                .orderByDesc(KnowledgeArticle::getId);
        if (category != null) q.eq(KnowledgeArticle::getCategory, category);
        return ApiResponse.ok(mapper.selectList(q));
    }
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','AGENT')")
    public ApiResponse<KnowledgeArticle> create(@AuthenticationPrincipal LoginUser me,
                                                @Valid @RequestBody ArticleReq req) {
        KnowledgeArticle a = new KnowledgeArticle();
        a.setTitle(req.title()); a.setContent(req.content()); a.setCategory(req.category());
        a.setKeywords(req.keywords()); a.setAuthorId(me.id()); a.setViewCount(0L);
        mapper.insert(a);
        return ApiResponse.ok(a);
    }
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','AGENT')")
    public ApiResponse<KnowledgeArticle> update(@PathVariable Long id, @Valid @RequestBody ArticleReq req) {
        KnowledgeArticle a = mapper.selectById(id);
        if (a == null) throw new BizException(404, "文章不存在");
        a.setTitle(req.title()); a.setContent(req.content());
        a.setCategory(req.category()); a.setKeywords(req.keywords());
        mapper.updateById(a);
        return ApiResponse.ok(a);
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        mapper.deleteById(id);
        return ApiResponse.ok(null);
    }
    /**
     * 知识库问答（检索版）：对问题分词后按 标题/关键词/正文 命中加权打分，
     * 返回最相关文章片段作为答案并附来源——与项目5 RAG 的混合检索思路一致的轻量实现。
     */
    @GetMapping("/ask")
    public ApiResponse<Map<String, Object>> ask(@RequestParam String q) {
        List<KnowledgeArticle> all = mapper.selectList(null);
        List<String> terms = tokenize(q);
        record Scored(KnowledgeArticle a, double score) {}
        List<Scored> scored = all.stream().map(a -> {
            double s = 0;
            for (String term : terms) {
                if (a.getTitle() != null && a.getTitle().contains(term)) s += 3;
                if (a.getKeywords() != null && a.getKeywords().contains(term)) s += 2;
                if (a.getContent() != null && a.getContent().contains(term)) s += 1;
            }
            return new Scored(a, s);
        }).filter(x -> x.score() > 0).sorted(Comparator.comparingDouble(Scored::score).reversed()).limit(3).toList();
        if (scored.isEmpty())
            return ApiResponse.ok(Map.of("answer", "知识库中未找到相关内容，建议提交工单由客服处理。", "sources", List.of()));
        KnowledgeArticle top = scored.get(0).a();
        top.setViewCount((top.getViewCount() == null ? 0 : top.getViewCount()) + 1);
        mapper.updateById(top);
        return ApiResponse.ok(Map.of(
                "answer", top.getContent(),
                "sources", scored.stream().map(x -> Map.of(
                        "id", x.a().getId(), "title", x.a().getTitle(), "score", x.score())).toList()));
    }
    /** 中文二元组 + 英文词分词（与项目5 一致的离线分词策略）。 */
    static List<String> tokenize(String text) {
        List<String> terms = new ArrayList<>();
        String lower = text.toLowerCase();
        for (String w : lower.split("[^a-z0-9]+")) if (w.length() >= 2) terms.add(w);
        String han = lower.replaceAll("[^\\u4e00-\\u9fa5]", "");
        for (int i = 0; i + 1 < han.length(); i++) terms.add(han.substring(i, i + 2));
        return terms;
    }
}
