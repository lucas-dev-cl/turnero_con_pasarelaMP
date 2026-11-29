package com.lucasdev.turnero.repo.customer;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lucasdev.turnero.domain.customer.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

	Optional<Customer> findByPhone(String phone);

	@Query("""
			select c from Customer c
			where (:q is null or lower(c.name) like :q or c.phone like :q)
			""")
	Page<Customer> search(@Param("q") String q, Pageable pageable);

	@Query("""
			select c from Customer c
			where (:q is null or lower(c.name) like :q or c.phone like :q)
			order by c.name
			""")
	List<Customer> searchAll(@Param("q") String q);
}
