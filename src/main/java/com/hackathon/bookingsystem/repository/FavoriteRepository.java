package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findByCustomerUserId(Long customerId);
    boolean existsByCustomerUserIdAndBusinessBusinessId(Long customerId, Long businessId);

    @Transactional
    void deleteByCustomerUserIdAndBusinessBusinessId(Long customerId, Long businessId);
}
