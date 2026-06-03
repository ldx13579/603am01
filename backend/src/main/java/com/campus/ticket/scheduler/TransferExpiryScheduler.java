package com.campus.ticket.scheduler;

import com.campus.ticket.entity.TransferListing;
import com.campus.ticket.repository.TransferListingRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class TransferExpiryScheduler {
    private final TransferListingRepository transferListingRepository;

    public TransferExpiryScheduler(TransferListingRepository transferListingRepository) {
        this.transferListingRepository = transferListingRepository;
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void expireListings() {
        List<TransferListing> expired = transferListingRepository
                .findByStatusAndExpiresAtBefore("ACTIVE", LocalDateTime.now());

        for (TransferListing listing : expired) {
            listing.setStatus("EXPIRED");
            transferListingRepository.save(listing);
        }

        if (!expired.isEmpty()) {
            System.out.println("[转让过期] 已过期 " + expired.size() + " 个挂单");
        }
    }
}
