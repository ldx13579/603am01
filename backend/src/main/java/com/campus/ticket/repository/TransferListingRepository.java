package com.campus.ticket.repository;

import com.campus.ticket.entity.TransferListing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransferListingRepository extends JpaRepository<TransferListing, Long> {
    List<TransferListing> findByStatus(String status);
    List<TransferListing> findBySellerId(Long sellerId);
    Optional<TransferListing> findByOrderIdAndStatus(Long orderId, String status);
    List<TransferListing> findByStatusAndExpiresAtBefore(String status, LocalDateTime time);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TransferListing t WHERE t.id = :id")
    Optional<TransferListing> findByIdWithLock(@Param("id") Long id);
}
