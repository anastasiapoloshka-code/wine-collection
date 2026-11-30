package ru.urfu.wine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.urfu.wine.domain.Bottle;

public interface BottleRepository extends JpaRepository<Bottle, Long>, JpaSpecificationExecutor<Bottle> {}
