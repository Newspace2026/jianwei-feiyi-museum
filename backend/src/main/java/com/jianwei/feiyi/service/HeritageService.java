package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.entity.Activity;
import com.jianwei.feiyi.entity.HeritageItem;
import com.jianwei.feiyi.mapper.ActivityMapper;
import com.jianwei.feiyi.mapper.FavoriteMapper;
import com.jianwei.feiyi.mapper.HeritageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

// 馆藏业务逻辑：负责查询参数归一化、实体转视图、详情浏览量累加和首页数据组装
@Service
@RequiredArgsConstructor
public class HeritageService {

    private final HeritageMapper heritageMapper;
    private final ActivityMapper activityMapper;
    private final FavoriteMapper favoriteMapper;
    private final com.jianwei.feiyi.mapper.RatingMapper ratingMapper;

    private static final List<Category> CATEGORIES = List.of(
            new Category("传统技艺", "器", "手作里的时间与分寸"),
            new Category("表演艺术", "声", "一唱一念，皆是山河"),
            new Category("民俗节庆", "节", "共同生活的文化记忆"),
            new Category("传统美术", "画", "颜色、线条与心意"),
            new Category("传统医药", "养", "顺应四时的生命智慧"),
            new Category("民间文学", "语", "口耳相传的精神故乡")
    );

    public List<Category> categories() {
        return CATEGORIES;
    }

    public List<HeritageView> search(String category, String q, Boolean featured) {        // “全部/空串”统一当成不加条件；featured 只有为 true 时转成 1 参与 SQL 过滤
        Integer featuredValue = Boolean.TRUE.equals(featured) ? 1 : null;
        return heritageMapper.search(blankToNull(category), blankToNull(q), featuredValue)
                .stream()
                .map(HeritageView::from)
                .toList();
    }

    public HeritageView detail(Long id) {
        HeritageItem item = heritageMapper.findById(id);
        // 下架（status≠1）的档案对前台不可见，按“不存在”处理
        if (item == null || item.getStatus() != 1) {
            throw new BusinessException(404, "未找到该非遗项目");
        }
        // 每次打开详情浏览量 +1，并同步更新返回给前端的数字
        heritageMapper.incrementView(id);
        item.setViewCount(item.getViewCount() + 1);
        return HeritageView.from(item);
    }

    public HomeData home() {
        // 首页只需要 4 条精选；活动取“即将开始”的，统计数字在服务端一次算好
        List<HeritageView> featured = heritageMapper.search(null, null, 1).stream()
                .limit(4)
                .map(HeritageView::from)
                .toList();
        List<Activity> activities = activityMapper.findUpcoming();
        Map<String, Object> stats = Map.of(
                "heritage", heritageMapper.countActive(),
                "categories", CATEGORIES.size(),
                "activities", activityMapper.countActive(),
                "views", heritageMapper.findAll().stream()
                        .map(HeritageItem::getViewCount)
                        .filter(value -> value != null)
                        .mapToInt(Integer::intValue)
                        .sum()
        );
        return new HomeData(featured, CATEGORIES, activities, stats);
    }

    public List<HeritageItem> allActive() {
        return heritageMapper.search(null, null, null);
    }

    // 热门榜单：浏览量榜直接取数据库排名，收藏榜附上每个项目的收藏数
    public RankingData ranking() {
        List<HeritageView> mostViewed = heritageMapper.topViewed(8).stream()
                .map(HeritageView::from)
                .toList();
        List<RankEntry> mostFavorited = heritageMapper.topFavorited(8).stream()
                .map(item -> new RankEntry(
                        HeritageView.from(item),
                        favoriteMapper.countByHeritage(item.getId())
                ))
                .toList();
        return new RankingData(mostViewed, mostFavorited, ratingMapper.topRated(8));
    }

    public record RankingData(List<HeritageView> mostViewed, List<RankEntry> mostFavorited,
                              List<java.util.Map<String, Object>> topRated) {
    }

    public record RankEntry(HeritageView item, Integer favoriteCount) {
    }

    public HeritageItem findEntity(Long id) {
        return heritageMapper.findById(id);
    }

    private String blankToNull(String value) {
        // 前端“全部”按钮传的是中文“全部”，这里统一转成 null 表示不筛选
        return value == null || value.isBlank() || "全部".equals(value) ? null : value.trim();
    }

    public record Category(String name, String icon, String note) {
    }

    public record HomeData(
            List<HeritageView> featured,
            List<Category> categories,
            List<Activity> activities,
            Map<String, Object> stats
    ) {
    }

    public record HeritageView(
            Long id,
            String title,
            String category,
            String region,
            String era,
            String summary,
            String description,
            String history,
            String inheritance,
            String publicRecord,
            String coverUrl,
            String glyph,
            String accent,
            List<String> tags,
            Boolean featured,
            Integer status,
            Integer viewCount
    ) {
        public static HeritageView from(HeritageItem item) {
            List<String> tagList = item.getTags() == null || item.getTags().isBlank()
                    ? List.of()
                    : Arrays.stream(item.getTags().split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
            return new HeritageView(
                    item.getId(),
                    item.getTitle(),
                    item.getCategory(),
                    item.getRegion(),
                    item.getEra(),
                    item.getSummary(),
                    item.getDescription(),
                    item.getHistory(),
                    item.getInheritance(),
                    item.getPublicRecord(),
                    item.getCoverUrl(),
                    item.getGlyph(),
                    item.getAccent(),
                    tagList,
                    item.getFeatured() != null && item.getFeatured() == 1,
                    item.getStatus(),
                    item.getViewCount()
            );
        }
    }
}
