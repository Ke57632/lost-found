package com.campus.lostfound.common;

import lombok.Data;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 分页返回体：比直接返回 Spring 的 Page 更稳定，前端字段固定
 */
@Data
public class PageResult<T> {

    private List<T> content;
    private long total;
    private int page;
    private int size;
    private boolean hasNext;

    public static <T> PageResult<T> of(Page<T> p) {
        PageResult<T> r = new PageResult<>();
        r.content = p.getContent();
        r.total = p.getTotalElements();
        r.page = p.getNumber();
        r.size = p.getSize();
        r.hasNext = p.hasNext();
        return r;
    }
}
