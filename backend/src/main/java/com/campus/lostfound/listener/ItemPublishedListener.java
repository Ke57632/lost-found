package com.campus.lostfound.listener;

import com.campus.lostfound.event.ItemPublishedEvent;
import com.campus.lostfound.service.MatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 监听物品发布事件，在事务提交后异步执行 AI 匹配
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ItemPublishedListener {

    private final MatchService matchService;

    @Async("matchExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onItemPublished(ItemPublishedEvent event) {
        if (event == null || event.id() == null) {
            return;
        }
        log.info("收到物品发布事件 type={}, id={}，开始异步匹配", event.type(), event.id());
        try {
            if ("lost".equals(event.type())) {
                matchService.matchForLost(event.id());
            } else if ("found".equals(event.type())) {
                matchService.matchForFound(event.id());
            }
        } catch (Exception e) {
            log.error("异步匹配异常 type={}, id={}", event.type(), event.id(), e);
        }
    }
}
