package com.github.pepega.authentication.user.repository;

import com.github.pepega.authentication.user.entity.UserIdentities;
import com.github.pepega.authentication.user.model.ProviderName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserIdentitiesRepository extends JpaRepository<UserIdentities, Long> {
    Optional<UserIdentities> findByProviderAndProviderUserId(ProviderName provider, String providerUserId);
}
