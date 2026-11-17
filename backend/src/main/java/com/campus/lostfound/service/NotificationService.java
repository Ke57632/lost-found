package com.campus.lostfound.service;

import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.entity.Notification;
import com.campus.lostfound.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 站内消息：AI 匹配、认领申请、审核结果、核销完成等事件统一从这里发出。
 * 消息失败不能影响主业务，因此发送异常只记录日志。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepo;

    public void notify(Long userId, String type, String title, String content,
                       String bizType, Long bizId) {
        if (userId == null) {
            return;
        }
        try {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setType(type);
            n.setTitle(title);
            n.setContent(content);
            n.setBizType(bizType);
            n.setBizId(bizId);
            n.setIsRead(0);
            notificationRepo.save(n);
        } catch (Exception e) {
            log.warn("发送站内消息失败 userId={}, title={}: {}", userId, title, e.getMessage());
        }
    }

    public Page<Notification> page(Long userId, int page, int size) {
        int p = Math.max(0, page);
        int s = Math.min(Math.max(size, 1), 50);
        return notificationRepo.findByUserIdOrderByCreateTimeDesc(
                userId, PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "createTime")));
    }

    public long unreadCount(Long userId) {
        return notificationRepo.countByUserIdAndIsRead(userId, 0);
    }

    @Transactional
    public void markRead(Long id, Long userId) {
        Notification n = notificationRepo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "消息不存在"));
        if (!n.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作该消息");
        }
        n.setIsRead(1);
        notificationRepo.save(n);
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepo.markAllRead(userId);
    }
}
