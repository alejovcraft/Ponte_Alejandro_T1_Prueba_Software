Feature: Gestion de citas del taller mecanico

 Background:
     Given un mecanico "Alejandro Ponte" tiene una cita programada el dia "17 de Septiembre de 2026" de 10:00 a 12:00

   Scenario: Registro exitoso con otro mecanico disponible
     Given que existe otro mecanico disponible
     When intento agendar un "MANTENIMIENTO_LIGERO" para la placa "PON-921" con el otro mecanico a las 10:00
     Then la cita debe quedar "PROGRAMADA"
     And se debe notificar el agendamiento

   Scenario: Intento de agendamiento con mecanico ocupado a las 11:00
     When intento agendar una cita con el mecanico "Alejandro Ponte" a las 11:00
     Then el sistema debe rechazar la cita por cruce de horarios

   Scenario: Intento de agendamiento con mecanico ocupado a las 12:00
     When intento agendar una cita con el mecanico "Alejandro Ponte" a las 12:00
     Then el sistema debe aceptar la cita porque es contigua