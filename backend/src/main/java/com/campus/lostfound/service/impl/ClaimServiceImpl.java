package com.campus.lostfound.service.impl;

import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.dto.ClaimApplyDTO;
import com.campus.lostfound.dto.ClaimAuditDTO;
import com.campus.lostfound.dto.ClaimVO;
import com.campus.lostfound.dto.ClaimVerifyDTO;
import com.campus.lostfound.entity.ClaimRecord;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.repository.ClaimRecordRepository;
import com.campus.lostfound.repository.ItemFoundRepository;
import com.campus.lostfound.repository.ItemLostRepository;
import com.campus.lostfound.repository.UserRepository;
import com.campus.lostfound.service.ClaimService;
import com.campus.lostfound.service.DashboardService;
import com.campus.lostfound.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimServiceImpl implements ClaimService {

    /** 0 待审核 / 1 已通过 / 2 已驳回 / 3 已核销 */
    private static final int PENDING = 0;
    private static final int APPROVED = 1;
    private static final int REJECTED = 2;
    private static final int COMPLETED = 3;

    private final ClaimRecordRepository claimRepo;
    private final ItemLostRepository lostRepo;
    private final ItemFoundRepository foundRepo;
    private final UserRepository userRepo;
    private final NotificationService notificationService;
    private final DashboardService dashboardService;

    // ==================== 发起认领 ====================

    @Override
    @Transactional
    public ClaimVO apply(ClaimApplyDTO dto) {
        ItemLost lost = lostRepo.findById(dto.getLostId())
                .orElseThrow(() -> new BusinessException(404, "失物记录不存在"));
        ItemFound found = foundRepo.findById(dto.getFoundId())
                .orElseThrow(() -> new BusinessException(404, "拾物记录不存在"));

        if (!lost.getUserId().equals(dto.getOperatorId())) {
            throw new BusinessException(403, "只有失主本人可以发起认领");
        }
        if (lost.getUserId().equals(found.getUserId())) {
            throw new BusinessException("不能认领自己发布的拾物");
        }
        if (lost.getStatus() != null && lost.getStatus() >= 2) {
            throw new BusinessException("该失物已找回或已关闭，不能重复认领");
        }
        if (found.getStatus() != null && found.getStatus() >= 2) {
            throw new BusinessException("该拾物已归还或已关闭，不能重复认领");
        }

        ClaimRecord claim = claimRepo.findFirstByLostIdAndFoundId(lost.getId(), found.getId())
                .orElseGet(ClaimRecord::new);
        if (claim.getId() != null) {
            int status = claim.getStatus() == null ? PENDING : claim.getStatus();
            if (status == PENDING || status == APPROVED || status == COMPLETED) {
                throw new BusinessException("该失物与拾物之间已存在认领申请，请勿重复提交");
            }
            // 上一次被驳回，允许重新发起
            claim.setVerifyCode(null);
            claim.setAuditRemark(null);
            claim.setAuditTime(null);
            claim.setCompleteTime(null);
        }

        claim.setLostId(lost.getId());
        claim.setFoundId(found.getId());
        claim.setClaimantId(lost.getUserId());
        claim.setKeeperId(found.getUserId());
        claim.setClaimDesc(dto.getClaimDesc());
        claim.setStatus(PENDING);
        ClaimRecord saved = claimRepo.save(claim);

        notificationService.notify(found.getUserId(), "claim", "收到新的认领申请",
                "有失主申请认领你发布的《" + found.getTitle() + "》，请及时审核",
                "claim", saved.getId());

        log.info("发起认领 id={}, lostId={}, foundId={}, claimant={}",
                saved.getId(), lost.getId(), found.getId(), lost.getUserId());
        return toVO(saved, dto.getOperatorId(), false);
    }

    // ==================== 查询 ====================

    @Override
    public List<ClaimVO> listMy(Long userId) {
        requireUser(userId);
        List<ClaimRecord> list = claimRepo.findByClaimantIdOrKeeperIdOrderByCreateTimeDesc(userId, userId);
        return toVOs(list, userId, false);
    }

    @Override
    public PageResult<ClaimVO> pageForAdmin(int page, int size, Integer status) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createTime"));
        Page<ClaimRecord> records = status == null
                ? claimRepo.findAll(pageable)
                : claimRepo.findByStatus(status, pageable);

        PageResult<ClaimVO> result = new PageResult<>();
        result.setContent(toVOs(records.getContent(), null, true));
        result.setTotal(records.getTotalElements());
        result.setPage(records.getNumber());
        result.setSize(records.getSize());
        result.setHasNext(records.hasNext());
        return result;
    }

    // ==================== 审核 ====================

    @Override
    @Transactional
    public ClaimVO audit(Long id, ClaimAuditDTO dto) {
        ClaimRecord claim = requireClaim(id);
        User operator = requireUser(dto.getOperatorId());
        if (!claim.getKeeperId().equals(operator.getId()) && !isAdmin(operator)) {
            throw new BusinessException(403, "只有拾主或管理员可以审核认领");
        }
        if (claim.getStatus() == null || claim.getStatus() != PENDING) {
            throw new BusinessException("该认领申请已处理，不能重复审核");
        }

        boolean approved = Boolean.TRUE.equals(dto.getApproved());
        claim.setStatus(approved ? APPROVED : REJECTED);
        claim.setAuditRemark(dto.getRemark());
        claim.setAuditTime(LocalDateTime.now());

        ItemLost lost = lostRepo.findById(claim.getLostId()).orElse(null);
        ItemFound found = foundRepo.findById(claim.getFoundId()).orElse(null);
        String itemTitle = found == null ? "拾物" : found.getTitle();

        if (approved) {
            if (claim.getVerifyCode() == null || claim.getVerifyCode().isBlank()) {
                claim.setVerifyCode(String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000)));
            }
            // 审核通过后双方进入「已匹配」，等待线下核销
            if (lost != null) {
                lost.setStatus(1);
                lostRepo.save(lost);
            }
            if (found != null) {
                found.setStatus(1);
                foundRepo.save(found);
            }
            notificationService.notify(claim.getClaimantId(), "audit", "认领申请已通过",
                    "你对《" + itemTitle + "》的认领申请已通过，核销码 " + claim.getVerifyCode()
                            + "，请与拾主约定时间线下核销",
                    "claim", claim.getId());
        } else {
            notificationService.notify(claim.getClaimantId(), "audit", "认领申请被驳回",
                    "你对《" + itemTitle + "》的认领申请被驳回"
                            + (dto.getRemark() == null || dto.getRemark().isBlank() ? "" : "：" + dto.getRemark()),
                    "claim", claim.getId());
        }

        ClaimRecord saved = claimRepo.save(claim);
        dashboardService.evictCache();
        log.info("认领审核 id={}, approved={}, operator={}", id, approved, operator.getId());
        return toVO(saved, operator.getId(), isAdmin(operator));
    }

    // ==================== 线下核销 ====================

    @Override
    @Transactional
    public ClaimVO verify(Long id, ClaimVerifyDTO dto) {
        ClaimRecord claim = requireClaim(id);
        User operator = requireUser(dto.getOperatorId());
        if (!claim.getKeeperId().equals(operator.getId()) && !isAdmin(operator)) {
            throw new BusinessException(403, "只有拾主或管理员可以核销");
        }
        if (claim.getStatus() == null || claim.getStatus() != APPROVED) {
            throw new BusinessException("只有审核通过的认领才能核销");
        }
        String code = dto.getCode() == null ? "" : dto.getCode().trim();
        if (!isAdmin(operator) && !code.equals(claim.getVerifyCode())) {
            throw new BusinessException("核销码不正确，请核对认领人出示的 6 位数字");
        }

        claim.setStatus(COMPLETED);
        claim.setCompleteTime(LocalDateTime.now());

        ItemLost lost = lostRepo.findById(claim.getLostId()).orElse(null);
        ItemFound found = foundRepo.findById(claim.getFoundId()).orElse(null);
        if (lost != null) {
            lost.setStatus(2);
            lostRepo.save(lost);
        }
        if (found != null) {
            found.setStatus(2);
            foundRepo.save(found);
        }

        String title = found == null ? "物品" : found.getTitle();
        notificationService.notify(claim.getClaimantId(), "audit", "认领已完成核销",
                "《" + title + "》已完成线下核销，感谢使用校园失物招领平台", "claim", claim.getId());
        notificationService.notify(claim.getKeeperId(), "audit", "物品已归还",
                "你捡到的《" + title + "》已完成核销并归还失主，感谢你的拾金不昧", "claim", claim.getId());

        ClaimRecord saved = claimRepo.save(claim);
        dashboardService.evictCache();
        log.info("认领核销 id={}, operator={}", id, operator.getId());
        return toVO(saved, operator.getId(), isAdmin(operator));
    }

    // ==================== 工具 ====================

    private ClaimRecord requireClaim(Long id) {
        return claimRepo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "认领记录不存在"));
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        return userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
    }

    private boolean isAdmin(User user) {
        return user.getRole() != null && user.getRole() == 1;
    }

    private List<ClaimVO> toVOs(List<ClaimRecord> records, Long viewerId, boolean admin) {
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> lostIds = records.stream().map(ClaimRecord::getLostId).distinct().toList();
        List<Long> foundIds = records.stream().map(ClaimRecord::getFoundId).distinct().toList();
        List<Long> userIds = records.stream()
                .flatMap(c -> java.util.stream.Stream.of(c.getClaimantId(), c.getKeeperId()))
                .distinct()
                .toList();

        Map<Long, ItemLost> lostMap = lostRepo.findAllById(lostIds).stream()
                .collect(Collectors.toMap(ItemLost::getId, x -> x, (a, b) -> a));
        Map<Long, ItemFound> foundMap = foundRepo.findAllById(foundIds).stream()
                .collect(Collectors.toMap(ItemFound::getId, x -> x, (a, b) -> a));
        Map<Long, User> userMap = userRepo.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, x -> x, (a, b) -> a));

        return records.stream()
                .map(c -> buildVO(c, lostMap.get(c.getLostId()), foundMap.get(c.getFoundId()),
                        userMap, viewerId, admin))
                .toList();
    }

    private ClaimVO toVO(ClaimRecord claim, Long viewerId, boolean admin) {
        ItemLost lost = lostRepo.findById(claim.getLostId()).orElse(null);
        ItemFound found = foundRepo.findById(claim.getFoundId()).orElse(null);
        List<Long> ids = List.of(claim.getClaimantId(), claim.getKeeperId());
        Map<Long, User> users = userRepo.findAllById(ids).stream()
                .collect(Collectors.toMap(User::getId, x -> x, (a, b) -> a));
        return buildVO(claim, lost, found, users, viewerId, admin);
    }

    private ClaimVO buildVO(ClaimRecord c, ItemLost lost, ItemFound found,
                            Map<Long, User> users, Long viewerId, boolean admin) {
        ClaimVO vo = new ClaimVO();
        vo.setId(c.getId());
        vo.setLostId(c.getLostId());
        vo.setFoundId(c.getFoundId());
        vo.setLostTitle(lost == null ? "已删除" : lost.getTitle());
        vo.setFoundTitle(found == null ? "已删除" : found.getTitle());
        vo.setCategory(found != null ? found.getCategory() : (lost == null ? null : lost.getCategory()));
        vo.setLocation(found != null ? found.getLocation() : (lost == null ? null : lost.getLocation()));
        vo.setImageUrl(found != null ? found.getImageUrl() : (lost == null ? null : lost.getImageUrl()));
        vo.setClaimantId(c.getClaimantId());
        vo.setKeeperId(c.getKeeperId());
        vo.setClaimantName(userName(users, c.getClaimantId()));
        vo.setKeeperName(userName(users, c.getKeeperId()));
        vo.setClaimDesc(c.getClaimDesc());
        vo.setStatus(c.getStatus());
        vo.setAuditRemark(c.getAuditRemark());
        vo.setAuditTime(c.getAuditTime());
        vo.setCompleteTime(c.getCompleteTime());
        vo.setCreateTime(c.getCreateTime());

        boolean canSeeCode = admin
                || (viewerId != null && viewerId.equals(c.getClaimantId()));
        vo.setVerifyCode(canSeeCode ? c.getVerifyCode() : null);
        return vo;
    }

    private String userName(Map<Long, User> users, Long id) {
        User u = users.get(id);
        if (u == null) {
            return "用户#" + id;
        }
        return u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname();
    }
}
