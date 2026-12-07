package com.campus.lostfound.repository;

import com.campus.lostfound.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserIdOrderByCreateTimeDesc(Long userId, Pageable pageable);

    long countByUserIdAndIsRead(Long userId, Integer isRead);

    void deleteByUserId(Long userId);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = 1 "
            + "WHERE n.userId = :userId AND n.isRead = 0")
    int markAllRead(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM Notification n WHERE n.bizType = :bizType AND n.bizId = :bizId")
    void deleteByBiz(@Param("bizType") String bizType, @Param("bizId") Long bizId);
}
