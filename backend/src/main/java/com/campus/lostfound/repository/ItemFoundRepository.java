package com.campus.lostfound.repository;

import com.campus.lostfound.entity.ItemFound;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ItemFoundRepository extends JpaRepository<ItemFound, Long> {

    Page<ItemFound> findByStatus(Integer status, Pageable pageable);

    Page<ItemFound> findByCategoryAndStatus(String category, Integer status, Pageable pageable);

    Page<ItemFound> findByTitleContainingAndStatus(String keyword, Integer status, Pageable pageable);

    List<ItemFound> findByUserIdOrderByCreateTimeDesc(Long userId);

    long countByStatus(Integer status);

    /**
     * AI 匹配候选集：同类（含“其他”）+ 时间窗 + 待认领，按时间距离由近到远，最多 N 条
     */
    @Query(value = """
            SELECT * FROM item_found
            WHERE status = 0
              AND (category = :category OR category = '其他')
              AND found_time BETWEEN :from AND :to
            ORDER BY ABS(TIMESTAMPDIFF(HOUR, found_time, :baseTime)) ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<ItemFound> findCandidates(@Param("category") String category,
                                   @Param("from") LocalDateTime from,
                                   @Param("to") LocalDateTime to,
                                   @Param("baseTime") LocalDateTime baseTime,
                                   @Param("limit") int limit);
}
