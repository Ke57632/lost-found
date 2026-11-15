package com.campus.lostfound.service;

import com.campus.lostfound.dto.ItemPublishDTO;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import org.springframework.data.domain.Page;

import java.util.List;

public interface ItemService {

    Long publishLost(ItemPublishDTO dto);

    Long publishFound(ItemPublishDTO dto);

    Page<ItemLost> pageLost(int page, int size, String category, String keyword);

    Page<ItemFound> pageFound(int page, int size, String category, String keyword);

    ItemLost getLost(Long id);

    ItemFound getFound(Long id);

    List<ItemLost> listMyLost(Long userId);

    List<ItemFound> listMyFound(Long userId);

    void updateLostStatus(Long id, Integer status);

    void updateFoundStatus(Long id, Integer status);
}
