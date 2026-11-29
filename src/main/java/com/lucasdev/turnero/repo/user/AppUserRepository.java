package com.lucasdev.turnero.repo.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lucasdev.turnero.domain.user.AppUser;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

	Optional<AppUser> findByEmailIgnoreCase(String email);
}
