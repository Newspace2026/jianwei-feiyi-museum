package com.jianwei.feiyi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.entity.Activity;
import com.jianwei.feiyi.entity.ChatLog;
import com.jianwei.feiyi.entity.HeritageItem;
import com.jianwei.feiyi.mapper.ActivityMapper;
import com.jianwei.feiyi.mapper.ChatLogMapper;
import com.jianwei.feiyi.mapper.HeritageMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

// AI 导览：先做“听懂问题”（同义词归一 + 中文滑窗切词 + 意图识别），再按问法只回答对应的那一段；
// 配置了 OPENAI_API_KEY 走大模型，否则或调用失败时用本地知识库，保证问答始终可用。
@Service
@RequiredArgsConstructor
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private final ActivityMapper activityMapper;
    private final ChatLogMapper chatLogMapper;
    private final HeritageService heritageService;
    private final HeritageMapper heritageMapper;
    private final ObjectMapper objectMapper;
    private volatile HttpClient httpClient;

    // 每个会话记住上一次聊到的档案，支持“它/这个/还有呢”这类追问
    private final Map<String, List<Long>> context = new ConcurrentHashMap<>();

    @Value("${app.openai.api-key:}")
    private String apiKey;

    @Value("${app.openai.model:gpt-4.1-mini}")
    private String model;

    @Value("${app.openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;

    // 口语说法 → 馆藏正式名称，解决“绣花/看戏/把脉”这类问法匹配不到的问题
    private static final Map<String, String> ALIASES = new LinkedHashMap<>();
    // 提问里的口头语，切词前先剔除，避免“什么/为什么/一下”到处命中
    private static final List<String> STOP_WORDS = List.of(
            "请问", "我想", "想了解", "了解", "知道", "告诉我", "介绍", "一下", "什么", "怎么", "怎样", "如何",
            "为什么", "为啥", "是不是", "有没有", "能不能", "可不可以", "可以", "到底", "究竟", "你觉得",
            "这个", "那个", "它们", "他们", "我们", "你们", "还是", "以及", "关于", "的话", "一下子"
    );

    static {
        ALIASES.put("刺绣", "苏绣");
        ALIASES.put("绣花", "苏绣");
        ALIASES.put("针线", "苏绣");
        ALIASES.put("丝线", "苏绣");
        ALIASES.put("苏州", "苏绣");
        ALIASES.put("看戏", "昆曲");
        ALIASES.put("听戏", "昆曲");
        ALIASES.put("唱戏", "昆曲");
        ALIASES.put("戏曲", "昆曲");
        ALIASES.put("戏腔", "昆曲");
        ALIASES.put("水磨", "昆曲");
        ALIASES.put("昆山", "昆曲");
        ALIASES.put("瓷器", "景德镇手工制瓷");
        ALIASES.put("陶瓷", "景德镇手工制瓷");
        ALIASES.put("青花", "景德镇手工制瓷");
        ALIASES.put("拉坯", "景德镇手工制瓷");
        ALIASES.put("烧窑", "景德镇手工制瓷");
        ALIASES.put("影子戏", "皮影戏");
        ALIASES.put("皮影", "皮影戏");
        ALIASES.put("灯影", "皮影戏");
        ALIASES.put("木工", "榫卯营造技艺");
        ALIASES.put("榫头", "榫卯营造技艺");
        ALIASES.put("卯眼", "榫卯营造技艺");
        ALIASES.put("木结构", "榫卯营造技艺");
        ALIASES.put("不用钉子", "榫卯营造技艺");
        ALIASES.put("节气", "二十四节气");
        ALIASES.put("立冬", "二十四节气");
        ALIASES.put("霜降", "二十四节气");
        ALIASES.put("冬至", "二十四节气");
        ALIASES.put("农历", "二十四节气");
        ALIASES.put("时令", "二十四节气");
        ALIASES.put("簪花", "泉州簪花围");
        ALIASES.put("蟳埔", "泉州簪花围");
        ALIASES.put("头饰", "泉州簪花围");
        ALIASES.put("中医", "中医诊疗法");
        ALIASES.put("把脉", "中医诊疗法");
        ALIASES.put("养生", "中医诊疗法");
        ALIASES.put("中药", "中医诊疗法");
        ALIASES.put("望闻问切", "中医诊疗法");
    }

    // 类别 → 口语说法，用于“有哪些表演类的”“手工艺有哪些”这类提问
    private static final Map<String, List<String>> CATEGORY_WORDS = new LinkedHashMap<>();

    static {
        CATEGORY_WORDS.put("传统技艺", List.of("技艺", "手工艺", "手工", "工艺"));
        CATEGORY_WORDS.put("表演艺术", List.of("表演", "戏曲", "戏剧", "音乐", "舞蹈", "唱"));
        CATEGORY_WORDS.put("民俗节庆", List.of("民俗", "节庆", "节日", "节气"));
        CATEGORY_WORDS.put("传统美术", List.of("美术", "绘画", "画画"));
        CATEGORY_WORDS.put("传统医药", List.of("医药", "中医", "医术"));
        CATEGORY_WORDS.put("民间文学", List.of("文学", "传说", "故事"));
    }

    private enum Intent {        GREETING, HELP, ACTIVITY, LIST, RECOMMEND, COMPARE, HISTORY, CRAFT,
        INHERITANCE, REGION, LEVEL, RANKING, INTRO
    }

    public ChatResult chat(String question, AuthSession.SessionUser user) {
        return chat(question, user, user == null ? "guest" : "u" + user.id());
    }

    public ChatResult chat(String question, AuthSession.SessionUser user, String sessionKey) {
        String raw = question == null ? "" : question.trim();
        Intent intent = detectIntent(raw);
        List<HeritageItem> matches = match(raw);

        // 追问：这次没匹配到具体项目，但句子里有指代词，就沿用上一次聊的档案
        if (matches.isEmpty() && isFollowUp(raw)) {
            List<Long> last = context.getOrDefault(sessionKey, List.of());
            matches = last.stream().map(heritageMapper::findById).filter(item -> item != null).toList();
        }
        if (!matches.isEmpty() && intent != Intent.RANKING) {
            context.put(sessionKey, matches.stream().limit(3).map(HeritageItem::getId).toList());
        }
        // 对比类问题按用户在句子里提到的先后顺序排列，保证“对比A和B”先讲A
        if (intent == Intent.COMPARE && matches.size() >= 2) {
            matches = new ArrayList<>(matches);
            matches.sort(Comparator.comparingInt(item -> {
                int index = raw.indexOf(item.getTitle());
                return index < 0 ? Integer.MAX_VALUE : index;
            }));
        }

        List<MatchedRef> refs = matches.stream().limit(3)
                .map(item -> new MatchedRef(item.getId(), item.getTitle())).toList();
        ChatResult result;
        try {
            result = apiKey != null && !apiKey.isBlank()
                    ? remoteReply(raw, intent, matches, refs)
                    : localReply(raw, intent, matches, refs);
        } catch (Exception exception) {
            log.warn("AI provider unavailable, using curated knowledge: {}", exception.getMessage());
            result = localReply(raw, intent, matches, refs);
        }

        ChatLog chatLog = new ChatLog();
        chatLog.setUserId(user == null ? null : user.id());
        chatLog.setUserName(user == null ? "访客" : user.username());
        chatLog.setQuestion(raw);
        chatLog.setAnswer(result.reply());
        chatLog.setSource(result.source());
        chatLogMapper.insert(chatLog);
        return result;
    }

    public List<ChatLog> history(Long userId) {
        return chatLogMapper.findByUser(userId);
    }

    // ---------- 听懂问题 ----------

    private Intent detectIntent(String question) {
        String q = question.toLowerCase();
        if (q.matches(".*(你好|您好|hi|hello|在吗|你是谁|你叫什么).*")) {
            return Intent.GREETING;
        }
        if (q.matches(".*(能做什么|会什么|帮助|怎么用|使用说明|你能).*")) {
            return Intent.HELP;
        }
        if (q.matches(".*(活动|体验|工坊|研学|预约|报名|门票|什么时候有|周末去|哪里可以玩).*")) {
            return Intent.ACTIVITY;
        }
        if (q.matches(".*(最火|热门|排行|榜单|最受欢迎|看的人最多|收藏最多).*")) {
            return Intent.RANKING;
        }
        if (q.matches(".*(区别|不同|对比|相比|哪个好|异同|比较).*")) {
            return Intent.COMPARE;
        }
        if (q.matches(".*(有哪些|都有什么|列举|多少种|多少项|分类|类别|都有哪).*")) {
            return Intent.LIST;
        }
        if (q.matches(".*(推荐|建议看|值得看|第一次|新手|入门看|随便看|看点什么).*")) {
            return Intent.RECOMMEND;
        }
        if (q.matches(".*(历史|起源|由来|什么时候出现|哪个朝代|多少年|发展|演变|来源).*")) {
            return Intent.HISTORY;
        }
        if (q.matches(".*(怎么做|工艺|工序|步骤|技法|针法|材料|工具|难学|难不难|制作|流程|手法).*")) {
            return Intent.CRAFT;
        }
        if (q.matches(".*(传承|现状|失传|年轻人|保护|活化|今天|当代|现在怎么).*")) {
            return Intent.INHERITANCE;
        }
        if (q.matches(".*(在哪|哪里|哪个省|哪个地方|地区|产地|发源).*")) {
            return Intent.REGION;
        }
        if (q.matches(".*(级别|名录|国家级|世界级|人类非遗|申报|入选|哪一年列入).*")) {
            return Intent.LEVEL;
        }
        return Intent.INTRO;
    }

    private boolean isFollowUp(String question) {
        return question.matches(".*(它|这个|那个|还有呢|继续|再说|详细点|展开|接着).*");
    }

    private List<HeritageItem> match(String question) {
        String normalized = normalize(question);
        if (normalized.isEmpty()) {
            return List.of();
        }
        // 口语说法先替换成正式名称，让“绣花怎么做”也能命中苏绣
        Set<String> expanded = new LinkedHashSet<>();
        expanded.add(normalized);
        ALIASES.forEach((alias, title) -> {
            if (normalized.contains(alias)) {
                expanded.add(title.toLowerCase());
            }
        });
        Set<String> grams = grams(normalized);

        return heritageService.allActive().stream()
                .map(item -> Map.entry(item, score(item, expanded, grams)))
                .filter(entry -> entry.getValue() >= 10)
                .sorted(Comparator.comparingInt((Map.Entry<HeritageItem, Integer> entry) -> entry.getValue()).reversed())
                .limit(4)
                .map(Map.Entry::getKey)
                .toList();
    }

    private int score(HeritageItem item, Set<String> expanded, Set<String> grams) {
        String title = item.getTitle().toLowerCase();
        String head = Stream.of(item.getCategory(), item.getRegion(), item.getTags(), item.getSummary())
                .filter(value -> value != null).reduce("", (a, b) -> a + " " + b).toLowerCase();
        String body = Stream.of(item.getDescription(), item.getHistory(), item.getInheritance())
                .filter(value -> value != null).reduce("", (a, b) -> a + " " + b).toLowerCase();
        int score = 0;
        for (String text : expanded) {
            if (text.contains(title)) {
                score += 50;
            }
            if (item.getCategory() != null && text.contains(item.getCategory().toLowerCase())) {
                score += 14;
            }
            if (item.getRegion() != null) {
                for (String part : item.getRegion().split("[·\\s]+")) {
                    if (part.length() >= 2 && text.contains(part.toLowerCase())) {
                        score += 14;
                    }
                }
            }
        }
        int bodyHit = 0;
        for (String gram : grams) {
            if (title.contains(gram)) {
                score += 10;
            } else if (head.contains(gram)) {
                score += 5;
            } else if (body.contains(gram) && bodyHit < 4) {
                score += 2;
                bodyHit++;
            }
        }
        return score;
    }

    private String normalize(String question) {
        String text = question.toLowerCase().replaceAll("[，。！？、,.!?：:；;\\s\"'“”‘’（）()]+", "");
        for (String stop : STOP_WORDS) {
            text = text.replace(stop, "");
        }
        return text;
    }

    // 中文没有空格，用 2~4 字滑窗代替分词，覆盖“劈丝”“水磨调”这类专有说法
    private Set<String> grams(String text) {
        Set<String> result = new LinkedHashSet<>();
        for (int size = 2; size <= 4; size++) {
            for (int i = 0; i + size <= text.length(); i++) {
                result.add(text.substring(i, i + size));
            }
        }
        return result;
    }

    // ---------- 按问法作答 ----------

    private ChatResult localReply(String question, Intent intent, List<HeritageItem> matches, List<MatchedRef> refs) {
        List<Long> ids = matches.stream().limit(3).map(HeritageItem::getId).toList();
        switch (intent) {
            case GREETING -> {
                return new ChatResult(
                        "你好，我是「见微」非遗导览员。馆藏里有苏绣、昆曲、景德镇手工制瓷、二十四节气、泉州簪花围、皮影戏、榫卯营造技艺和中医诊疗法。"
                                + "你可以直接问“绣花难学吗”“昆曲什么时候入选世界非遗”“周末有什么体验活动”，我会按你问的那一点回答。",
                        List.of("苏绣是怎么做的？", "有哪些表演类非遗？", "最近有什么体验活动？"),
                        List.of(), refs, "curated");
            }
            case HELP -> {
                return new ChatResult(
                        "我能做四件事：\n1. 讲清楚一项非遗——它是什么、怎么做、从哪来、今天怎么传；\n"
                                + "2. 按类别或地区帮你挑，比如“有哪些传统技艺”“江南有什么”；\n"
                                + "3. 查近期活动与剩余名额；\n4. 对比两项非遗的差别。\n"
                                + "问得越具体，答得越准；说“它”“这个”我也知道你指的是上一条。",
                        List.of("对比苏绣和皮影戏", "推荐一个适合新手的", "榫卯为什么不用钉子？"),
                        List.of(), refs, "curated");
            }
            case ACTIVITY -> {
                return activityReply(refs);
            }
            case RANKING -> {
                List<HeritageItem> top = heritageMapper.topViewed(5);
                StringBuilder builder = new StringBuilder("按馆内真实浏览量，目前最热门的是：\n");
                for (int i = 0; i < top.size(); i++) {
                    builder.append(i + 1).append(". ").append(top.get(i).getTitle())
                            .append("（").append(top.get(i).getViewCount()).append(" 次浏览）\n");
                }
                builder.append("\n完整榜单在「热门榜单」页，那里还有收藏榜与口碑榜。");
                return new ChatResult(builder.toString(), List.of("苏绣讲了什么？", "有哪些体验活动？", "推荐一个冷门的"),
                        top.stream().limit(3).map(HeritageItem::getId).toList(), refs, "curated");
            }
            case LIST, RECOMMEND -> {
                // 问“有哪些表演类”时按类别过滤，而不是把全部馆藏都列出来；口语里的“表演类/医药类”也能对上
                final String askedCategory = askedCategoryOf(question);
                List<HeritageItem> pool;
                if (askedCategory != null) {
                    pool = heritageService.allActive().stream()
                            .filter(item -> askedCategory.equals(item.getCategory()))
                            .toList();
                } else {
                    pool = matches.isEmpty() ? heritageService.allActive() : matches;
                }
                if (pool.isEmpty()) {
                    pool = heritageService.allActive();
                }
                StringBuilder builder = new StringBuilder(intent == Intent.RECOMMEND
                        ? "给你挑了这几项，第一次看比较容易进入：\n" : "馆藏里符合条件的项目有：\n");
                pool.stream().limit(4).forEach(item -> builder.append("· ").append(item.getTitle())
                        .append("｜").append(item.getCategory()).append("｜").append(item.getRegion())
                        .append("\n  ").append(clip(item.getSummary(), 60)).append("\n"));
                builder.append("\n想看哪一项的细节，直接说名字就行。");
                return new ChatResult(builder.toString(), List.of("苏绣是怎么做的？", "昆曲的历史", "有什么体验活动？"),
                        pool.stream().limit(3).map(HeritageItem::getId).toList(), refs, "curated");
            }
            case COMPARE -> {
                if (matches.size() >= 2) {
                    HeritageItem left = matches.get(0);
                    HeritageItem right = matches.get(1);
                    String reply = "「" + left.getTitle() + "」与「" + right.getTitle() + "」的差别：\n\n"
                            + left.getTitle() + "：" + left.getCategory() + "，" + left.getRegion() + "。"
                            + clip(left.getSummary(), 70) + "\n\n"
                            + right.getTitle() + "：" + right.getCategory() + "，" + right.getRegion() + "。"
                            + clip(right.getSummary(), 70) + "\n\n"
                            + "一个偏" + left.getCategory() + "，一个偏" + right.getCategory()
                            + "，可以从材料、动作节奏和使用场景三个角度对照着看。";
                    return new ChatResult(reply, List.of(left.getTitle() + "的历史", right.getTitle() + "怎么做？", "还有类似的吗？"),
                            ids, refs, "curated");
                }
            }
            default -> {
            }
        }

        if (!matches.isEmpty()) {
            HeritageItem item = matches.get(0);
            String header = item.getTitle() + "｜" + item.getCategory() + "｜" + item.getRegion() + "\n";
            String body = switch (intent) {
                case HISTORY -> clip(item.getHistory(), 220);
                case CRAFT -> clip(item.getDescription(), 220);
                case INHERITANCE -> clip(item.getInheritance(), 220);
                case REGION -> "主要流传于" + item.getRegion() + "。\n" + clip(item.getSummary(), 120);
                case LEVEL -> item.getEra() + "。\n" + (item.getPublicRecord() == null
                        ? clip(item.getHistory(), 140) : item.getPublicRecord());
                default -> clip(item.getSummary(), 80) + "\n\n" + clip(item.getDescription(), 180);
            };
            String tail = matches.size() > 1 ? "\n\n相关的还有：" + matches.get(1).getTitle() + "，想听就说它的名字。" : "";
            return new ChatResult(header + body + tail, suggestionsFor(intent, item), ids, refs, "curated");
        }

        String catalogue = String.join("、", heritageService.allActive().stream().map(HeritageItem::getTitle).toList());
        return new ChatResult(
                "这个问题我在馆藏里没找到对应内容。目前收录的是：" + catalogue + "。\n"
                        + "你可以换个说法，比如问“绣花难不难”“看戏去哪听”“节气怎么来的”，或者直接说项目名。",
                List.of("有哪些传统技艺？", "最近有什么活动？", "推荐一个值得看的"),
                List.of(), List.of(), "curated");
    }

    // 活动答案改为读数据库真实场次，不再写死日期
    private ChatResult activityReply(List<MatchedRef> refs) {
        List<Activity> activities = activityMapper.findUpcoming();
        if (activities.isEmpty()) {
            return new ChatResult("目前没有开放预约的场次，你可以先在「岁时雅集」页看看往期活动。",
                    List.of("有哪些传统技艺？", "推荐一个值得看的", "苏绣是怎么做的？"), List.of(), refs, "curated");
        }
        StringBuilder builder = new StringBuilder("近期开放的岁时雅集有：\n");
        activities.stream().limit(4).forEach(activity -> builder.append("· ")
                .append(activity.getActivityDate()).append("（").append(activity.getSeason()).append("）")
                .append(activity.getTitle()).append("\n  地点：").append(activity.getLocation())
                .append("，余 ").append(activity.getSeats()).append(" 席\n"));
        builder.append("\n登录后在「岁时雅集」页可以直接预约，预约成功会生成入场核销码。");
        return new ChatResult(builder.toString(), List.of("怎么预约活动？", "苏绣工坊教什么？", "有哪些表演类非遗？"),
                List.of(1001L, 1002L), refs, "curated");
    }

    private List<String> suggestionsFor(Intent intent, HeritageItem item) {
        return switch (intent) {
            case HISTORY -> List.of(item.getTitle() + "怎么做？", item.getTitle() + "现在如何传承？", "还有类似的非遗吗？");
            case CRAFT -> List.of(item.getTitle() + "的历史", item.getTitle() + "在哪个地区？", "有什么体验活动？");
            case INHERITANCE -> List.of(item.getTitle() + "的历史", "有哪些体验活动？", "推荐一个值得看的");
            default -> List.of(item.getTitle() + "的历史", item.getTitle() + "是怎么做的？", "有什么体验活动？");
        };
    }

    // 从提问里认出用户想问的类别，认不出返回 null
    private String askedCategoryOf(String question) {
        for (Map.Entry<String, List<String>> entry : CATEGORY_WORDS.entrySet()) {
            if (question.contains(entry.getKey())) {
                return entry.getKey();
            }
            for (String word : entry.getValue()) {
                if (question.contains(word)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    private String clip(String text, int max) {        if (text == null) {
            return "";
        }
        String value = text.trim();
        if (value.length() <= max) {
            return value;
        }
        String cut = value.substring(0, max);
        int stop = Math.max(cut.lastIndexOf('。'), cut.lastIndexOf('；'));
        return stop > max / 2 ? cut.substring(0, stop + 1) : cut + "…";
    }

    // ---------- 大模型通道 ----------

    private ChatResult remoteReply(String question, Intent intent, List<HeritageItem> matches, List<MatchedRef> refs) throws Exception {
        String instructions = """
                你是中国非物质文化遗产数字馆「见微」的导览员。
                用户这次的提问意图是：%s。只回答用户问到的那一点，不要把项目资料整段复述。
                优先使用给出的馆藏资料；资料里没有的传承人、价格、政策不要编造，直接说明没有。
                医疗类内容只作文化科普，并提醒不能替代专业诊断。
                回答控制在 200 个汉字以内，口语化、分短段，不要输出 Markdown 表格。
                """.formatted(intent.name());
        String input = "用户问题：" + question + "\n\n可参考馆藏资料：\n" + contextText(matches);
        Map<String, Object> payload = Map.of(
                "model", model,
                "instructions", instructions,
                "input", input,
                "max_output_tokens", 600
        );
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl.replaceAll("/$", "") + "/responses"))
                .timeout(Duration.ofSeconds(22))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();
        HttpResponse<String> response = httpClient().send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("OpenAI Responses API returned " + response.statusCode());
        }
        String reply = extractOutputText(objectMapper.readTree(response.body()));
        if (reply.isBlank()) {
            throw new IllegalStateException("AI response did not contain text");
        }
        List<Long> matchedIds = matches.stream().limit(3).map(HeritageItem::getId).toList();
        List<String> suggestions = matches.isEmpty()
                ? List.of("有哪些传统技艺？", "最近有什么体验活动？", "推荐一个值得看的")
                : suggestionsFor(intent, matches.get(0));
        return new ChatResult(reply, suggestions, matchedIds, refs, "openai");
    }

    private String contextText(List<HeritageItem> matches) {
        List<HeritageItem> items = matches.isEmpty()
                ? heritageService.search(null, null, true).stream()
                        .map(view -> heritageService.findEntity(view.id())).toList()
                : matches;
        StringBuilder builder = new StringBuilder();
        for (HeritageItem item : items) {
            builder.append("项目：").append(item.getTitle())
                    .append("\n类别：").append(item.getCategory())
                    .append("\n地区：").append(item.getRegion())
                    .append("\n级别：").append(item.getEra())
                    .append("\n简介：").append(item.getSummary())
                    .append("\n工艺：").append(item.getDescription())
                    .append("\n历史：").append(item.getHistory())
                    .append("\n传承：").append(item.getInheritance())
                    .append("\n公开记录：").append(item.getPublicRecord() == null ? "" : item.getPublicRecord())
                    .append("\n\n");
        }
        for (Activity activity : activityMapper.findUpcoming()) {
            builder.append("活动：").append(activity.getTitle())
                    .append("\n日期：").append(activity.getActivityDate())
                    .append("\n地点：").append(activity.getLocation())
                    .append("\n类型：").append(activity.getCategory())
                    .append("\n剩余席位：").append(activity.getSeats())
                    .append("\n\n");
        }
        return builder.toString();
    }

    private String extractOutputText(JsonNode root) {
        if (root.hasNonNull("output_text")) {
            return root.get("output_text").asText();
        }
        List<String> parts = new ArrayList<>();
        JsonNode output = root.path("output");
        if (output.isArray()) {
            output.forEach(item -> item.path("content").forEach(part -> {
                if ("output_text".equals(part.path("type").asText())) {
                    parts.add(part.path("text").asText());
                }
            }));
        }
        return String.join("\n", parts).trim();
    }

    private HttpClient httpClient() {
        if (httpClient == null) {
            synchronized (this) {
                if (httpClient == null) {
                    httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
                }
            }
        }
        return httpClient;
    }

    public record ChatResult(
            String reply,
            List<String> suggestions,
            List<Long> matchedIds,
            List<MatchedRef> matchedItems,
            String source
    ) {
    }

    public record MatchedRef(Long id, String title) {
    }
}
