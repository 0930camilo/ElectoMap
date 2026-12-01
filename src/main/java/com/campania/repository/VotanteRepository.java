package com.campania.repository;

import com.campania.entity.Votante;
import com.campania.entity.EstadoVotante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VotanteRepository extends JpaRepository<Votante, Long>, JpaSpecificationExecutor<Votante> {

	@Override
	@EntityGraph(attributePaths = {"lider", "lider.cabecera"})
	Page<Votante> findAll(Specification<Votante> specification, Pageable pageable);

	boolean existsByNumeroDocumentoAndAdministradorId(String numeroDocumento, Long administradorId);

	boolean existsByNumeroDocumentoAndAdministradorIdAndIdNot(
			String numeroDocumento, Long administradorId, Long id);

	Optional<Votante> findByNumeroDocumentoAndAdministradorIdAndFechaEliminacionIsNull(
			String numeroDocumento, Long administradorId);

	Optional<Votante> findByIdAndAdministradorIdAndFechaEliminacionIsNull(Long id, Long administradorId);

	@Query("""
			select v from Votante v
			where v.lider.id in :liderIds
			  and v.administradorId = :administradorId
			  and v.fechaEliminacion is null
			""")
	List<Votante> buscarVigentesDeLideres(
			@Param("liderIds") Collection<Long> liderIds,
			@Param("administradorId") Long administradorId);

	@Query("""
			select v from Votante v
			join fetch v.lider l
			join fetch l.cabecera c
			where c.usuario.username = :username
			  and v.administradorId = :administradorId
			  and v.fechaEliminacion is null
			order by c.nombre, v.apellidos, v.nombres, v.id
			""")
	List<Votante> buscarVigentesDeAdministrador(
			@Param("username") String username,
			@Param("administradorId") Long administradorId);

	@Query("""
			select count(v) from Votante v
			where v.fechaEliminacion is null and v.lider.cabecera.id = :cabeceraId
			""")
	long contarVigentesPorCabecera(@Param("cabeceraId") Long cabeceraId);

	@Query("""
			select count(v) from Votante v
			where v.fechaEliminacion is null
			  and (:liderId is null or v.lider.id = :liderId)
			""")
	long contarVigentes(@Param("liderId") Long liderId);

	@Query("""
			select count(v) from Votante v
			where v.fechaEliminacion is null
			  and v.lider.cabecera.usuario.username = :username
			""")
	long contarVigentesDeAdministrador(@Param("username") String username);

	@Query("""
			select count(v) from Votante v
			where v.fechaEliminacion is null
			  and v.fechaCreacion >= :desde
			  and (:liderId is null or v.lider.id = :liderId)
			""")
	long contarCreadosDesde(@Param("desde") LocalDateTime desde, @Param("liderId") Long liderId);

	@Query("""
			select count(v) from Votante v
			where v.fechaEliminacion is null
			  and v.fechaCreacion >= :desde
			  and v.lider.cabecera.usuario.username = :username
			""")
	long contarCreadosDesdeDeAdministrador(
			@Param("desde") LocalDateTime desde,
			@Param("username") String username
	);

	@Query("""
			select v.estado as estado, count(v) as total
			from Votante v
			where v.fechaEliminacion is null
			  and (:liderId is null or v.lider.id = :liderId)
			group by v.estado
			order by v.estado
			""")
	List<EstadoTotal> contarPorEstado(@Param("liderId") Long liderId);

	@Query("""
			select v.estado as estado, count(v) as total
			from Votante v
			where v.fechaEliminacion is null
			  and v.lider.cabecera.usuario.username = :username
			group by v.estado
			order by v.estado
			""")
	List<EstadoTotal> contarPorEstadoDeAdministrador(@Param("username") String username);

	@Query(value = """
			select c.id as id, c.nombre as nombre, count(v.id) as total
			from cabecera c
			left join lider l on l.cabecera_id = c.id
			left join votante v on v.lider_id = l.id and v.fecha_eliminacion is null
			group by c.id, c.nombre
			order by total desc, c.nombre
			""", nativeQuery = true)
	List<GrupoTotal> contarPorCabecera();

	@Query(value = """
			select c.id as id, c.nombre as nombre, count(v.id) as total
			from cabecera c
			left join lider l on l.cabecera_id = c.id
			left join votante v on v.lider_id = l.id and v.fecha_eliminacion is null
			where c.usuario_id = (select u.id from usuario u where u.username = :username)
			group by c.id, c.nombre
			order by total desc, c.nombre
			""", nativeQuery = true)
	List<GrupoTotal> contarPorCabeceraDeAdministrador(@Param("username") String username);

	@Query("""
			select c.id as cabeceraId, v.estado as estado, count(v) as total
			from Votante v
			join v.lider l
			join l.cabecera c
			where v.fechaEliminacion is null
			  and c.usuario.username = :username
			group by c.id, v.estado
			""")
	List<CabeceraEstadoTotal> contarPorEstadoYCabeceraDeAdministrador(
			@Param("username") String username);

	@Query(value = """
			select l.id as id, concat(l.nombres, ' ', l.apellidos) as nombre, count(v.id) as total
			from lider l
			left join votante v on v.lider_id = l.id and v.fecha_eliminacion is null
			group by l.id, l.nombres, l.apellidos
			order by total desc, nombre
			""", nativeQuery = true)
	List<GrupoTotal> contarPorLider();

	@Query(value = """
			select l.id as id, concat(l.nombres, ' ', l.apellidos) as nombre, count(v.id) as total
			from lider l
			join cabecera c on c.id = l.cabecera_id
			left join votante v on v.lider_id = l.id and v.fecha_eliminacion is null
			where c.usuario_id = (select u.id from usuario u where u.username = :username)
			group by l.id, l.nombres, l.apellidos
			order by total desc, nombre
			""", nativeQuery = true)
	List<GrupoTotal> contarPorLiderDeAdministrador(@Param("username") String username);

	@Query(value = """
			select l.id as id, concat(l.nombres, ' ', l.apellidos) as nombre, count(v.id) as total
			from lider l
			left join votante v on v.lider_id = l.id and v.fecha_eliminacion is null
			where l.id = :liderId
			group by l.id, l.nombres, l.apellidos
			""", nativeQuery = true)
	List<GrupoTotal> contarPorLider(@Param("liderId") Long liderId);

	@Query(value = """
			select min(trim(v.municipio_votacion)) as municipio,
			       count(v.id) as votantes,
			       count(distinct nullif(trim(v.puesto_votacion), '')) as puestos,
			       count(distinct nullif(trim(v.mesa_votacion), '')) as mesas
			from votante v
			join lider l on l.id = v.lider_id
			join cabecera c on c.id = l.cabecera_id
			where v.fecha_eliminacion is null
			  and v.municipio_votacion is not null
			  and trim(v.municipio_votacion) <> ''
			  and lower(trim(v.municipio_votacion)) = lower(trim(:municipio))
			  and c.usuario_id = (select u.id from usuario u where u.username = :username)
			group by lower(trim(v.municipio_votacion))
			""", nativeQuery = true)
	List<MunicipioStats> estadisticasMunicipioDeAdministrador(
			@Param("municipio") String municipio, @Param("username") String username);

	@Query(value = """
			select min(trim(v.municipio_votacion)) as municipio,
			       count(v.id) as votantes,
			       count(distinct nullif(trim(v.puesto_votacion), '')) as puestos,
			       count(distinct nullif(trim(v.mesa_votacion), '')) as mesas
			from votante v
			where v.fecha_eliminacion is null
			  and v.municipio_votacion is not null
			  and trim(v.municipio_votacion) <> ''
			  and lower(trim(v.municipio_votacion)) = lower(trim(:municipio))
			  and v.lider_id = :liderId
			group by lower(trim(v.municipio_votacion))
			""", nativeQuery = true)
	List<MunicipioStats> estadisticasMunicipioDeLider(
			@Param("municipio") String municipio, @Param("liderId") Long liderId);

	@Query(value = """
			select distinct trim(v.puesto_votacion)
			from votante v
			join lider l on l.id = v.lider_id
			join cabecera c on c.id = l.cabecera_id
			where v.fecha_eliminacion is null
			  and v.municipio_votacion is not null
			  and lower(trim(v.municipio_votacion)) = lower(trim(:municipio))
			  and v.puesto_votacion is not null
			  and trim(v.puesto_votacion) <> ''
			  and c.usuario_id = (select u.id from usuario u where u.username = :username)
			order by trim(v.puesto_votacion)
			limit 100
			""", nativeQuery = true)
	List<String> puestosMunicipioDeAdministrador(
			@Param("municipio") String municipio, @Param("username") String username);

	@Query(value = """
			select distinct trim(v.puesto_votacion)
			from votante v
			where v.fecha_eliminacion is null
			  and v.municipio_votacion is not null
			  and lower(trim(v.municipio_votacion)) = lower(trim(:municipio))
			  and v.puesto_votacion is not null
			  and trim(v.puesto_votacion) <> ''
			  and v.lider_id = :liderId
			order by trim(v.puesto_votacion)
			limit 100
			""", nativeQuery = true)
	List<String> puestosMunicipioDeLider(
			@Param("municipio") String municipio, @Param("liderId") Long liderId);

	interface MunicipioStats {
		String getMunicipio();
		Long getVotantes();
		Long getPuestos();
		Long getMesas();
	}

	interface EstadoTotal {
		EstadoVotante getEstado();
		Long getTotal();
	}

	interface CabeceraEstadoTotal {
		Long getCabeceraId();
		EstadoVotante getEstado();
		Long getTotal();
	}

	interface GrupoTotal {
		Long getId();
		String getNombre();
		Long getTotal();
	}
}
