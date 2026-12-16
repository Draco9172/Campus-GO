package com.campusgo.service;

import com.campusgo.entity.OrderStatus;
import com.campusgo.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;

@Component
public class OrderCancellationScheduler {
    private static final Logger log = LoggerFactory.getLogger(OrderCancellationScheduler.class);
    private final OrderRepository orders;

    public OrderCancellationScheduler(OrderRepository orders) {
        this.orders = orders;
    }

    @Scheduled(fixedDelayString = "${campusgo.orders.cancel-check-ms:60000}")
    @Transactional
    public void cancelExpiredAcceptedOrders() {
        OffsetDateTime now = OffsetDateTime.now();
        int count = orders.cancelExpiredAccepted(OrderStatus.ACCEPTED, OrderStatus.CANCELLED,
                now.minusMinutes(5), now);
        if (count > 0) {
            log.info("Auto-cancelled {} accepted orders that exceeded the payment window", count);
        }
    }
}
