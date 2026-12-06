package com.lucasdev.turnero.service.customer;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.dto.customer.CustomerResponse;
import com.lucasdev.turnero.dto.PageResponse;
import com.lucasdev.turnero.repo.customer.CustomerRepository;

@Service
public class CustomerService {

	private final CustomerRepository customers;

	public CustomerService(CustomerRepository customers) {
		this.customers = customers;
	}

	/**
	 * Buscar clientes
	 *
	 * @param q
	 * @param pageable
	 * @return
	 */
	@Transactional(readOnly = true)
	public PageResponse<CustomerResponse> search(String q, Pageable pageable, Long comercioId) {
		String term = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase() + "%";
		return PageResponse.from(customers.search(term, pageable, comercioId)
				.map(customer -> new CustomerResponse(customer.getId(), customer.getName(), customer.getPhone(), customer.getEmail())));
	}
}
