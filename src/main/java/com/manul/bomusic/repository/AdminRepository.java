package com.manul.bomusic.repository;

import com.manul.bomusic.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {

    Optional<Admin> findByUserId(Long userId);

    @Query("SELECT a FROM Admin a JOIN a.user u WHERE u.username = :username")
    Optional<Admin> findByUsername(String username);

    @Query("SELECT a FROM Admin a JOIN a.user u WHERE u.email = :email")
    Optional<Admin> findByEmail(String email);

    List<Admin> findByActiveTrue();

    @Query("SELECT COUNT(a) > 0 FROM Admin a JOIN a.user u WHERE u.username = :username AND a.active = true")
    boolean existsActiveByUsername(String username);

    @Query("SELECT a FROM Admin a JOIN FETCH a.user WHERE a.active = true")
    List<Admin> findAllActiveWithUsers();
}
