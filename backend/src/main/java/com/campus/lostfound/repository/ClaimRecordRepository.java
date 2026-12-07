package com.campus.lostfound.repository;

import com.campus.lostfound.entity.ClaimRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClaimRecordRepository extends JpaRepository<ClaimRecord, Long> {

    List<ClaimRecord> findByClaimantIdOrKeeperIdOrderByCreateTimeDesc(Long claimantId, Long keeperId);

    Page<ClaimRecord> findByStatus(Integer status, Pageable pageable);

    Optional<ClaimRecord> findFirstByLostIdAndFoundId(Long lostId, Long foundId);

    long countByStatus(Integer status);

    @Modifying
    @Query("DELETE FROM ClaimRecord c WHERE c.claimantId = :userId OR c.keeperId = :userId")
    int deleteByUserId(@Param("userId") Long userId);

    @Query("SELECT c FROM ClaimRecord c WHERE c.status IN (0, 1) "
            + "AND (c.claimantId = :userId OR c.keeperId = :userId) "
            + "ORDER BY c.createTime DESC")
    List<ClaimRecord> findActiveByUser(@Param("userId") Long userId);

    /** 大屏：已核销认领的平均找回时长（小时） */
    @Query(value = """
            SELECT AVG(TIMESTAMPDIFF(MINUTE, COALESCE(l.lost_time, l.create_time), c.complete_time)) / 60
            FROM claim_record c
            JOIN item_lost l ON l.id = c.lost_id
            WHERE c.status = 3 AND c.complete_time IS NOT NULL
            """, nativeQuery = true)
    Double avgRecoveryHours();
}
