package com.campus.lostfound.repository;

import com.campus.lostfound.entity.ItemLost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ItemLostRepository extends JpaRepository<ItemLost, Long> {

    Page<ItemLost> findByStatus(Integer status, Pageable pageable);

    Page<ItemLost> findByCategoryAndStatus(String category, Integer status, Pageable pageable);

    Page<ItemLost> findByTitleContainingAndStatus(String keyword, Integer status, Pageable pageable);

    List<ItemLost> findByUserIdOrderByCreateTimeDesc(Long userId);

    long countByStatus(Integer status);

    long countByCreateTimeAfter(java.time.LocalDateTime time);

    /** 后台管理：状态 / 类别 / 关键词 组合筛选 */
    @Query("""
            SELECT i FROM ItemLost i
            WHERE (:status IS NULL OR i.status = :status)
              AND (:category IS NULL OR i.category = :category)
              AND (:keyword IS NULL
                   OR i.title LIKE CONCAT('%', :keyword, '%')
                   OR i.description LIKE CONCAT('%', :keyword, '%'))
            """)
    Page<ItemLost> search(@Param("status") Integer status,
                          @Param("category") String category,
                          @Param("keyword") String keyword,
                          Pageable pageable);

    /** 大屏：近 N 天每天的失物数量（MySQL 5.7 兼容） */
    @Query(value = """
            SELECT DATE(create_time) AS d, COUNT(*) AS c
            FROM item_lost
            WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL :days DAY)
            GROUP BY DATE(create_time)
            ORDER BY d
            """, nativeQuery = true)
    List<Object[]> countByDay(@Param("days") int days);

    /** 大屏：类别分布 */
    @Query("SELECT i.category, COUNT(i) FROM ItemLost i GROUP BY i.category ORDER BY COUNT(i) DESC")
    List<Object[]> countByCategory();

    /** 大屏：区域 Top N */
    @Query(value = """
            SELECT location, COUNT(*) AS c
            FROM item_lost
            WHERE location IS NOT NULL AND location <> ''
            GROUP BY location
            ORDER BY c DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> countByLocation(@Param("limit") int limit);

    /**
     * AI 匹配候选集：同类（含“其他”）+ 时间窗 + 待寻找，按时间距离由近到远，最多 N 条
     */
    @Query(value = """
            SELECT * FROM item_lost
            WHERE status = 0
              AND (category = :category OR category = '其他')
              AND lost_time BETWEEN :from AND :to
            ORDER BY ABS(TIMESTAMPDIFF(HOUR, lost_time, :baseTime)) ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<ItemLost> findCandidates(@Param("category") String category,
                                  @Param("from") LocalDateTime from,
                                  @Param("to") LocalDateTime to,
                                  @Param("baseTime") LocalDateTime baseTime,
                                  @Param("limit") int limit);
}
