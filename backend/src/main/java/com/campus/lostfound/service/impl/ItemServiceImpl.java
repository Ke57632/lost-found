package com.campus.lostfound.service.impl;

import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.dto.ItemPublishDTO;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.event.ItemPublishedEvent;
import com.campus.lostfound.repository.ItemFoundRepository;
import com.campus.lostfound.repository.ItemLostRepository;
import com.campus.lostfound.service.ItemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ItemServiceImpl implements ItemService {

    private final ItemLostRepository lostRepo;
    private final ItemFoundRepository foundRepo;
    private final ApplicationEventPublisher eventPublisher;

    // ==================== 发布 ====================

    @Override
    @Transactional
    public Long publishLost(ItemPublishDTO dto) {
        ItemLost e = new ItemLost();
        e.setUserId(dto.getUserId());
        e.setTitle(dto.getTitle());
        e.setCategory(dto.getCategory());
        e.setDescription(dto.getDescription());
        e.setLocation(dto.getLocation());
        e.setLostTime(dto.getTime() == null ? LocalDateTime.now() : dto.getTime());
        e.setImageUrl(dto.getImageUrl());
        e.setContact(dto.getContact());
        e.setStatus(0);

        lostRepo.save(e);
        log.info("发布失物成功 id={}, title={}", e.getId(), e.getTitle());

        // 事务提交后异步触发 AI 匹配（见 ItemPublishedListener）
        eventPublisher.publishEvent(ItemPublishedEvent.lost(e.getId()));

        return e.getId();
    }

    @Override
    @Transactional
    public Long publishFound(ItemPublishDTO dto) {
        ItemFound e = new ItemFound();
        e.setUserId(dto.getUserId());
        e.setTitle(dto.getTitle());
        e.setCategory(dto.getCategory());
        e.setDescription(dto.getDescription());
        e.setLocation(dto.getLocation());
        e.setFoundTime(dto.getTime() == null ? LocalDateTime.now() : dto.getTime());
        e.setImageUrl(dto.getImageUrl());
        e.setContact(dto.getContact());
        e.setStatus(0);

        foundRepo.save(e);
        log.info("发布拾物成功 id={}, title={}", e.getId(), e.getTitle());

        // 事务提交后异步触发 AI 匹配（见 ItemPublishedListener）
        eventPublisher.publishEvent(ItemPublishedEvent.found(e.getId()));

        return e.getId();
    }

    // ==================== 查询 ====================

    @Override
    public Page<ItemLost> pageLost(int page, int size, String category, String keyword) {
        Pageable pageable = buildPageable(page, size);
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        boolean hasCategory = category != null && !category.isBlank();

        if (hasKeyword) {
            return lostRepo.findByTitleContainingAndStatus(keyword.trim(), 0, pageable);
        }
        if (hasCategory) {
            return lostRepo.findByCategoryAndStatus(category.trim(), 0, pageable);
        }
        return lostRepo.findByStatus(0, pageable);
    }

    @Override
    public Page<ItemFound> pageFound(int page, int size, String category, String keyword) {
        Pageable pageable = buildPageable(page, size);
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        boolean hasCategory = category != null && !category.isBlank();

        if (hasKeyword) {
            return foundRepo.findByTitleContainingAndStatus(keyword.trim(), 0, pageable);
        }
        if (hasCategory) {
            return foundRepo.findByCategoryAndStatus(category.trim(), 0, pageable);
        }
        return foundRepo.findByStatus(0, pageable);
    }

    @Override
    public ItemLost getLost(Long id) {
        return lostRepo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "失物记录不存在"));
    }

    @Override
    public ItemFound getFound(Long id) {
        return foundRepo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "拾物记录不存在"));
    }

    @Override
    public List<ItemLost> listMyLost(Long userId) {
        return lostRepo.findByUserIdOrderByCreateTimeDesc(userId);
    }

    @Override
    public List<ItemFound> listMyFound(Long userId) {
        return foundRepo.findByUserIdOrderByCreateTimeDesc(userId);
    }

    // ==================== 状态 ====================

    @Override
    @Transactional
    public void updateLostStatus(Long id, Integer status) {
        checkStatus(status);
        ItemLost e = getLost(id);
        e.setStatus(status);
        lostRepo.save(e);
    }

    @Override
    @Transactional
    public void updateFoundStatus(Long id, Integer status) {
        checkStatus(status);
        ItemFound e = getFound(id);
        e.setStatus(status);
        foundRepo.save(e);
    }

    // ==================== 工具 ====================

    private Pageable buildPageable(int page, int size) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), 50);
        return PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "createTime"));
    }

    private void checkStatus(Integer status) {
        if (status == null || status < 0 || status > 3) {
            throw new BusinessException("状态值不合法（只能是 0~3）");
        }
    }
}
