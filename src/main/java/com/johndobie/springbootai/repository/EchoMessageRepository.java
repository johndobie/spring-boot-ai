package com.johndobie.springbootai.repository;

import com.johndobie.springbootai.model.EchoMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EchoMessageRepository extends JpaRepository<EchoMessage, Long> {
}
