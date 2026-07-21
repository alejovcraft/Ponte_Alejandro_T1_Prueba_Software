package edu.pe.cibertec.taller.bdd;

import edu.pe.cibertec.taller.excepcion.HorarioOcupadoException;
import edu.pe.cibertec.taller.modelo.Cita;
import edu.pe.cibertec.taller.modelo.EstadoCita;
import edu.pe.cibertec.taller.modelo.Mecanico;
import edu.pe.cibertec.taller.modelo.TipoServicio;
import edu.pe.cibertec.taller.repositorio.RepositorioCitas;
import edu.pe.cibertec.taller.repositorio.RepositorioMecanicos;
import edu.pe.cibertec.taller.servicio.impl.ServicioCitasImpl;
import edu.pe.cibertec.taller.util.ProveedorFechaHora;
import edu.pe.cibertec.taller.util.ServicioNotificaciones;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.junit.jupiter.api.Assertions;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class GestionCitasSteps {

	private RepositorioMecanicos repositorioMecanicos;
	private RepositorioCitas repositorioCitas;
	private ProveedorFechaHora proveedorFechaHora;
	private ServicioNotificaciones servicioNotificaciones;
	private ServicioCitasImpl servicioCitas;

	private Exception excepcionCapturada;
	private Cita citaResultado;

	private Mecanico mecanicoOcupado;
	private Mecanico mecanicoLibre;

	private final int MI_DIA = 17;
	private LocalDateTime fechaHora10 = LocalDateTime.of(2026, 9, MI_DIA, 10, 0);
	private LocalDateTime fechaHora11 = LocalDateTime.of(2026, 9, MI_DIA, 11, 0);
	private LocalDateTime fechaHora12 = LocalDateTime.of(2026, 9, MI_DIA, 12, 0);

	@Before
	public void inicializar() {
		repositorioMecanicos = mock(RepositorioMecanicos.class);
		repositorioCitas = mock(RepositorioCitas.class);
		proveedorFechaHora = mock(ProveedorFechaHora.class);
		servicioNotificaciones = mock(ServicioNotificaciones.class);
		servicioCitas = new ServicioCitasImpl(repositorioMecanicos, repositorioCitas,
				proveedorFechaHora, servicioNotificaciones);

		excepcionCapturada = null;
		citaResultado = null;

		LocalDateTime relojSimulado = LocalDateTime.of(2026, 9, MI_DIA - 1, 8, 0);
		lenient().when(proveedorFechaHora.ahora()).thenReturn(relojSimulado);
	}

	@Given("un mecanico {string} tiene una cita programada el dia {string} de 10:00 a 12:00")
	public void un_mecanico_tiene_una_cita_programada(String nombre, String dia) {
		mecanicoOcupado = new Mecanico();
		mecanicoOcupado.setId(1L);
		mecanicoOcupado.setNombre(nombre);
		mecanicoOcupado.setEspecialidad(TipoServicio.MANTENIMIENTO_LIGERO); // Especialidad requerida por el feature

		// Cita 1 de 10:00 a 11:00
		Cita cita10 = new Cita();
		cita10.setId(100L);
		cita10.setEstado(EstadoCita.PROGRAMADA);
		cita10.setFechaHoraInicio(fechaHora10);
		cita10.setTipoServicio(TipoServicio.MANTENIMIENTO_LIGERO);
		cita10.setDuracionHoras(1);
		cita10.setMecanico(mecanicoOcupado);

		// Cita 2 de 11:00 a 12:00 (Completa el bloque de 10:00 a 12:00)
		Cita cita11 = new Cita();
		cita11.setId(101L);
		cita11.setEstado(EstadoCita.PROGRAMADA);
		cita11.setFechaHoraInicio(fechaHora11);
		cita11.setTipoServicio(TipoServicio.MANTENIMIENTO_LIGERO);
		cita11.setDuracionHoras(1);
		cita11.setMecanico(mecanicoOcupado);

		when(repositorioMecanicos.findById(1L)).thenReturn(Optional.of(mecanicoOcupado));
		when(repositorioCitas.findByMecanicoIdAndEstado(eq(1L), eq(EstadoCita.PROGRAMADA)))
				.thenReturn(List.of(cita10, cita11));
	}

	@Given("que existe otro mecanico disponible")
	public void que_existe_otro_mecanico_disponible() {
		mecanicoLibre = new Mecanico();
		mecanicoLibre.setId(2L);
		mecanicoLibre.setNombre("Mecanico Libre");
		mecanicoLibre.setEspecialidad(TipoServicio.MANTENIMIENTO_LIGERO);

		when(repositorioMecanicos.findById(2L)).thenReturn(Optional.of(mecanicoLibre));
		when(repositorioCitas.findByMecanicoIdAndEstado(eq(2L), eq(EstadoCita.PROGRAMADA)))
				.thenReturn(new ArrayList<>());
		when(repositorioCitas.save(any(Cita.class))).thenAnswer(i -> i.getArguments()[0]);
	}

	@When("intento agendar un {string} para la placa {string} con el otro mecanico a las 10:00")
	public void intento_agendar_con_el_otro_mecanico(String tipo, String placa) {
		try {
			citaResultado = servicioCitas.agendarCita(2L, placa, TipoServicio.valueOf(tipo), fechaHora10);
		} catch (Exception e) {
			excepcionCapturada = e;
		}
	}

	@Then("la cita debe quedar {string}")
	public void la_cita_debe_quedar(String estado) {
		Assertions.assertNull(excepcionCapturada, "La cita no debio arrojar error");
		Assertions.assertEquals(EstadoCita.valueOf(estado), citaResultado.getEstado());
	}

	@And("se debe notificar el agendamiento")
	public void se_debe_notificar_el_agendamiento() {
		verify(servicioNotificaciones, times(1)).notificarCitaAgendada(any(Cita.class));
	}

	@When("intento agendar una cita con el mecanico {string} a las 11:00")
	public void intento_agendar_a_las_11(String mecanico) {
		try {
			// Intenta agendar a las 11:00 con MANTENIMIENTO_LIGERO (choca con la cita de 11:00)
			citaResultado = servicioCitas.agendarCita(1L, "PON-921", TipoServicio.MANTENIMIENTO_LIGERO, fechaHora11);
		} catch (Exception e) {
			excepcionCapturada = e;
		}
	}

	@Then("el sistema debe rechazar la cita por cruce de horarios")
	public void el_sistema_debe_rechazar() {
		Assertions.assertNotNull(excepcionCapturada, "Se esperaba un error por cruce de horarios");
		Assertions.assertTrue(excepcionCapturada instanceof HorarioOcupadoException);
	}

	@When("intento agendar una cita con el mecanico {string} a las 12:00")
	public void intento_agendar_a_las_12(String mecanico) {
		try {
			when(repositorioCitas.save(any(Cita.class))).thenAnswer(i -> i.getArguments()[0]);
			// A las 12:00 con MANTENIMIENTO_LIGERO (pasa sin error de especialidad y es contigua)
			citaResultado = servicioCitas.agendarCita(1L, "PON-921", TipoServicio.MANTENIMIENTO_LIGERO, fechaHora12);
		} catch (Exception e) {
			excepcionCapturada = e;
		}
	}

	@Then("el sistema debe aceptar la cita porque es contigua")
	public void el_sistema_debe_aceptar_contigua() {
		Assertions.assertNull(excepcionCapturada, "La cita debio ser aceptada por ser contigua");
		Assertions.assertEquals(EstadoCita.PROGRAMADA, citaResultado.getEstado());
	}
}