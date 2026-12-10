package mx.edu.utez.int_nelida.Adicionales; // Paquete de modelos y estructuras auxiliares

import java.time.LocalDateTime; // Clase para manejar fecha y hora
import java.time.format.DateTimeFormatter; // Clase para dar formato a fechas/horas

public class Consulta { // Representa una consulta médica de un paciente
    private int id; // Identificador de la consulta
    private Paciente paciente; // Paciente atendido
    private String sintomas; // Síntomas reportados
    private String impresionDiagnostica; // Diagnóstico preliminar del médico
    private String antecedentes; // Antecedentes médicos del paciente
    private String observaciones; // Notas adicionales del médico
    private String signosVitales; // Signos vitales registrados
    private Lista<AccionClinica> acciones; // Acciones realizadas (diagnósticos, estudios, medicamentos)
    private LocalDateTime horaInicio; // Hora en que inició la consulta
    private LocalDateTime horaFin; // Hora en que terminó la consulta

    public Consulta() { // Constructor vacío
        this.acciones = new Lista<>(); // Inicia la lista de acciones vacía
        this.horaInicio = LocalDateTime.now(); // Registra la hora de inicio
    }

    public Consulta(int id, Paciente paciente) { // Constructor con id y paciente
        this.id = id; // Asigna el id
        this.paciente = paciente; // Asigna el paciente
        this.acciones = new Lista<>(); // Inicia la lista de acciones vacía
        this.horaInicio = LocalDateTime.now(); // Registra la hora de inicio
    }

    public int getId() { // Obtiene el id
        return id; // Regresa el id
    }

    public void setId(int id) { // Cambia el id
        this.id = id; // Asigna el nuevo id
    }

    public Paciente getPaciente() { // Obtiene el paciente
        return paciente; // Regresa el paciente
    }

    public void setPaciente(Paciente paciente) { // Cambia el paciente
        this.paciente = paciente; // Asigna el nuevo paciente
    }

    public String getSintomas() { // Obtiene los síntomas
        return sintomas; // Regresa los síntomas
    }

    public void setSintomas(String sintomas) { // Cambia los síntomas
        this.sintomas = sintomas; // Asigna los nuevos síntomas
    }

    public String getImpresionDiagnostica() { // Obtiene la impresión diagnóstica
        return impresionDiagnostica; // Regresa la impresión diagnóstica
    }

    public void setImpresionDiagnostica(String impresionDiagnostica) { // Cambia la impresión diagnóstica
        this.impresionDiagnostica = impresionDiagnostica; // Asigna la nueva impresión
    }

    public String getAntecedentes() { // Obtiene los antecedentes
        return antecedentes; // Regresa los antecedentes
    }

    public void setAntecedentes(String antecedentes) { // Cambia los antecedentes
        this.antecedentes = antecedentes; // Asigna los nuevos antecedentes
    }

    public String getObservaciones() { // Obtiene las observaciones
        return observaciones; // Regresa las observaciones
    }

    public void setObservaciones(String observaciones) { // Cambia las observaciones
        this.observaciones = observaciones; // Asigna las nuevas observaciones
    }

    public String getSignosVitales() { // Obtiene los signos vitales
        return signosVitales; // Regresa los signos vitales
    }

    public void setSignosVitales(String signosVitales) { // Cambia los signos vitales
        this.signosVitales = signosVitales; // Asigna los nuevos signos vitales
    }

    public Lista<AccionClinica> getAcciones() { // Obtiene la lista de acciones
        return acciones; // Regresa la lista
    }

    public void setAcciones(Lista<AccionClinica> acciones) { // Cambia la lista de acciones
        this.acciones = acciones; // Asigna la nueva lista
    }

    public LocalDateTime getHoraInicio() { // Obtiene la hora de inicio
        return horaInicio; // Regresa la hora de inicio
    }

    public void setHoraInicio(LocalDateTime horaInicio) { // Cambia la hora de inicio
        this.horaInicio = horaInicio; // Asigna la nueva hora de inicio
    }

    public LocalDateTime getHoraFin() { // Obtiene la hora de fin
        return horaFin; // Regresa la hora de fin
    }

    public void setHoraFin(LocalDateTime horaFin) { // Cambia la hora de fin
        this.horaFin = horaFin; // Asigna la nueva hora de fin
    }

    public String getHoraFinTexto() { // Devuelve la hora de fin como texto HH:mm
        if (horaFin == null) return "--:--"; // Si no ha terminado, muestra guiones
        return horaFin.format(DateTimeFormatter.ofPattern("HH:mm")); // Formatea la hora a HH:mm
    }

    public String getResumen() { // Arma un texto corto que describe la consulta
        String nombre = paciente != null ? paciente.getNombre_o_curp() : "Sin paciente"; // Nombre del paciente o texto por defecto
        return "Consulta #" + id + " · " + nombre + " · " + getHoraFinTexto(); // Ej. "Consulta #3 · Juan · 10:30"
    }

    /** Devuelve los diagnósticos registrados en las acciones clínicas (o la impresión previa si existiera). */
    public String getDiagnosticoResumen() { // Devuelve los diagnósticos de la consulta en un texto
        if (acciones != null) { // Si la consulta tiene indicaciones
            StringBuilder sb = new StringBuilder(); // Texto donde se juntan los diagnósticos
            for (int i = 0; i < acciones.tamanio(); i++) { // Recorre las indicaciones
                AccionClinica a = acciones.obtener(i); // Indicación actual
                if (a != null && "diagnostico".equalsIgnoreCase(a.getTipo()) // Si es un diagnóstico
                        && a.getDescripcion() != null && !a.getDescripcion().trim().isEmpty()) { // y tiene texto
                    if (sb.length() > 0) sb.append(" · "); // Separa con un punto si ya hay otro
                    sb.append(a.getDescripcion().trim()); // Agrega el diagnóstico
                }
            }
            if (sb.length() > 0) { // Si encontró diagnósticos
                return sb.toString(); // Los devuelve
            }
        }
        if (impresionDiagnostica != null && !impresionDiagnostica.trim().isEmpty()) { // Si no, usa la impresión diagnóstica escrita
            return impresionDiagnostica.trim(); // La devuelve sin espacios extra
        }
        return "Sin diagnóstico"; // Si no hay nada, texto por defecto
    }

    @Override // Sobrescribe el método de Object
    public String toString() { // Representación en texto
        return getResumen(); // Usa el resumen como texto
    }
}
