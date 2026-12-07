package com.campus.lostfound.service;

import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.dto.AdminUserDTO;
import com.campus.lostfound.dto.RecentMatchVO;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.entity.User;

public interface AdminService {

    PageResult<ItemLost> pageLost(int page, int size, Integer status, String category, String keyword);

    PageResult<ItemFound> pageFound(int page, int size, Integer status, String category, String keyword);

    void deleteLost(Long id);

    void deleteFound(Long id);

    PageResult<RecentMatchVO> pageMatch(int page, int size, Integer status);

    void updateMatchStatus(Long id, Integer status);

    PageResult<User> pageUser(int page, int size, String keyword);

    User createUser(AdminUserDTO dto);

    void deleteUser(Long id, Long currentUserId);
}
