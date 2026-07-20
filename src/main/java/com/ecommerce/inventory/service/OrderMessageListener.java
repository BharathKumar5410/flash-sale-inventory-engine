package com.ecommerce.inventory.service;

import com.ecommerce.inventory.config.RabbitMQConfig;
import com.ecommerce.inventory.dto.OrderPlacedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OrderMessageListener {

    private static final Logger log =
            LoggerFactory.getLogger(OrderMessageListener.class);

    private final OrderService orderService;
    private final RedisInventoryService redisInventoryService;

    public OrderMessageListener(OrderService orderService,
                                RedisInventoryService redisInventoryService) {
        this.orderService = orderService;
        this.redisInventoryService = redisInventoryService;
    }

    /**
     * Happy Path
     * No try/catch.
     * Let Spring Retry perform all retries.
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void handleOrderPlacedEvent(OrderPlacedEvent event) {

        log.info("Processing Order {}", event.getOrderId());

        orderService.processOrderInDatabase(
                event.getOrderId(),
                event.getProductId(),
                event.getQuantity());

        log.info("Successfully processed Order {}", event.getOrderId());
    }

    /**
     * Final Failure Path.
     * Executes only after retries are exhausted.
     */
    @RabbitListener(queues = RabbitMQConfig.DLQ_NAME)
    public void handleFailedOrder(OrderPlacedEvent event) {

        log.error("Order {} moved to DLQ. Executing compensation.",
                event.getOrderId());

        try {

            orderService.markOrderAsFailed(event.getOrderId());

            redisInventoryService.revertStock(
                    event.getProductId(),
                    event.getQuantity());

            log.info("Compensation completed for Order {}",
                    event.getOrderId());

        } catch (Exception e) {

            log.error(
                    "CRITICAL: Compensation failed for Order {}. Manual intervention required.",
                    event.getOrderId(),
                    e
            );

            /*
             * Do NOT throw.
             *
             * This is the terminal failure path.
             * Throwing again may leave the message stuck
             * or repeatedly redelivered depending on the
             * listener container configuration.
             *
             * Log the failure and let operations investigate.
             */
        }
    }
}