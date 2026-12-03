package com.campania.config;

import com.campania.entity.FraseLider;
import com.campania.repository.FraseLiderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class FraseLiderSeeder implements ApplicationRunner {
	private final FraseLiderRepository repository;

	@Override
	public void run(ApplicationArguments args) {
		// Las frases se crean exclusivamente desde el CRUD del administrador.
	}
}
