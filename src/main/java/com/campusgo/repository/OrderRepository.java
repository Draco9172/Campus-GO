package com.campusgo.repository;

import com.campusgo.entity.Order;
import com.campusgo.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @Query("select o from Order o where o.vendor.user.email = :email order by o.placedAt asc")
    List<Order> findVendorQueue(@Param("email") String email);

    @Query("select o from Order o where o.student.email = :email order by o.placedAt desc")
    List<Order> findStudentHistory(@Param("email") String email);

    long countByStudentIdAndStatusIn(Long studentId, List<OrderStatus> statuses);

    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Order o set o.status = :cancelled, o.cancelledAt = :now where o.status = :accepted and o.acceptedAt < :threshold")
    int cancelExpiredAccepted(@Param("accepted") OrderStatus accepted, @Param("cancelled") OrderStatus cancelled,
                              @Param("threshold") OffsetDateTime threshold, @Param("now") OffsetDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);
}
