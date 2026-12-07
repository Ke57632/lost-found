package com.campus.lostfound.repository;

import com.campus.lostfound.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByOpenid(String openid);

    boolean existsByOpenid(String openid);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    long countByRole(Integer role);

    /** 后台管理：昵称 / 账号 / openid 模糊搜索 */
    @Query("""
            SELECT u FROM User u
            WHERE (:keyword IS NULL
                   OR u.nickname LIKE CONCAT('%', :keyword, '%')
                   OR u.username LIKE CONCAT('%', :keyword, '%')
                   OR u.openid LIKE CONCAT('%', :keyword, '%'))
            """)
    Page<User> search(@Param("keyword") String keyword, Pageable pageable);
}
