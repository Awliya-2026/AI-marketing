package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Voucher;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {
    List<Voucher> findByCustomerUserId(Long customerId);
    Optional<Voucher> findByCodeIgnoreCase(String code);
}
