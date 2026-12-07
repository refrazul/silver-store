package com.silverstore.identity.repository;

import com.silverstore.identity.entity.Role;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(String name);

    List<Role> findByNameIn(Collection<String> names);

    @EntityGraph(attributePaths = "permissions")
    List<Role> findAllByOrderByIdAsc();
}
