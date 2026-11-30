package com.enset.ordermanagement.customer.query;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CustomerRepository extends JpaRepository<CustomerView, String> {

    @Query("""
            select c from CustomerView c
            where (:active is null or c.active = :active)
              and (:search is null
                   or lower(c.name) like lower(concat('%', :search, '%'))
                   or lower(c.email) like lower(concat('%', :search, '%')))
            order by c.name asc
            """)
    List<CustomerView> search(@Param("active") Boolean active, @Param("search") String search);
}
