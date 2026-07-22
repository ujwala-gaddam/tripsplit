package com.tripsplit.service;

import com.tripsplit.entity.User;

import java.util.Optional;

public interface UserService {

    User createUser(String fullName, String email, String password);

    Optional<User> findByEmail(String email);

    User findById(Long id);

    boolean existsByEmail(String email);
}
