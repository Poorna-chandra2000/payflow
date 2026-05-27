package com.demo.repository;

import com.demo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);

    boolean existsByUpiIdContaining(String upiId);

   Optional<? extends User> findByEmail(String email);

   Optional<? extends User> findByPhoneNumber(String phoneNumber);

   Optional<? extends User> findByUpiIdContaining(String upiId);

   Optional<? extends User> findByEmailContaining(String email);
}
