package edu.pe.cibertec.taller.servicio;

import edu.pe.cibertec.taller.excepcion.EspecialidadIncorrectaException;
import edu.pe.cibertec.taller.excepcion.MecanicoNoEncontradoException;
import edu.pe.cibertec.taller.modelo.Cita;
import edu.pe.cibertec.taller.modelo.EstadoCita;
import edu.pe.cibertec.taller.modelo.Mecanico;
import edu.pe.cibertec.taller.modelo.TipoServicio;
import edu.pe.cibertec.taller.repositorio.RepositorioCitas;
import edu.pe.cibertec.taller.repositorio.RepositorioMecanicos;
import edu.pe.cibertec.taller.servicio.impl.ServicioCitasImpl;
import edu.pe.cibertec.taller.util.ProveedorFechaHora;
import edu.pe.cibertec.taller.util.ServicioNotificaciones;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicioCitasImplTest {

	@Mock
	private RepositorioMecanicos repositorioMecanicos;

	@Mock
	private RepositorioCitas repositorioCitas;

	@Mock
	private ProveedorFechaHora proveedorFechaHora;

	@Mock
	private ServicioNotificaciones servicioNotificaciones;

	private ServicioCitasImpl servicioCitas;

	private final String MI_PLACA = "PON-921";
	private final int MI_DIA = 17;
	private final String MI_MECANICO = "Alejandro Ponte";
	@BeforeEach
	void inicializar() {
		servicioCitas = new ServicioCitasImpl(repositorioMecanicos, repositorioCitas,
				proveedorFechaHora, servicioNotificaciones);
		// TODO: crear aqui los datos comunes que necesiten los tests
		LocalDateTime relojSimulado = LocalDateTime.of(2026, 9, MI_DIA - 1, 8, 0);
		lenient().when(proveedorFechaHora.ahora()).thenReturn(relojSimulado);
	}

	@Test
	@DisplayName("Agendar una cita valida la guarda, notifica y la retorna en estado PROGRAMADA")
	void agendarCitaExitosa() {
		// Arrange
		// TODO
		LocalDateTime fechaHoraCita = LocalDateTime.of(2026, 9, MI_DIA, 10, 0);

		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre(MI_MECANICO);
		mecanico.setEspecialidad(TipoServicio.CAMBIO_ACEITE);

		when(repositorioMecanicos.findById(1L)).thenReturn(Optional.of(mecanico));
		when(repositorioCitas.save(any(Cita.class))).thenAnswer(i -> i.getArguments()[0]);
		// Act
		// TODO
		var resultado = servicioCitas.agendarCita(1L, MI_PLACA, TipoServicio.CAMBIO_ACEITE, fechaHoraCita);
		// Assert
		// TODO: verificar estado, duracion, save y notificacion
		assertEquals(EstadoCita.PROGRAMADA, resultado.getEstado());
		assertTrue(resultado.getDuracionHoras() > 0);

		verify(repositorioCitas, times(1)).save(any(Cita.class));
		verify(servicioNotificaciones, times(1)).notificarCitaAgendada(any(Cita.class));
	}

	@Test
	@DisplayName("Agendar con un mecanico inexistente lanza MecanicoNoEncontradoException")
	void agendarConMecanicoInexistente() {
		// Arrange
		// TODO
		LocalDateTime fechaHoraCita = LocalDateTime.of(2026, 9, MI_DIA, 10, 0);
		Long idInexistente = 99L;

		when(repositorioMecanicos.findById(idInexistente)).thenReturn(Optional.empty());
		// Act y Assert
		// TODO
		assertThrows(MecanicoNoEncontradoException.class, () -> {
			servicioCitas.agendarCita(idInexistente, MI_PLACA, TipoServicio.CAMBIO_ACEITE, fechaHoraCita);
		});
		verify(repositorioCitas, never()).save(any(Cita.class));
	}

	@Test
	@DisplayName("Agendar cuando la especialidad no coincide lanza EspecialidadIncorrectaException")
	void agendarConEspecialidadIncorrecta() {
		// Arrange
		// TODO
		LocalDateTime fechaHoraCita = LocalDateTime.of(2026, 9, MI_DIA, 10, 0);

		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre(MI_MECANICO);
		mecanico.setEspecialidad(TipoServicio.CAMBIO_ACEITE);

		when(repositorioMecanicos.findById(1L)).thenReturn(Optional.of(mecanico));
		// Act y Assert
		// TODO
		assertThrows(EspecialidadIncorrectaException.class, () -> {
			servicioCitas.agendarCita(1L, MI_PLACA, TipoServicio.REPARACION_MOTOR, fechaHoraCita);
		});
		verify(repositorioCitas, never()).save(any(Cita.class));
	}

	@Test
	@DisplayName("Un servicio pesado a las 07:00 se rechaza con HorarioNoPermitidoException")
	void agendarServicioPesado_0700_Falla() {
		// Arrange
		LocalDateTime fechaHora = LocalDateTime.of(2026, 9, MI_DIA, 7, 0);

		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre(MI_MECANICO);
		mecanico.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		org.mockito.Mockito.when(repositorioMecanicos.findById(1L)).thenReturn(java.util.Optional.of(mecanico));

		// Act y Assert
		org.junit.jupiter.api.Assertions.assertThrows(
				edu.pe.cibertec.taller.excepcion.HorarioNoPermitidoException.class, () -> {
					servicioCitas.agendarCita(1L, MI_PLACA,TipoServicio.REPARACION_MOTOR, fechaHora );
				});
	}

	@Test
	@DisplayName("Un servicio pesado a las 08:00 se acepta y se guarda")
	void agendarServicioPesado_0800_Pasa() {
		// Arrange
		LocalDateTime fechaHora = LocalDateTime.of(2026, 9, MI_DIA, 8, 0);

		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre(MI_MECANICO);
		mecanico.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		org.mockito.Mockito.when(repositorioMecanicos.findById(1L)).thenReturn(java.util.Optional.of(mecanico));
		org.mockito.Mockito.when(repositorioCitas.save(org.mockito.ArgumentMatchers.any())).thenAnswer(i -> i.getArguments()[0]);

		// Act
		var resultado = servicioCitas.agendarCita(1L, MI_PLACA, TipoServicio.REPARACION_MOTOR, fechaHora);

		// Assert
		org.junit.jupiter.api.Assertions.assertEquals(EstadoCita.PROGRAMADA, resultado.getEstado());
	}

	@Test
	@DisplayName("Un servicio pesado a las 11:00 se acepta y se guarda")
	void agendarServicioPesado_1100_Pasa() {
		// Arrange
		LocalDateTime fechaHora = LocalDateTime.of(2026, 9, MI_DIA, 11, 0);

		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre(MI_MECANICO);
		mecanico.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		org.mockito.Mockito.when(repositorioMecanicos.findById(1L)).thenReturn(java.util.Optional.of(mecanico));
		org.mockito.Mockito.when(repositorioCitas.save(org.mockito.ArgumentMatchers.any())).thenAnswer(i -> i.getArguments()[0]);

		// Act
		var resultado = servicioCitas.agendarCita(1L, MI_PLACA, TipoServicio.REPARACION_MOTOR, fechaHora);

		// Assert
		org.junit.jupiter.api.Assertions.assertEquals(EstadoCita.PROGRAMADA, resultado.getEstado());
	}

	@Test
	@DisplayName("Un servicio pesado a las 12:00 se rechaza con HorarioNoPermitidoException")
	void agendarServicioPesado_1200_Falla() {
		// Arrange
		LocalDateTime fechaHora = LocalDateTime.of(2026, 9, MI_DIA, 12, 0);

		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre(MI_MECANICO);
		mecanico.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		org.mockito.Mockito.when(repositorioMecanicos.findById(1L)).thenReturn(java.util.Optional.of(mecanico));

		// Act y Assert
		org.junit.jupiter.api.Assertions.assertThrows(
				edu.pe.cibertec.taller.excepcion.HorarioNoPermitidoException.class, () -> {
					servicioCitas.agendarCita(1L, MI_PLACA, TipoServicio.REPARACION_MOTOR, fechaHora);
				});
	}
	@Test
	@DisplayName("Agendar en una fecha del pasado lanza FechaInvalidaException")
	void agendarConFechaEnElPasado() {
		// Arrange
		// TODO: recuerden mockear proveedorFechaHora.ahora()

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Agendar sobre una cita ya programada se rechaza con HorarioOcupadoException")
	void agendarConSuperposicion() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Una cita que empieza justo cuando termina otra se acepta")
	void agendarCitaContigua() {
		// Arrange
		// TODO: una cita existente que termina a las 10:00 y la nueva que empieza a las 10:00

		// Act
		// TODO

		// Assert
		// TODO
	}

	@Test
	@DisplayName("Cancelar con exactamente 24 horas de anticipacion no genera penalidad")
	void cancelarConAnticipacionSuficiente() {
		// Arrange
		LocalDateTime fechaHoraCita = LocalDateTime.of(2026, 9, MI_DIA, 10, 0);

		// Simulamos que el reloj actual marca exactamente 24 horas antes (DÍA - 1 a las 10:00)
		LocalDateTime ahora = LocalDateTime.of(2026, 9, MI_DIA - 1, 10, 0);
		when(proveedorFechaHora.ahora()).thenReturn(ahora);

		Cita cita = new Cita();
		cita.setId(1L);
		cita.setEstado(EstadoCita.PROGRAMADA);
		cita.setFechaHoraInicio(fechaHoraCita);
		cita.setTipoServicio(TipoServicio.CAMBIO_ACEITE);

		when(repositorioCitas.findById(1L)).thenReturn(Optional.of(cita));

		// Act
		var resultado = servicioCitas.cancelarCita(1L);

		// Assert
		// Afirma la penalidad (0), el estado CANCELADA y que se notificó la cancelación
		assertEquals(0.0, resultado.getMontoPenalidad());
		assertEquals(EstadoCita.CANCELADA, cita.getEstado());
		verify(servicioNotificaciones, times(1)).notificarCitaCancelada(cita);
	}

	@Test
	@DisplayName("Cancelar con menos de 24 horas aplica una penalidad de 50.00")
	void cancelarConAvisoTardio() {
		// Arrange
		// TODO
		LocalDateTime fechaHoraCita = LocalDateTime.of(2026, 9, MI_DIA, 10, 0);

		LocalDateTime ahora = LocalDateTime.of(2026, 9, MI_DIA, 8, 0);
		when(proveedorFechaHora.ahora()).thenReturn(ahora);

		Cita cita = new Cita();
		cita.setId(1L);
		cita.setEstado(EstadoCita.PROGRAMADA);
		cita.setFechaHoraInicio(fechaHoraCita);
		cita.setTipoServicio(TipoServicio.CAMBIO_ACEITE);

		when(repositorioCitas.findById(1L)).thenReturn(Optional.of(cita));
		// Act
		// TODO
		var resultado = servicioCitas.cancelarCita(1L);
		// Assert
		// TODO
		assertEquals(50.0, resultado.getMontoPenalidad());
	}

	@Test
	@DisplayName("Cancelar una cita inexistente lanza CitaNoEncontradaException")
	void cancelarCitaInexistente() {
		// Arrange
		// TODO
		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Cancelar una cita que ya fue cancelada lanza CitaNoCancelableException")
	void cancelarCitaYaCancelada() {
		// Arrange
		// TODO
		Cita cita = new Cita();
		cita.setId(1L);

		cita.setEstado(EstadoCita.ATENDIDA);

		when(repositorioCitas.findById(1L)).thenReturn(Optional.of(cita));
		// Act y Assert
		// TODO
		assertThrows(edu.pe.cibertec.taller.excepcion.CitaNoCancelableException.class, () -> {
			servicioCitas.cancelarCita(1L);
		});
	}

	@Test
	@DisplayName("Buscar mecanico disponible retorna el primero sin citas superpuestas")
	void buscarMecanicoDisponibleRetornaPrimeroLibre() {
		// Arrange
		// TODO: dos mecanicos de la misma especialidad, el primero ocupado

		// Act
		// TODO

		// Assert
		// TODO
	}

	@Test
	@DisplayName("Buscar mecanico cuando ninguno esta libre lanza SinDisponibilidadException")
	void buscarMecanicoSinDisponibilidad() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}
}
