package com.example.houseofada.service;

import com.example.houseofada.dto.AddressRequest;
import com.example.houseofada.exception.UserNotFoundException;
import com.example.houseofada.model.Address;
import com.example.houseofada.model.OrderStatus;
import com.example.houseofada.model.User;
import com.example.houseofada.repository.AddressRepository;
import com.example.houseofada.repository.OrderRepository;
import com.example.houseofada.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    // ✅ Add Address
    public Address addAddress(Long userId, AddressRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        Address address = Address.builder()
                .user(user)
                .customerName(request.getCustomerName())
                .phone(request.getPhone())
                .addressLine(request.getAddressLine())
                .city(request.getCity())
                .pincode(request.getPincode())
                .build();

        return addressRepository.save(address);
    }


    public List<Address> getUserAddresses(Long userId) {
        return addressRepository.findByUserIdAndIsDeletedFalse(userId);
    }


    @Transactional
    public void deleteAddress(Long addressId) {

        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("Address not found"));

        // check active orders using this address
        long activeOrders = orderRepository.countByShippingAddressIdAndStatusNotIn(
                addressId,
                List.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED)
        );

        if (activeOrders > 0) {
            throw new IllegalStateException(
                    "Cannot delete address because active orders exist"
            );
        }

        address.setIsDeleted(true);
        addressRepository.delete(address);
    }


    public Address updateAddress(Long addressId, AddressRequest request) {
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new UserNotFoundException("Address not found"));

        address.setCustomerName(request.getCustomerName());
        address.setPhone(request.getPhone());
        address.setAddressLine(request.getAddressLine());
        address.setCity(request.getCity());
        address.setPincode(request.getPincode());

        return addressRepository.save(address);
    }

}
