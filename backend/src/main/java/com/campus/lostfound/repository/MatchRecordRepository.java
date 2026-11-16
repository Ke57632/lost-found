package com.campus.lostfound.repository;

import com.campus.lostfound.entity.MatchRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface MatchRecordRepository extends JpaRepository<MatchRecord, Long> {

    List<MatchRecord> findByLostIdOrderByAiScoreDesc(Long lostId);

    List<MatchRecord> findByFoundIdOrderByAiScoreDesc(Long foundId);

    List<MatchRecord> findTop10ByOrderByCreateTimeDesc();

    Page<MatchRecord> findByStatus(Integer status, Pageable pageable);

    long countByStatus(Integer status);

    long countByCreateTimeAfter(LocalDateTime time);

    @Modifying
    @Transactional
    @Query("DELETE FROM MatchRecord m WHERE m.lostId = :lostId")
    void deleteByLostId(@Param("lostId") Long lostId);

    @Modifying
    @Transactional
    @Query("DELETE FROM MatchRecord m WHERE m.foundId = :foundId")
    void deleteByFoundId(@Param("foundId") Long foundId);

    /**
     * 幂等插入：依赖 match_record.uk_lost_found，重复不会再写一条
     *
     * @return 影响行数（0 表示已存在）
     */
    @Modifying
    @Transactional
    @Query(value = """
            INSERT IGNORE INTO match_record (lost_id, found_id, ai_score, ai_reason, match_type, cost_ms)
            VALUES (:lostId, :foundId, :score, :reason, :matchType, :costMs)
            """, nativeQuery = true)
    int insertIgnore(@Param("lostId") Long lostId,
                     @Param("foundId") Long foundId,
                     @Param("score") double score,
                     @Param("reason") String reason,
                     @Param("matchType") int matchType,
                     @Param("costMs") int costMs);
}
