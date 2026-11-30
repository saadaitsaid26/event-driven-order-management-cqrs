package com.enset.ordermanagement.inventory.query;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<CategoryView, String> {

    List<CategoryView> findAllByOrderByNameAsc();
}
