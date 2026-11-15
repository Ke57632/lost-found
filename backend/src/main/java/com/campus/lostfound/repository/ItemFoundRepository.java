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

    long countByCreateTimeAfter(LocalDateTime time);

    /** 后台管理：状态 / 类别 / 关键词 组合筛选 */
    @Query("""
            SELECT f FROM ItemFound f
            WHERE (:status IS NULL OR f.status = :status)
              AND (:category IS NULL OR f.category = :category)
              AND (:keyword IS NULL
                   OR f.title LIKE CONCAT('%', :keyword, '%')
                   OR f.description LIKE CONCAT('%', :keyword, '%'))
            """)
    Page<ItemFound> search(@Param("status") Integer status,
                           @Param("category") String category,
                           @Param("keyword") String keyword,
                           Pageable pageable);

    /** 大屏：近 N 天每天的拾物数量（MySQL 5.7 兼容） */
    @Query(value = """
            SELECT DATE(create_time) AS d, COUNT(*) AS c
            FROM item_found
            WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL :days DAY)
            GROUP BY DATE(create_time)
            ORDER BY d
            """, nativeQuery = true)
    List<Object[]> countByDay(@Param("days") int days);

    /** 大屏：类别分布 */
    @Query("SELECT f.category, COUNT(f) FROM ItemFound f GROUP BY f.category ORDER BY COUNT(f) DESC")
    List<Object[]> countByCategory();

    /** 大屏：区域 Top N */
    @Query(value = """
            SELECT location, COUNT(*) AS c
            FROM item_found
            WHERE location IS NOT NULL AND location <> ''
            GROUP BY location
            ORDER BY c DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> countByLocation(@Param("limit") int limit);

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
