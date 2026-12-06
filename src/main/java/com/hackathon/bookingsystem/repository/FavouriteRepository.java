package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Favourite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface FavouriteRepository extends JpaRepository<Favourite, Long> {
    List<Favourite> findByCustomerUserId(Long customerId);
    boolean existsByCustomerUserIdAndBusinessBusinessId(Long customerId, Long businessId);

    @Transactional
    void deleteByCustomerUserIdAndBusinessBusinessId(Long customerId, Long businessId);
}
