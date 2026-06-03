package com.campus.ticket.hardware;

import com.campus.ticket.entity.CheckinRecord;
import com.campus.ticket.service.CheckinService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class HardwareCheckinClient {
    private static final Logger log = LoggerFactory.getLogger(HardwareCheckinClient.class);
    private final CheckinService checkinService;

    public HardwareCheckinClient(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    public CheckinResult processCheckin(String orderNo) {
        try {
            CheckinRecord record = checkinService.checkin(orderNo);
            log.info("硬件签到成功: orderNo={}, checkinTime={}", orderNo, record.getCheckinTime());
            return new CheckinResult(true, "签到成功", orderNo);
        } catch (RuntimeException e) {
            log.warn("硬件签到失败: orderNo={}, reason={}", orderNo, e.getMessage());
            return new CheckinResult(false, e.getMessage(), orderNo);
        }
    }

    public static class CheckinResult {
        private final boolean success;
        private final String message;
        private final String orderNo;

        public CheckinResult(boolean success, String message, String orderNo) {
            this.success = success;
            this.message = message;
            this.orderNo = orderNo;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public String getOrderNo() { return orderNo; }
    }
}
