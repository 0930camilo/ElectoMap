package com.campania.service;

import com.campania.dto.redsocial.RedSocialRequest;
import com.campania.dto.redsocial.RedSocialResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface RedSocialAdministradorService {
	Page<RedSocialResponse> listar(Pageable pageable);
	List<RedSocialResponse> listarActivas();
	RedSocialResponse buscarPorId(Long id);
	RedSocialResponse crear(RedSocialRequest request);
	RedSocialResponse actualizar(Long id, RedSocialRequest request);
	void eliminar(Long id);
}

