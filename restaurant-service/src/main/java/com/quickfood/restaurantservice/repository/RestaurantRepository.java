package com.quickfood.restaurantservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.quickfood.restaurantservice.entity.Restaurant;
import com.quickfood.restaurantservice.enums.RestaurantStatus;

@Repository
public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
    Optional<Restaurant> findByOwnerEmail(String ownerEmail);
    List<Restaurant> findAllByStatus(RestaurantStatus status);
}
