package com.silverstore.identity.repository;

import com.silverstore.identity.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    @Query("""
            select u from User u
            where u.storeId = :storeId
              and (lower(u.username) = lower(:login) or lower(u.email) = lower(:login))
            """)
    Optional<User> findByLogin(@Param("storeId") Long storeId, @Param("login") String login);

    @Query("select distinct p.code from User u join u.roles r join r.permissions p where u.id = :userId")
    Set<String> findPermissionCodes(@Param("userId") Long userId);

    @EntityGraph(attributePaths = "roles")
    List<User> findAllByStoreIdOrderByFullNameAsc(Long storeId);

    @EntityGraph(attributePaths = "roles")
    Optional<User> findByIdAndStoreId(Long id, Long storeId);

    long countByStoreId(Long storeId);

    boolean existsByStoreIdAndUsernameIgnoreCase(Long storeId, String username);

    boolean existsByStoreIdAndEmailIgnoreCase(Long storeId, String email);

    @Query("""
            select count(distinct u) from User u join u.roles r
            where u.storeId = :storeId and u.active = true and r.name = 'OWNER'
            """)
    long countActiveOwners(@Param("storeId") Long storeId);
}
