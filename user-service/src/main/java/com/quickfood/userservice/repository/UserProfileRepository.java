package com.quickfood.userservice.repository;

import com.quickfood.userservice.entity.UserProfile;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {
    Optional<UserProfile> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String phoneNumber);

    @Modifying
    @Query(value = """
            INSERT INTO user_profiles
                (email, full_name, phone_number, avatar_url, loyalty_points, created_at, updated_at)
            VALUES
                (:email, :fullName, :phoneNumber, :avatarUrl, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (email) DO NOTHING
            """, nativeQuery = true)
    int insertProfileIfAbsent(
            @Param("email") String email,
            @Param("fullName") String fullName,
            @Param("phoneNumber") String phoneNumber,
            @Param("avatarUrl") String avatarUrl
    );
}