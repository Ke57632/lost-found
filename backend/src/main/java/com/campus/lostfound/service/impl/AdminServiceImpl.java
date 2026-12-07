package com.campus.lostfound.service.impl;

import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.dto.AdminUserDTO;
import com.campus.lostfound.dto.RecentMatchVO;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.entity.MatchRecord;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.repository.ClaimRecordRepository;
import com.campus.lostfound.repository.ItemFoundRepository;
import com.campus.lostfound.repository.ItemLostRepository;
import com.campus.lostfound.repository.MatchRecordRepository;
import com.campus.lostfound.repository.NotificationRepository;
import com.campus.lostfound.repository.UserRepository;
import com.campus.lostfound.service.AdminService;
import com.campus.lostfound.service.DashboardService;
import com.campus.lostfound.service.NotificationService;
import com.campus.lostfound.utils.PasswordUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final ItemLostRepository lostRepo;
    private final ItemFoundRepository foundRepo;
    private final MatchRecordRepository matchRepo;
    private final UserRepository userRepo;
    private final ClaimRecordRepository claimRepo;
    private final NotificationRepository notificationRepo;
    private final DashboardService dashboardService;
    private final NotificationService notificationService;

    private Pageable pageable(int page, int size, String sortField) {
        int p = Math.max(0, page);
        int s = Math.max(1, Math.min(size, 100));
        return PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, sortField));
    }

    private String clean(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    @Override
    public PageResult<ItemLost> pageLost(int page, int size, Integer status, String category, String keyword) {
        return PageResult.of(lostRepo.search(status, clean(category), clean(keyword),
                pageable(page, size, "createTime")));
    }

    @Override
    public PageResult<ItemFound> pageFound(int page, int size, Integer status, String category, String keyword) {
        return PageResult.of(foundRepo.search(status, clean(category), clean(keyword),
                pageable(page, size, "createTime")));
    }

    @Override
    @Transactional
    public void deleteLost(Long id) {
        if (!lostRepo.existsById(id)) {
            throw new BusinessException(404, "失物不存在");
        }
        matchRepo.deleteByLostId(id);
        lostRepo.deleteById(id);
        dashboardService.evictCache();
        log.info("后台删除失物 id={}", id);
    }

    @Override
    @Transactional
    public void deleteFound(Long id) {
        if (!foundRepo.existsById(id)) {
            throw new BusinessException(404, "拾物不存在");
        }
        matchRepo.deleteByFoundId(id);
        foundRepo.deleteById(id);
        dashboardService.evictCache();
        log.info("后台删除拾物 id={}", id);
    }

    @Override
    public PageResult<RecentMatchVO> pageMatch(int page, int size, Integer status) {
        Pageable pageable = pageable(page, size, "createTime");
        Page<MatchRecord> records = status == null
                ? matchRepo.findAll(pageable)
                : matchRepo.findByStatus(status, pageable);

        PageResult<RecentMatchVO> result = new PageResult<>();
        result.setContent(toVOList(records.getContent()));
        result.setTotal(records.getTotalElements());
        result.setPage(records.getNumber());
        result.setSize(records.getSize());
        result.setHasNext(records.hasNext());
        return result;
    }

    private List<RecentMatchVO> toVOList(List<MatchRecord> records) {
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> lostIds = records.stream().map(MatchRecord::getLostId).distinct().toList();
        List<Long> foundIds = records.stream().map(MatchRecord::getFoundId).distinct().toList();

        Map<Long, String> lostTitles = lostRepo.findAllById(lostIds).stream()
                .collect(Collectors.toMap(ItemLost::getId, i -> i.getTitle() == null ? "" : i.getTitle(), (a, b) -> a));
        Map<Long, String> foundTitles = foundRepo.findAllById(foundIds).stream()
                .collect(Collectors.toMap(ItemFound::getId, i -> i.getTitle() == null ? "" : i.getTitle(), (a, b) -> a));

        return records.stream().map(r -> {
            RecentMatchVO vo = new RecentMatchVO();
            vo.setId(r.getId());
            vo.setLostId(r.getLostId());
            vo.setLostTitle(lostTitles.getOrDefault(r.getLostId(), "已删除"));
            vo.setFoundId(r.getFoundId());
            vo.setFoundTitle(foundTitles.getOrDefault(r.getFoundId(), "已删除"));
            vo.setScore(r.getAiScore());
            vo.setReason(r.getAiReason());
            vo.setMatchType(r.getMatchType());
            vo.setStatus(r.getStatus());
            vo.setCostMs(r.getCostMs());
            vo.setCreateTime(r.getCreateTime());
            return vo;
        }).toList();
    }

    @Override
    @Transactional
    public void updateMatchStatus(Long id, Integer status) {
        if (status == null || status < 0 || status > 2) {
            throw new BusinessException("状态只能是 0 / 1 / 2");
        }
        MatchRecord record = matchRepo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "匹配记录不存在"));
        record.setStatus(status);
        matchRepo.save(record);

        // 确认匹配时，把对应的失物 / 拾物状态同步为「已匹配」，并通知双方
        if (status == 1) {
            ItemLost lost = lostRepo.findById(record.getLostId()).orElse(null);
            ItemFound found = foundRepo.findById(record.getFoundId()).orElse(null);
            if (lost != null) {
                lost.setStatus(1);
                lostRepo.save(lost);
            }
            if (found != null) {
                found.setStatus(1);
                foundRepo.save(found);
            }
            String lostTitle = lost == null ? "失物" : lost.getTitle();
            String foundTitle = found == null ? "拾物" : found.getTitle();
            if (lost != null) {
                notificationService.notify(lost.getUserId(), "match", "匹配结果已确认",
                        "失物《" + lostTitle + "》与拾物《" + foundTitle + "》的匹配已由管理员确认，可发起认领",
                        "match", record.getId());
            }
            if (found != null && (lost == null || !found.getUserId().equals(lost.getUserId()))) {
                notificationService.notify(found.getUserId(), "match", "匹配结果已确认",
                        "拾物《" + foundTitle + "》与失物《" + lostTitle + "》的匹配已确认，请留意失主的认领申请",
                        "match", record.getId());
            }
        }

        dashboardService.evictCache();
        log.info("更新匹配记录状态 id={}, status={}", id, status);
    }

    @Override
    public PageResult<User> pageUser(int page, int size, String keyword) {
        return PageResult.of(userRepo.search(clean(keyword), pageable(page, size, "id")));
    }

    @Override
    @Transactional
    public User createUser(AdminUserDTO dto) {
        String username = dto.getUsername().trim();
        if (userRepo.existsByUsername(username)) {
            throw new BusinessException("账号已存在，请换一个");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(PasswordUtils.encode(dto.getPassword()));
        user.setNickname(dto.getNickname().trim());
        user.setPhone(clean(dto.getPhone()));
        user.setRole(dto.getRole());
        User saved = userRepo.save(user);
        log.info("后台新增用户 id={}, username={}, role={}", saved.getId(), saved.getUsername(), saved.getRole());
        return saved;
    }

    @Override
    @Transactional
    public void deleteUser(Long id, Long currentUserId) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        if (currentUserId != null && currentUserId.equals(id)) {
            throw new BusinessException("不能删除当前登录账号");
        }
        if (Integer.valueOf(1).equals(user.getRole()) && userRepo.countByRole(1) <= 1) {
            throw new BusinessException("系统至少需要保留一个管理员账号");
        }

        // 先清理与用户关联的匹配、认领、站内消息和发布记录，避免留下孤儿数据
        List<ItemLost> losts = lostRepo.findByUserIdOrderByCreateTimeDesc(id);
        List<ItemFound> founds = foundRepo.findByUserIdOrderByCreateTimeDesc(id);
        losts.forEach(l -> matchRepo.deleteByLostId(l.getId()));
        founds.forEach(f -> matchRepo.deleteByFoundId(f.getId()));
        claimRepo.deleteByUserId(id);
        notificationRepo.deleteByUserId(id);
        lostRepo.deleteAll(losts);
        foundRepo.deleteAll(founds);
        userRepo.delete(user);

        dashboardService.evictCache();
        log.info("后台删除用户 id={}, username={}", id, user.getUsername());
    }
}
