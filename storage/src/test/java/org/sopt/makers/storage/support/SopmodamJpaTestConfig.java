package org.sopt.makers.storage.support;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EntityScan(basePackages = "org.sopt.makers.storage.db.playground.sopmodam.entity")
@EnableJpaRepositories(basePackages = "org.sopt.makers.storage.db.playground.sopmodam.repository")
@EnableJpaAuditing
public class SopmodamJpaTestConfig {}
