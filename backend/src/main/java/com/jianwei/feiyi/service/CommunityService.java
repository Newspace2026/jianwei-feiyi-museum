package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.dto.CommentView;
import com.jianwei.feiyi.entity.Comment;
import com.jianwei.feiyi.entity.HeritageItem;
import com.jianwei.feiyi.entity.Notice;
import com.jianwei.feiyi.mapper.CommentExtraMapper;
import com.jianwei.feiyi.mapper.CommentMapper;
import com.jianwei.feiyi.mapper.HeritageMapper;
import com.jianwei.feiyi.mapper.MessageMapper;
import com.jianwei.feiyi.mapper.NoticeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

// 社区业务：站内公告的发布维护，档案评论的发表、隐藏与删除，以及盖楼回复与点赞
@Service
@RequiredArgsConstructor
public class CommunityService {

    private final NoticeMapper noticeMapper;
    private final CommentMapper commentMapper;
    private final CommentExtraMapper commentExtraMapper;
    private final HeritageMapper heritageMapper;
    private final MessageMapper messageMapper;
    private final GrowthService growthService;

    public List<Notice> notices(int limit) {
        return noticeMapper.findActive(limit);
    }

    public List<Notice> allNotices() {
        return noticeMapper.findAll();
    }

    @Transactional
    public Notice saveNotice(Long id, NoticeInput input) {
        Notice notice = new Notice();
        notice.setId(id);
        notice.setTitle(input.title().trim());
        notice.setContent(input.content().trim());
        notice.setLevel(input.level() == null || input.level().isBlank() ? "normal" : input.level());
        notice.setStatus(input.status() == null ? 1 : input.status());
        if (id == null) {
            noticeMapper.insert(notice);
            return notice;
        }
        if (noticeMapper.update(notice) == 0) {
            throw new BusinessException(404, "公告不存在");
        }
        return notice;
    }

    @Transactional
    public void deleteNotice(Long id) {
        if (noticeMapper.delete(id) == 0) {
            throw new BusinessException(404, "公告不存在");
        }
    }

    public List<CommentView> comments(Long heritageId) {
        return comments(heritageId, null);
    }

    // 列表里一并带出点赞数、当前用户是否赞过与楼中楼回复
    public List<CommentView> comments(Long heritageId, Long userId) {
        List<CommentView> list = commentMapper.findByHeritage(heritageId, 30);
        for (CommentView view : list) {
            view.setLikeCount(commentExtraMapper.likeCount(view.getId()));
            view.setLiked(userId != null && commentExtraMapper.liked(view.getId(), userId) > 0);
            view.setReplies(commentExtraMapper.replies(view.getId()));
        }
        return list;
    }

    public List<CommentView> allComments() {
        return commentMapper.findAll();
    }

    @Transactional
    public CommentView addComment(Long heritageId, String content, AuthSession.SessionUser user) {
        // 只能评论仍在展示的档案；正文限 600 字，去掉首尾空白后不能为空
        HeritageItem item = heritageMapper.findById(heritageId);
        if (item == null || item.getStatus() != 1) {
            throw new BusinessException(404, "未找到该非遗项目");
        }
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            throw new BusinessException(400, "说点什么再发布吧");
        }
        if (text.length() > 600) {
            throw new BusinessException(400, "评论最多 600 字");
        }
        Comment comment = new Comment();
        comment.setHeritageId(heritageId);
        comment.setUserId(user.id());
        comment.setUserName(user.username());
        comment.setContent(text);
        comment.setStatus(1);
        commentMapper.insert(comment);
        growthService.award(user.id(), "comment", 5, "发表观展笔记");
        return commentMapper.findById(comment.getId());
    }

    // 楼中楼回复：回复后给原评论作者发一条站内消息
    @Transactional
    public List<Map<String, Object>> reply(Long commentId, String content, AuthSession.SessionUser user) {
        CommentView target = commentMapper.findById(commentId);
        if (target == null) {
            throw new BusinessException(404, "评论不存在");
        }
        String text = content == null ? "" : content.trim();
        if (text.isEmpty() || text.length() > 300) {
            throw new BusinessException(400, "回复需要 1 至 300 字");
        }
        commentExtraMapper.insertReply(commentId, user.id(), user.username(), text);
        growthService.award(user.id(), "reply", 3, "回复了一条观展笔记");
        if (!target.getUserId().equals(user.id())) {
            messageMapper.insert(target.getUserId(), "reply", user.username() + " 回复了你的笔记",
                    text, "/heritage/" + target.getHeritageId());
        }
        return commentExtraMapper.replies(commentId);
    }

    @Transactional
    public void deleteReply(Long id, AuthSession.SessionUser user) {
        if (!"ADMIN".equals(user.role())) {
            throw new BusinessException(403, "只有管理员可以删除回复");
        }
        if (commentExtraMapper.deleteReply(id) == 0) {
            throw new BusinessException(404, "回复不存在");
        }
    }

    // 点赞可重复点击取消，返回最新点赞数与状态
    @Transactional
    public Map<String, Object> like(Long commentId, Long userId) {
        if (commentMapper.findById(commentId) == null) {
            throw new BusinessException(404, "评论不存在");
        }
        boolean liked = commentExtraMapper.liked(commentId, userId) > 0;
        if (liked) {
            commentExtraMapper.deleteLike(commentId, userId);
        } else {
            commentExtraMapper.insertLike(commentId, userId);
        }
        return Map.of("liked", !liked, "likeCount", commentExtraMapper.likeCount(commentId));
    }

    @Transactional
    public void deleteComment(Long id, AuthSession.SessionUser user) {
        // 只有评论作者本人或管理员可以删除
        CommentView target = commentMapper.findById(id);
        if (target == null) {
            throw new BusinessException(404, "评论不存在");
        }
        if (!target.getUserId().equals(user.id()) && !"ADMIN".equals(user.role())) {
            throw new BusinessException(403, "只能删除自己的评论");
        }
        commentMapper.delete(id);
    }

    @Transactional
    public void setCommentStatus(Long id, Integer status) {
        if (!List.of(0, 1).contains(status)) {
            throw new BusinessException(400, "无效的评论状态");
        }
        if (commentMapper.updateStatus(id, status) == 0) {
            throw new BusinessException(404, "评论不存在");
        }
    }

    public record NoticeInput(String title, String content, String level, Integer status) {
    }
}
