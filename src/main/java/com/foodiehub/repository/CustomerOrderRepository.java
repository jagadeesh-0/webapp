package com.foodiehub.repository;
import com.foodiehub.model.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByCustomerEmailOrderByCreatedAtDesc(String email);
    Optional<CustomerOrder> findByOrderCodeAndCustomerEmail(String orderCode, String email);
    Optional<CustomerOrder> findByOrderCode(String orderCode);
    Optional<CustomerOrder> findByGatewayOrderId(String gatewayOrderId);
}