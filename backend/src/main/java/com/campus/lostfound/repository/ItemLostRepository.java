package com.campus.lostfound.repository;

import com.campus.lostfound.entity.ItemLost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ItemLostRepository extends JpaRepository<ItemLost, Long> {

    Page<ItemLost> findByStatus(Integer status, Pageable pageable);

    Page<ItemLost> findByCategoryAndStatus(String category, Integer status, Pageable pageable);

    Page<ItemLost> findByTitleContainingAndStatus(String keyword, Integer status, Pageable pageable);

    List<ItemLost> findByUserIdOrderByCreateTimeDesc(Long userId);

    long countByStatus(Integer status);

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
}
