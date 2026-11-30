package com.tu.javaproject.repository;

import com.tu.javaproject.model.Season;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeasonRepository extends JpaRepository<Season, Long> {
}
