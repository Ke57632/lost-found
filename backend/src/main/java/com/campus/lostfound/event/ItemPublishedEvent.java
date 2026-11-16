package com.campus.lostfound.event;

/**
 * 物品发布事件：事务提交后再触发 AI 匹配，避免异步线程读不到未提交数据
 *
 * @param type lost / found
 * @param id   物品主键
 */
public record ItemPublishedEvent(String type, Long id) {

    public static ItemPublishedEvent lost(Long id) {
        return new ItemPublishedEvent("lost", id);
    }

    public static ItemPublishedEvent found(Long id) {
        return new ItemPublishedEvent("found", id);
    }
}
