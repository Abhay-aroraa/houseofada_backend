package com.example.houseofada.repository;

import com.example.houseofada.model.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserIdAndIsDeletedFalse(Long userId);

    @Modifying
    @Query("DELETE FROM Address a WHERE a.user.id = :userId")
    void deleteByUserId(Long userId);

    @Query("""
SELECT COUNT(o) FROM Order o
WHERE o.shippingAddress.id = :addressId
AND o.status NOT IN ('DELIVERED', 'CANCELLED')
""")
    long countActiveOrdersByAddressId(Long addressId);
}
