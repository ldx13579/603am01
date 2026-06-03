package com.campus.ticket.service;

import com.campus.ticket.dto.OrderCacheDTO;
import com.campus.ticket.entity.Order;
import com.campus.ticket.entity.TransferListing;
import com.campus.ticket.repository.CheckinRecordRepository;
import com.campus.ticket.repository.OrderRepository;
import com.campus.ticket.repository.TicketTypeRepository;
import com.campus.ticket.repository.TransferListingRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class TransferService {
    private static final String TRANSFER_LOCK_PREFIX = "transfer:lock:";
    private static final long TRANSFER_LOCK_TTL_SECONDS = 10;
    private static final long DEFAULT_LISTING_EXPIRE_HOURS = 24;

    private final TransferListingRepository transferListingRepository;
    private final OrderRepository orderRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final CheckinRecordRepository checkinRecordRepository;
    private final QrCodeService qrCodeService;
    private final EmailService emailService;
    private final CheckinCacheService checkinCacheService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final StringRedisTemplate redisTemplate;

    public TransferService(TransferListingRepository transferListingRepository,
                           OrderRepository orderRepository,
                           TicketTypeRepository ticketTypeRepository,
                           CheckinRecordRepository checkinRecordRepository,
                           QrCodeService qrCodeService,
                           EmailService emailService,
                           CheckinCacheService checkinCacheService,
                           NotificationService notificationService,
                           AuditService auditService,
                           StringRedisTemplate redisTemplate) {
        this.transferListingRepository = transferListingRepository;
        this.orderRepository = orderRepository;
        this.ticketTypeRepository = ticketTypeRepository;
        this.checkinRecordRepository = checkinRecordRepository;
        this.qrCodeService = qrCodeService;
        this.emailService = emailService;
        this.checkinCacheService = checkinCacheService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public TransferListing createListing(Long userId, Long orderId, BigDecimal askingPrice) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("无权转让他人订单");
        }
        if (!"PAID".equals(order.getStatus())) {
            throw new RuntimeException("只能转让已支付的订单");
        }
        if (checkinRecordRepository.findByOrderId(orderId).isPresent()) {
            throw new RuntimeException("已签到的票不能转让");
        }
        if (transferListingRepository.findByOrderIdAndStatus(orderId, "ACTIVE").isPresent()) {
            throw new RuntimeException("该票已在转让中");
        }
        if (askingPrice == null || askingPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("转让价格不能为负数");
        }

        TransferListing listing = new TransferListing();
        listing.setOrderId(orderId);
        listing.setSellerId(userId);
        listing.setAskingPrice(askingPrice);
        listing.setStatus("ACTIVE");
        listing.setCreatedAt(LocalDateTime.now());
        listing.setExpiresAt(LocalDateTime.now().plusHours(DEFAULT_LISTING_EXPIRE_HOURS));

        TransferListing saved = transferListingRepository.save(listing);
        auditService.logTransferList(userId, orderId, saved.getId(), askingPrice.toString());
        return saved;
    }

    @Transactional
    public void cancelListing(Long userId, Long listingId) {
        TransferListing listing = transferListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("挂单不存在"));

        if (!listing.getSellerId().equals(userId)) {
            throw new RuntimeException("无权取消他人挂单");
        }
        if (!"ACTIVE".equals(listing.getStatus())) {
            throw new RuntimeException("只能取消进行中的挂单");
        }

        listing.setStatus("CANCELLED");
        transferListingRepository.save(listing);
    }

    public List<TransferListing> getActiveListings() {
        return transferListingRepository.findByStatus("ACTIVE");
    }

    public List<TransferListing> getMyListings(Long userId) {
        return transferListingRepository.findBySellerId(userId);
    }

    @Transactional
    public Order purchaseListing(Long buyerId, Long listingId) {
        if (!tryAcquireTransferLock(listingId)) {
            throw new RuntimeException("正在处理中，请稍后再试");
        }

        try {
            TransferListing listing = transferListingRepository.findByIdWithLock(listingId)
                    .orElseThrow(() -> new RuntimeException("挂单不存在"));

            if (!"ACTIVE".equals(listing.getStatus())) {
                throw new RuntimeException("该挂单已不可购买");
            }
            if (listing.getExpiresAt() != null && LocalDateTime.now().isAfter(listing.getExpiresAt())) {
                listing.setStatus("EXPIRED");
                transferListingRepository.save(listing);
                throw new RuntimeException("该挂单已过期");
            }
            if (listing.getSellerId().equals(buyerId)) {
                throw new RuntimeException("不能购买自己的挂单");
            }

            Order originalOrder = orderRepository.findById(listing.getOrderId())
                    .orElseThrow(() -> new RuntimeException("原始订单不存在"));

            if (!"PAID".equals(originalOrder.getStatus())) {
                throw new RuntimeException("原始票已失效");
            }
            if (checkinRecordRepository.findByOrderId(originalOrder.getId()).isPresent()) {
                throw new RuntimeException("该票已被签到，无法购买");
            }

            originalOrder.setStatus("TRANSFERRED");
            originalOrder.setQrCode(null);
            orderRepository.save(originalOrder);

            checkinCacheService.markInvalidated(originalOrder.getOrderNo());

            Order newOrder = new Order();
            newOrder.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
            newOrder.setUserId(buyerId);
            newOrder.setTicketTypeId(originalOrder.getTicketTypeId());
            newOrder.setQuantity(originalOrder.getQuantity());
            newOrder.setTotalAmount(listing.getAskingPrice());
            newOrder.setStatus("PAID");
            newOrder.setPaidAt(LocalDateTime.now());
            newOrder.setCreatedAt(LocalDateTime.now());

            String qrCode = qrCodeService.generateQrCode(newOrder.getOrderNo());
            newOrder.setQrCode(qrCode);
            newOrder = orderRepository.save(newOrder);

            listing.setStatus("SOLD");
            listing.setBuyerId(buyerId);
            listing.setNewOrderId(newOrder.getId());
            listing.setSoldAt(LocalDateTime.now());
            transferListingRepository.save(listing);

            Long eventId = ticketTypeRepository.findById(originalOrder.getTicketTypeId())
                    .map(tt -> tt.getEventId()).orElse(null);
            checkinCacheService.cacheOrderInfo(newOrder.getOrderNo(),
                    new OrderCacheDTO(newOrder.getId(), newOrder.getUserId(),
                            newOrder.getTicketTypeId(), eventId, "PAID"));

            emailService.sendTransferSuccessEmail(newOrder, originalOrder);
            emailService.sendTicketSoldEmail(listing, originalOrder);

            notificationService.notifyTransferSold(listing.getSellerId(),
                    originalOrder.getOrderNo(), listing.getAskingPrice().toString());
            notificationService.notifyTransferBought(buyerId, newOrder.getOrderNo());

            auditService.logTransferSold(listing.getSellerId(), originalOrder.getId(),
                    listing.getId(), listing.getAskingPrice().toString());
            auditService.logTransferBuy(buyerId, newOrder.getId(),
                    listing.getId(), listing.getAskingPrice().toString());

            return newOrder;
        } finally {
            releaseTransferLock(listingId);
        }
    }

    private boolean tryAcquireTransferLock(Long listingId) {
        try {
            Boolean result = redisTemplate.opsForValue()
                    .setIfAbsent(TRANSFER_LOCK_PREFIX + listingId, "1",
                            TRANSFER_LOCK_TTL_SECONDS, TimeUnit.SECONDS);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            return true;
        }
    }

    private void releaseTransferLock(Long listingId) {
        try {
            redisTemplate.delete(TRANSFER_LOCK_PREFIX + listingId);
        } catch (Exception e) {
            // lock will expire via TTL
        }
    }
}
